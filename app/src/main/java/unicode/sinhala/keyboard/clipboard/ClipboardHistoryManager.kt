package unicode.sinhala.keyboard.clipboard

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ClipboardItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false,
    val expiryStart: Long = timestamp
)

object ClipboardHistoryManager {

    private const val PREF_NAME = "fox_clipboard_prefs"
    private const val KEY_ITEMS = "clipboard_items_json"
    private const val KEY_ENABLED = "clipboard_history_enabled"
    private const val MAX_ITEMS = 500
    private const val MAX_CLIP_CHARS = 64_000
    private const val MAX_TOTAL_CHARS = 512_000
    private const val UNPINNED_EXPIRATION_MS = 12 * 60 * 60 * 1000L
    private val expiryHandler by lazy { android.os.Handler(android.os.Looper.getMainLooper()) }
    private var expiryTask: Runnable? = null
    private var cachedItems: List<ClipboardItem>? = null

    // Run cleanup while the IME process is alive; getItems also purges on next start.
    private fun scheduleExpiry(context: Context, items: List<ClipboardItem>) {
        expiryTask?.let { expiryHandler.removeCallbacks(it) }
        expiryTask = null
        val next = items.filterNot { it.isPinned }.minOfOrNull { it.expiryStart + UNPINNED_EXPIRATION_MS } ?: return
        val app = context.applicationContext
        val task = Runnable { getItems(app) }
        expiryTask = task
        expiryHandler.postDelayed(task, (next - System.currentTimeMillis()).coerceAtLeast(1L))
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
        if (!enabled) clearUnpinned(context)
        getPrefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    @Synchronized
    fun getItems(context: Context): List<ClipboardItem> {
        if (!isEnabled(context)) return emptyList()

        val now = System.currentTimeMillis()
        val all = cachedItems ?: loadItems(context).also { cachedItems = it }
        val items = all.filter { it.isPinned || now - it.expiryStart < UNPINNED_EXPIRATION_MS }
        if (items.size != all.size) saveItemsInternal(context, items)
        else scheduleExpiry(context, items)
        return items.sortedWith(compareByDescending<ClipboardItem> { it.isPinned }.thenByDescending { it.timestamp })
    }

    private fun loadItems(context: Context): List<ClipboardItem> {
        val jsonStr = getPrefs(context).getString(KEY_ITEMS, null) ?: return emptyList()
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
        } catch (_: Exception) { /* Malformed history: do not log private text. */ }
        return items
    }

    @Synchronized
    fun addClip(context: Context, text: String): ClipboardItem? {
        if (!isEnabled(context)) return null
        if (text.isBlank() || text.length > MAX_CLIP_CHARS) return null

        val currentItems = getItems(context).toMutableList()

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

        saveItemsInternal(context, currentItems)
        return newItem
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
        val currentItems = getItems(context).toMutableList()
        if (currentItems.removeAll { it.id == id }) {
            saveItemsInternal(context, currentItems)
        }
    }

    @Synchronized
    fun clearUnpinned(context: Context) {
        val currentItems = getItems(context).filter { it.isPinned }
        saveItemsInternal(context, currentItems)
    }

    @Synchronized
    fun clearAll(context: Context) {
        saveItemsInternal(context, emptyList())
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

    private fun saveItemsInternal(context: Context, items: List<ClipboardItem>) {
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
        getPrefs(context).edit().putString(KEY_ITEMS, jsonArray.toString()).apply()
        cachedItems = items.toList()
        scheduleExpiry(context, items)
    }
}
