package unicode.sinhala.keyboard

import java.text.Normalizer

/** Return only the safe missing suffix; never delete the existing draft. */
internal object FoxSuggestionCompletion {
    fun suffix(typed: String, candidate: String): String? {
        if (typed.isEmpty() || candidate.isEmpty()) return null
        if (candidate.startsWith(typed)) return candidate.substring(typed.length)
        val prefix = Normalizer.normalize(typed, Normalizer.Form.NFC)
        val word = Normalizer.normalize(candidate, Normalizer.Form.NFC)
        return if (word.startsWith(prefix)) word.substring(prefix.length) else null
    }
}
