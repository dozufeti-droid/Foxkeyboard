package unicode.sinhala.keyboard

internal object FoxEnglishSentenceCase {
    fun needsCapital(before: String): Boolean {
        if (before.isBlank()) return true
        val last = before.indexOfLast { !it.isWhitespace() }
        if (before.substring(last + 1).any { it == '\n' || it == '\r' }) return true
        val end = before.substring(0, last + 1).trimEnd('"', '\'', ')', ']', '}', '”', '’')
        return end.lastOrNull() in listOf('.', '!', '?')
    }
}
