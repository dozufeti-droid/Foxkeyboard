package unicode.sinhala.keyboard.clipboard

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import unicode.sinhala.keyboard.security.FoxKeystoreCipher

data class ClipboardItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false,
    val expiryStart: Long = timestamp
)

object ClipboardHistoryManager {

    private const val PREF_NAME = "fox_clipboard_prefs"
    private const val KEY_ITEMS = "clipboard_items_json" // legacy plaintext, migration only
    private const val KEY_ENCRYPTED_ITEMS = "clipboard_items_encrypted_v1"
    private const val KEY_PENDING_PURGE = "clipboard_pending_unpinned_purge"
    private const val KEY_ALIAS = "fox_clipboard_secret_v1"
    private const val KEY_ENABLED = "clipboard_history_enabled"
    private const val MAX_ITEMS = 500
    private const val MAX_CLIP_CHARS = 64_000
    private const val MAX_TOTAL_CHARS = 512_000
    private const val UNPINNED_EXPIRATION_MS = 12 * 60 * 60 * 1000L
    // Expiry can perform JSON serialization, encryption and preference writes.
    // Keep it off the IME main thread; cancelled timers are removed from the queue.
    private val expiryExecutor by lazy {
        ScheduledThreadPoolExecutor(1).apply { removeOnCancelPolicy = true }
    }
    private var expiryTask: ScheduledFuture<*>? = null
    private var scheduledDeadline: Long? = null
    private var cachedItems: List<ClipboardItem>? = null
    // Pending saves captured before an explicit history change must not
    // recreate deleted items. Reading this counter never waits for encryption.
    private val mutationGeneration = AtomicLong(0L)
    internal fun generation(): Long = mutationGeneration.get()

    // Run cleanup while the IME process is alive; getItems also purges on next start.
    private fun scheduleExpiry(context: Context, items: List<ClipboardItem>, retry: Boolean = false) {
        val now = System.currentTimeMillis()
        val next = items.asSequence().filterNot { it.isPinned }
            .minOfOrNull { it.expiryStart + UNPINNED_EXPIRATION_MS }
        val deadline = if (retry) now + 60_000L else next
        if (deadline == scheduledDeadline && expiryTask?.isDone == false) return
        expiryTask?.cancel(false)
        expiryTask = null
        scheduledDeadline = deadline
        if (deadline == null) return
        val app = context.applicationContext
        expiryTask = expiryExecutor.schedule({
            synchronized(this) {
                // An older task may have started just before cancellation.
                if (scheduledDeadline == deadline) {
                    scheduledDeadline = null
                    expiryTask = null
                    getItems(app)
                }
            }
        }, (deadline - now).coerceAtLeast(1L), TimeUnit.MILLISECONDS)
    }

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    fun isEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_ENABLED, true)
    }

    @Synchronized
    fun setEnabled(context: Context, enabled: Boolean) {
        if (isEnabled(context) == enabled) return
        mutationGeneration.incrementAndGet()
        val change = getPrefs(context).edit().putBoolean(KEY_ENABLED, enabled)
        if (!enabled) change.putBoolean(KEY_PENDING_PURGE, true)
        change.apply()
        // Apply pending purge before history can be shown again, including
        // after a temporary Keystore failure.
        getItems(context)
    }

    @Synchronized
    fun getItems(context: Context): List<ClipboardItem> {
        val all = cachedItems ?: loadItems(context)?.also { cachedItems = it } ?: return emptyList()
        val now = System.currentTimeMillis()
        val purge = getPrefs(context).getBoolean(KEY_PENDING_PURGE, false)
        val items = all.filter { it.isPinned || (!purge && now - it.expiryStart < UNPINNED_EXPIRATION_MS) }
        if (items.size != all.size || purge) {
            if (!saveItemsInternal(context, items)) scheduleExpiry(context, all, retry = true)
        } else scheduleExpiry(context, items)
        if (!isEnabled(context)) return emptyList()
        return items.sortedWith(compareByDescending<ClipboardItem> { it.isPinned }.thenByDescending { it.timestamp })
    }

    // A failed read must never be treated as an empty writable history.
    // Otherwise adding a new clip could overwrite inaccessible saved entries.
    private fun loadItems(context: Context): List<ClipboardItem>? {
        val prefs = getPrefs(context)
        val encrypted = prefs.getString(KEY_ENCRYPTED_ITEMS, null)
        val legacy = if (encrypted == null) prefs.getString(KEY_ITEMS, null) else null
        val jsonStr = if (encrypted != null) {
            FoxKeystoreCipher.open(KEY_ALIAS, encrypted) ?: return null
        } else legacy ?: return emptyList()
        val items = mutableListOf<ClipboardItem>()
        val now = System.currentTimeMillis()
        try {
            val jsonArray = JSONArray(jsonStr)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.optJSONObject(i) ?: continue
                val text = obj.optString("text", "")
                if (text.isBlank()) continue
                val timestamp = obj.optLong("timestamp", now)
                items.add(ClipboardItem(obj.optString("id", UUID.randomUUID().toString()),
                    text, timestamp, obj.optBoolean("isPinned", false), obj.optLong("expiryStart", timestamp)))
            }
        } catch (_: Exception) { return null /* Keep unreadable history intact. */ }
        if (legacy != null) {
            val migrated = FoxKeystoreCipher.seal(KEY_ALIAS, jsonStr) ?: return null
            // One preference transaction: do not discard the legacy value
            // until encryption succeeds. A crash before disk write can retry.
            prefs.edit().putString(KEY_ENCRYPTED_ITEMS, migrated).remove(KEY_ITEMS).apply()
        }
        return items
    }

    @Synchronized
    fun addClip(context: Context, text: String, expectedGeneration: Long = generation()): ClipboardItem? {
        if (generation() != expectedGeneration || !isEnabled(context)) return null
        if (text.isBlank() || text.length > MAX_CLIP_CHARS) return null

        val currentItems = getItems(context).toMutableList()
        if (cachedItems == null) return null

        // If duplicate item exists, remove old instance so we bump it to the top
        val existingIndex = currentItems.indexOfFirst { it.text == text }
        val wasPinned = if (existingIndex != -1) currentItems[existingIndex].isPinned else false
        if (existingIndex != -1) {
            currentItems.removeAt(existingIndex)
        }

        val newItem = ClipboardItem(
            text = text,
            timestamp = System.currentTimeMillis(),
            isPinned = wasPinned
        )

        currentItems.add(0, newItem)

        // Do not silently evict a clip before its expiry. Reject new entries at the storage budget.
        if (currentItems.size > MAX_ITEMS || currentItems.sumOf { it.text.length.toLong() } > MAX_TOTAL_CHARS) return null

        return if (saveItemsInternal(context, currentItems)) newItem else null
    }

    @Synchronized
    fun togglePin(context: Context, id: String) {
        val currentItems = getItems(context).toMutableList()
        val index = currentItems.indexOfFirst { it.id == id }
        if (index != -1) {
            val old = currentItems[index]
            currentItems[index] = old.copy(isPinned = !old.isPinned, expiryStart = if (old.isPinned) System.currentTimeMillis() else old.expiryStart)
            saveItemsInternal(context, currentItems)
        }
    }

    @Synchronized
    fun deleteItem(context: Context, id: String) {
        mutationGeneration.incrementAndGet()
        val currentItems = getItems(context).toMutableList()
        if (currentItems.removeAll { it.id == id }) {
            saveItemsInternal(context, currentItems)
        }
    }

    @Synchronized
    fun clearUnpinned(context: Context) {
        mutationGeneration.incrementAndGet()
        // Preserve pinned entries even when history is paused.
        val all = cachedItems ?: loadItems(context)?.also { cachedItems = it } ?: return
        saveItemsInternal(context, all.filter { it.isPinned })
    }

    @Synchronized
    fun clearAll(context: Context) {
        mutationGeneration.incrementAndGet()
        // Explicit user deletion is allowed even if the encryption key is lost.
        getPrefs(context).edit().remove(KEY_ITEMS).remove(KEY_ENCRYPTED_ITEMS)
            .remove(KEY_PENDING_PURGE).apply()
        cachedItems = emptyList()
        scheduleExpiry(context, emptyList())
    }

    fun getLatestClipIfRecent(context: Context, maxAgeMs: Long = 60_000L): ClipboardItem? {
        val items = getItems(context)
        val latest = items.maxByOrNull { it.timestamp } ?: return null
        val now = System.currentTimeMillis()
        if (now - latest.timestamp <= maxAgeMs) {
            return latest
        }
        return null
    }

    private fun saveItemsInternal(context: Context, items: List<ClipboardItem>): Boolean {
        val jsonArray = JSONArray()
        for (item in items) {
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("text", item.text)
            obj.put("timestamp", item.timestamp)
            obj.put("isPinned", item.isPinned)
            obj.put("expiryStart", item.expiryStart)
            jsonArray.put(obj)
        }
        val encrypted = FoxKeystoreCipher.seal(KEY_ALIAS, jsonArray.toString()) ?: return false
        getPrefs(context).edit().putString(KEY_ENCRYPTED_ITEMS, encrypted)
            .remove(KEY_ITEMS).remove(KEY_PENDING_PURGE).apply()
        cachedItems = items.toList()
        scheduleExpiry(context, items)
        return true
    }
}
