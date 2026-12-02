package ime.imeui

import android.os.SystemClock
import android.view.View
import android.widget.TextView

/** The toolbar and the three equal-width suggestion cells are mutually exclusive. */
class TopBarController(
    private val suggestionContainer: View,
    private val toolbarButtons: View,
    private val clipboardButton: View
) {
    private var quickPaste: (() -> Unit)? = null
    private var quickPasteExpiry = 0L

    init {
        clipboardButton.setOnLongClickListener {
            val action = quickPaste
            if (action == null || SystemClock.elapsedRealtime() > quickPasteExpiry) {
                hideClipboardSuggestion()
                false
            } else {
                hideClipboardSuggestion()
                action()
                true
            }
        }
    }

    fun showNormal() {
        if (suggestionContainer.visibility != View.INVISIBLE) suggestionContainer.visibility = View.INVISIBLE
        if (toolbarButtons.visibility != View.VISIBLE) toolbarButtons.visibility = View.VISIBLE
    }

    // Keep the old quick paste capability without taking space away from the new toolbar.
    fun showClipboardSuggestion(text: String, onClick: (String) -> Unit) {
        if (text.isBlank()) return
        quickPasteExpiry = SystemClock.elapsedRealtime() + 60_000L
        quickPaste = { onClick(text) }
        clipboardButton.contentDescription = "Clipboard. Hold to paste recent copied text"
        val expiry = quickPasteExpiry
        clipboardButton.postDelayed({
            if (quickPasteExpiry == expiry) hideClipboardSuggestion()
        }, 60_000L)
    }

    fun hideClipboardSuggestion() {
        quickPaste = null
        quickPasteExpiry = 0L
        clipboardButton.contentDescription = "Clipboard"
    }

    fun showSuggestions(suggestions: List<String>, suggestionTextViews: List<TextView>, onClick: (String) -> Unit) {
        val visibleWords = suggestions.filter { it.isNotBlank() }.distinct().take(3)
        if (visibleWords.isEmpty()) {
            showNormal()
            return
        }
        if (toolbarButtons.visibility != View.INVISIBLE) toolbarButtons.visibility = View.INVISIBLE
        if (suggestionContainer.visibility != View.VISIBLE) suggestionContainer.visibility = View.VISIBLE
        for ((i, tv) in suggestionTextViews.withIndex()) {
            val word = visibleWords.getOrNull(i).orEmpty()
            if (tv.text?.toString() != word) tv.text = word
            val description = if (word.isEmpty()) null else word
            if (tv.contentDescription?.toString() != description) tv.contentDescription = description
            if (tv.visibility != View.VISIBLE) tv.visibility = View.VISIBLE
            if (tv.isEnabled != word.isNotEmpty()) tv.isEnabled = word.isNotEmpty()
            tv.setOnClickListener(if (word.isEmpty()) null else View.OnClickListener { onClick(word) })
        }
    }
}
