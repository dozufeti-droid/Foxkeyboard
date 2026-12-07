package ime.suggest

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.Normalizer
import java.util.Locale
import java.util.NavigableSet
import java.util.TreeSet

/** DKEY_TENK2026: 10k shipped words + up to 10k learned words, all offline. */
class SuggestionEngine(private val context: Context) {
    // Constructor runs on the IME main thread. Open/migrate SQLite only from IO callers.
    private val personalWords by lazy { FoxPersonalDictionary(context.applicationContext) }
    private val initMutex = Mutex()
    @Volatile private var builtIn: NavigableSet<String> = TreeSet<String>()
    @Volatile private var initialized = false

    suspend fun initializeIfNeeded() {
        if (initialized) return
        withContext(Dispatchers.IO) {
            initMutex.withLock {
                if (initialized) return@withLock
                // Prewarm learned words independently: a database failure must not
                // prevent the built-in dictionary from being used.
                runCatching { personalWords }
                val loaded = TreeSet<String>()
                try {
                    context.assets.open("dkey_builtin_10000.txt").bufferedReader(Charsets.UTF_8).useLines { lines ->
                        for (line in lines) {
                            if (line.isBlank() || line.startsWith("#")) continue
                            loaded.add(Normalizer.normalize(line.trim(), Normalizer.Form.NFC).lowercase(Locale.ROOT))
                        }
                    }
                } catch (_: Exception) {
                    // Keep personal suggestions available if bundled assets cannot be read.
                }
                builtIn = loaded // Immutable after publication; no concurrent mutations.
                initialized = true
            }
        }
    }

    fun suggest(prefix: String, limit: Int = 5): List<String> {
        val key = Normalizer.normalize(prefix.trim(), Normalizer.Form.NFC).lowercase(Locale.ROOT)
        if (key.isEmpty() || key.length > 32 || limit <= 0 || key.any { it.isWhitespace() })
            return emptyList()
        val max = limit.coerceIn(1, 8)
        val learned = runCatching { personalWords.suggestions(key, max) }.getOrDefault(emptyList())
        if (learned.size >= max) return learned
        val others = ArrayList<String>()
        val iterator = builtIn.tailSet(key, true).iterator()
        // Bound candidate work per keypress; never search every one of the 10,000 words.
        while (iterator.hasNext() && others.size < 96) {
            val word = iterator.next()
            if (!word.startsWith(key)) break
            if (word != key && word !in learned) others.add(word)
        }
        others.sortWith(compareBy<String> { it.length }.thenBy { it })
        return learned + others.take(max - learned.size)
    }

    fun recordAccepted(word: String, lang: LanguageDetector.Language) {
        runCatching { personalWords.remember(word) }
    }
    fun recordTypedWord(word: String) {
        runCatching { personalWords.remember(word) }
    }
    // SQLite writes commit at completed-word boundaries; do not open a database on teardown.
    fun flushTypedWords() { }
}
