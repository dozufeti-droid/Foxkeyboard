package unicode.sinhala.keyboard

import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection

/** Never delete a draft before its replacement has been accepted by the editor. */
internal object FoxSafeEditor {
    private fun snapshot(ic: InputConnection, hint: Int = 100_000) = ic.getExtractedText(
        ExtractedTextRequest().apply { hintMaxChars = hint }, 0)

    fun replace(ic: InputConnection, original: String, replacement: String, selected: Boolean,
                expectedContext: FoxDraftContext? = null, following: String = "",
                snapshotHint: Int = 100_000): Boolean {
        if (original.isEmpty() || replacement.isEmpty()) return false
        return try {
            if (!ic.finishComposingText()) return false
            if (expectedContext != null && !expectedContext.matches(ic)) return false
            if (selected) {
                if (following.isNotEmpty() || ic.getSelectedText(0)?.toString() != original) return false
                return ic.commitText(replacement, 1)
            }
            if (!ic.getSelectedText(0).isNullOrEmpty()) return false
            val snap = snapshot(ic, snapshotHint) ?: return false
            val text = snap.text?.toString() ?: return false
            val end = snap.selectionEnd
            val start = end - original.length
            if (snap.partialStartOffset != -1 || snap.selectionStart != end ||
                start < 0 || end > text.length || text.substring(start, end) != original ||
                ic.getTextBeforeCursor(original.length, 0)?.toString() != original) return false
            if (following.length > text.length - end ||
                text.substring(end, end + following.length) != following ||
                (following.isNotEmpty() && ic.getTextAfterCursor(following.length, 0)?.toString() != following)) return false
            val expectedSelection = original + following
            val absoluteEnd = snap.startOffset + end
            val replacementEnd = absoluteEnd + following.length
            ic.beginBatchEdit()
            var selectionSet = false
            var accepted = false
            try {
                if (!ic.setSelection(snap.startOffset + start, replacementEnd)) return false
                selectionSet = true
                if (ic.getSelectedText(0)?.toString() != expectedSelection) return false
                accepted = ic.commitText(replacement, 1)
                accepted
            } finally {
                // Restore only our own temporary selection, never a new selection
                // made by the app/user. A cleanup exception must not turn a
                // successful commit into a reported failure.
                if (selectionSet && !accepted) runCatching {
                    if (ic.getSelectedText(0)?.toString() == expectedSelection)
                        ic.setSelection(absoluteEnd, absoluteEnd)
                }
                runCatching { ic.endBatchEdit() }
            }
        } catch (_: Exception) { false }
    }

    /**
     * Compatibility path only for short local typing edits in editors that
     * cannot reliably expose ExtractedText/absolute selections. Never used
     * for translation or clipboard replacement.
     */
    fun replaceLocalTypingSuffix(ic: InputConnection, original: String, replacement: String): Boolean {
        if (original.isEmpty() || original.length > 16 || replacement.isEmpty() ||
            replacement.length > 32) return false
        return try {
            if (!ic.finishComposingText() || !ic.getSelectedText(0).isNullOrEmpty()) return false
            val before = ic.getTextBeforeCursor(64 + original.length, 0)?.toString() ?: return false
            val after = ic.getTextAfterCursor(32, 0)?.toString() ?: return false
            if (!before.endsWith(original)) return false
            val prefix = before.dropLast(original.length).takeLast(64)
            fun unchangedAfterDelete(): Boolean =
                ic.getSelectedText(0).isNullOrEmpty() &&
                    ic.getTextBeforeCursor(64, 0)?.toString() == prefix &&
                    ic.getTextAfterCursor(32, 0)?.toString() == after
            ic.beginBatchEdit()
            try {
                if (!ic.deleteSurroundingText(original.length, 0)) return false
                if (!unchangedAfterDelete()) return false
                val accepted = runCatching { ic.commitText(replacement, 1) }.getOrDefault(false)
                if (!accepted && unchangedAfterDelete()) {
                    // Best-effort recovery only while the cursor/context is still ours.
                    runCatching { ic.commitText(original, 1) }
                }
                accepted
            } finally { runCatching { ic.endBatchEdit() } }
        } catch (_: Exception) { false }
    }

    fun moveCursor(ic: InputConnection, right: Boolean): Boolean {
        return try {
            val snap = snapshot(ic) ?: return false
            val text = snap.text?.toString() ?: return false
            val pos = if (right) maxOf(snap.selectionStart, snap.selectionEnd) else minOf(snap.selectionStart, snap.selectionEnd)
            if (snap.partialStartOffset != -1 || pos !in 0..text.length) return false
            val next = if (snap.selectionStart != snap.selectionEnd) pos else when {
                right && pos < text.length -> text.offsetByCodePoints(pos, 1)
                !right && pos > 0 -> text.offsetByCodePoints(pos, -1)
                else -> pos
            }
            val target = snap.startOffset + next
            ic.setSelection(target, target)
        } catch (_: Exception) { false }
    }
}
