package unicode.sinhala.keyboard

import java.text.Normalizer

/** Return only the safe missing suffix; never delete the existing draft. */
internal object FoxSuggestionCompletion {
    const val RIGHT_CONTEXT_LIMIT = 65
    const val LEFT_CONTEXT_LIMIT = 51

    /** Do not replace a suffix of a long word truncated by the editor read. */
    fun completeLeftToken(before: String): String? {
        val token = before.takeLastWhile { !it.isWhitespace() }
        if (before.length >= LEFT_CONTEXT_LIMIT && token.length == before.length) return null
        return token
    }

    data class Plan(val following: String, val replacement: String, val append: String?)

    /**
     * Complete a word and add one space. Reuse an existing space rather than
     * inserting a duplicate; preserve line breaks and attached punctuation.
     * A mid-word tap replaces the whole word, including the suffix at the cursor.
     */
    fun plan(typed: String, candidate: String, after: String): Plan? {
        if (typed.isEmpty() || candidate.isBlank() || candidate.any { it.isWhitespace() }) return null
        var tailEnd = 0
        while (tailEnd < after.length) {
            val cp = after.codePointAt(tailEnd)
            val type = Character.getType(cp)
            if (!Character.isLetterOrDigit(cp) &&
                type != Character.NON_SPACING_MARK.toInt() &&
                type != Character.COMBINING_SPACING_MARK.toInt() &&
                type != Character.ENCLOSING_MARK.toInt() &&
                cp != 0x200C && cp != 0x200D) break
            tailEnd += Character.charCount(cp)
        }
        // If the right word may have been truncated, do not replace part of it.
        if (tailEnd == after.length && after.length >= RIGHT_CONTEXT_LIMIT) return null
        val next = after.getOrNull(tailEnd)
        // Apostrophes and hyphens can connect lexical segments. Do not
        // insert spaces or replace only half of such a word.
        if (next != null && next in "'’-" && after.getOrNull(tailEnd + 1)?.isLetterOrDigit() == true) return null
        val consumeSpace = next == ' '
        val spacing = if (next == null || consumeSpace) " " else if (
            next.isWhitespace() || next in ".,!?;:)]}…") "" else " "
        val following = after.substring(0, tailEnd + if (consumeSpace) 1 else 0)
        val missing = if (following.isEmpty()) suffix(typed, candidate) else null
        return Plan(following, candidate + spacing, missing?.plus(spacing))
    }

    fun suffix(typed: String, candidate: String): String? {
        if (typed.isEmpty() || candidate.isEmpty()) return null
        if (candidate.startsWith(typed)) return candidate.substring(typed.length)
        val prefix = Normalizer.normalize(typed, Normalizer.Form.NFC)
        val word = Normalizer.normalize(candidate, Normalizer.Form.NFC)
        return if (word.startsWith(prefix)) word.substring(prefix.length) else null
    }
}
