package unicode.sinhala.keyboard

import android.os.Build
import android.view.inputmethod.InputConnection

/** API 23-compatible deletion without splitting a UTF-16 surrogate pair. */
internal object FoxCodePointDeletion {
    fun deleteBeforeCursor(editor: InputConnection, count: Int): Boolean {
        if (count == 0) return true
        if (count < 0 || count > Int.MAX_VALUE / 2) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            return editor.deleteSurroundingTextInCodePoints(count, 0)
        }
        val before = editor.getTextBeforeCursor(count * 2, 0) ?: return false
        val units = utf16UnitsBefore(before, count) ?: return false
        return editor.deleteSurroundingText(units, 0)
    }

    /** Return the exact suffix, without splitting a surrogate pair. */
    fun suffix(text: String, count: Int): String? =
        utf16UnitsBefore(text, count)?.let { text.takeLast(it) }

    /** Return null when the requested suffix is incomplete or malformed. */
    fun utf16UnitsBefore(text: CharSequence, count: Int): Int? {
        if (count < 0) return null
        var index = text.length
        repeat(count) {
            if (index == 0) return null
            val ch = text[--index]
            if (Character.isLowSurrogate(ch)) {
                if (index == 0 || !Character.isHighSurrogate(text[index - 1])) return null
                index--
            } else if (Character.isHighSurrogate(ch)) {
                return null
            }
        }
        return text.length - index
    }
}
