package unicode.sinhala.keyboard

import android.view.inputmethod.InputConnection

/** Bounded local-only context. Never sent to a translation provider or persisted. */
internal data class FoxDraftContext(
    val before: String,
    val selected: String,
    val after: String
) {
    fun matches(editor: InputConnection): Boolean = this == capture(editor)

    companion object {
        private const val CONTEXT_CHARS = 64

        fun capture(editor: InputConnection): FoxDraftContext? = try {
            val before = editor.getTextBeforeCursor(CONTEXT_CHARS, 0)?.toString()
            val after = editor.getTextAfterCursor(CONTEXT_CHARS, 0)?.toString()
            if (before == null || after == null) null
            else FoxDraftContext(before, editor.getSelectedText(0)?.toString().orEmpty(), after)
        } catch (_: Exception) {
            null
        }
    }
}
