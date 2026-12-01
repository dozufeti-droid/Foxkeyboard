package unicode.sinhala.keyboard

internal object FoxEnglishSentenceCase {
    private val abbreviation = Regex("(?i)(?:^|\\s)(?:mr|mrs|ms|dr|prof|sr|jr|st|vs|etc|e\\.g|i\\.e)\\.$")
    fun needsCapital(before: String): Boolean {
        if (before.isBlank()) return true
        val last = before.indexOfLast { !it.isWhitespace() }
        if (before.substring(last + 1).any { it == '\n' || it == '\r' }) return true
        val end = before.substring(0, last + 1).trimEnd('"', '\'', ')', ']', '}', '”', '’')
        if (end.endsWith(".")) {
            if (abbreviation.containsMatchIn(end)) return false
            if (Regex("(?:^|\\s)(?:[A-Za-z]\\.){1,}$").containsMatchIn(end)) return false
            if (last == before.lastIndex && end.dropLast(1).lastOrNull()?.isDigit() == true) return false
        }
        return end.lastOrNull() in listOf('.', '!', '?')
    }
    fun matchPrefixCase(prefix: String, word: String): String {
        if (prefix.isEmpty() || word.isEmpty()) return word
        val letters = prefix.filter { it.isLetter() }
        return when {
            letters.length > 1 && letters.all { it.isUpperCase() } -> word.uppercase(java.util.Locale.ROOT)
            prefix.first().isUpperCase() -> word.replaceFirstChar { it.uppercase(java.util.Locale.ROOT) }
            else -> word
        }
    }
}
