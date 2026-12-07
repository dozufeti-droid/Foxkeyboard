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
     * Local phonetic typing only: use the old short delete/commit batch instead
     * of extracted-text selection changes or reads between deletion and commit.
     * Custom editors may report a stale snapshot until the batch ends.
     * Never use this path for AI translations, suggestions or clipboard text.
     */
    fun replaceLocalTypingSuffix(ic: InputConnection, before: String,
                                 original: String, replacement: String): Boolean {
        if (original.isEmpty() || !before.endsWith(original) ||
            original.length > 256 || replacement.length > 256) return false
        val points = original.codePointCount(0, original.length)
        if (FoxCodePointDeletion.suffix(before, points) != original) return false
        return try {
            if (!ic.getSelectedText(0).isNullOrEmpty()) return false
            // Verify the small suffix immediately before the batch.
            if (ic.getTextBeforeCursor(original.length, 0)?.toString() != original) return false
            ic.beginBatchEdit()
            var deleted = false
            var accepted = false
            try {
                deleted = FoxCodePointDeletion.deleteBeforeCursor(ic, points)
                if (!deleted) return false
                accepted = replacement.isEmpty() ||
                    runCatching { ic.commitText(replacement, 1) }.getOrDefault(false)
            } finally { runCatching { ic.endBatchEdit() } }
            if (deleted && !accepted) {
                // Do not restore blindly: only attempt recovery if the editor
                // confirms the cursor is still at the verified prior prefix.
                val prefix = before.dropLast(original.length).takeLast(64)
                if (prefix.isNotEmpty() && ic.getSelectedText(0).isNullOrEmpty() &&
                    ic.getTextBeforeCursor(64, 0)?.toString() == prefix) {
                    runCatching { ic.commitText(original, 1) }
                }
            }
            accepted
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
