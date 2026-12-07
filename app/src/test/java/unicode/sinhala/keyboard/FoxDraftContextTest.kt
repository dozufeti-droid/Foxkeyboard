package unicode.sinhala.keyboard

import android.view.inputmethod.InputConnection
import java.lang.reflect.Proxy
import org.junit.Assert.*
import org.junit.Test

class FoxDraftContextTest {
    private class Draft(var before: String?, var selected: String?, var after: String?) {
        val editor = Proxy.newProxyInstance(
            InputConnection::class.java.classLoader,
            arrayOf(InputConnection::class.java)
        ) { _, method, _ ->
            when (method.name) {
                "getTextBeforeCursor" -> before
                "getSelectedText" -> selected
                "getTextAfterCursor" -> after
                else -> error("Unexpected method: ${method.name}")
            }
        } as InputConnection
    }

    @Test fun unchangedContextMatches() {
        val draft = Draft("hello", null, "")
        val context = FoxDraftContext.capture(draft.editor)!!
        assertTrue(context.matches(draft.editor))
    }

    @Test fun sameSelectionDifferentSurroundingsIsRejected() {
        val draft = Draft("first ", "word", " end")
        val context = FoxDraftContext.capture(draft.editor)!!
        draft.before = "second "
        assertFalse(context.matches(draft.editor))
        draft.before = "first "
        draft.after = " changed"
        assertFalse(context.matches(draft.editor))
    }

    @Test fun selectionChangeAndUnavailableContextAreRejected() {
        val draft = Draft("hello", null, "world")
        val context = FoxDraftContext.capture(draft.editor)!!
        draft.selected = "x"
        assertFalse(context.matches(draft.editor))
        draft.after = null
        assertNull(FoxDraftContext.capture(draft.editor))
        assertFalse(context.matches(draft.editor))
    }
}
