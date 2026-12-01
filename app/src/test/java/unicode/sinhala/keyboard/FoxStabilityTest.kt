package unicode.sinhala.keyboard

import org.junit.Assert.*
import org.junit.Test

class FoxStabilityTest {
    @Test fun capitalizationBoundaries() {
        assertTrue(FoxEnglishSentenceCase.needsCapital(""))
        assertTrue(FoxEnglishSentenceCase.needsCapital("Hello. "))
        assertTrue(FoxEnglishSentenceCase.needsCapital("Hello!"))
        assertTrue(FoxEnglishSentenceCase.needsCapital("Hello\n"))
        assertFalse(FoxEnglishSentenceCase.needsCapital("Dr. "))
        assertFalse(FoxEnglishSentenceCase.needsCapital("e.g. "))
        assertFalse(FoxEnglishSentenceCase.needsCapital("3."))
        assertFalse(FoxEnglishSentenceCase.needsCapital("3.14"))
    }
    @Test fun suggestionCase() {
        assertEquals("Hello", FoxEnglishSentenceCase.matchPrefixCase("He", "hello"))
        assertEquals("HELLO", FoxEnglishSentenceCase.matchPrefixCase("HE", "hello"))
        assertEquals("hello", FoxEnglishSentenceCase.matchPrefixCase("he", "hello"))
    }
}
