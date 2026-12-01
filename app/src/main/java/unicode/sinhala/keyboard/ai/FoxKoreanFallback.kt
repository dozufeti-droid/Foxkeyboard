package unicode.sinhala.keyboard.ai

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Papago remains primary; Gemini is an explicit, per-request opt-in backup. */
internal object FoxKoreanFallback {
    const val PREF_KEY = "fox_papago_gemini_fallback_enabled"

    fun enabled(context: Context): Boolean =
        context.getSharedPreferences("prefs", Context.MODE_PRIVATE).getBoolean(PREF_KEY, false)

    suspend fun translate(papago: suspend () -> String, allowFallback: () -> Boolean,
                          gemini: suspend () -> String): String {
        try {
            return papago()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            if (!allowFallback()) throw e
        }
        currentCoroutineContext().ensureActive()
        val answer = gemini()
        check(PapagoWire.validKorean(answer)) { "Invalid Gemini Korean response" }
        return answer
    }
}
