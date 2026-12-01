package unicode.sinhala.keyboard

import org.junit.Assert.assertEquals
import org.junit.Test

class FoxEnglishSentenceCaseTest {
    @Test fun sentenceBoundaries() {
        val cases = mapOf("" to true, "  " to true, "Hello" to false,
            "Hello " to false, "Hello. " to true, "Hello?" to true,
            "Great! " to true, "Hello\n  " to true, "Hello, " to false,
            "Hello. Next" to false, "3.14" to false)
        cases.forEach { (before, expected) ->
            assertEquals(before, expected, FoxEnglishSentenceCase.needsCapital(before))
        }
    }
}
