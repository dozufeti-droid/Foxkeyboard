package unicode.sinhala.keyboard

import org.junit.Assert.*
import org.junit.Test

class FoxSuggestionCompletionTest {
    @Test fun englishSuffix() { assertEquals("lo", FoxSuggestionCompletion.suffix("Hel", "Hello")) }
    @Test fun sinhalaSuffix() { assertEquals("න්න", FoxSuggestionCompletion.suffix("අහ", "අහන්න")) }
    @Test fun exactWord() { assertEquals("", FoxSuggestionCompletion.suffix("hello", "hello")) }
    @Test fun rejectsUnrelatedWord() { assertNull(FoxSuggestionCompletion.suffix("hello", "world")) }
    @Test fun preservesUnicodeNormalization() { assertEquals("cole", FoxSuggestionCompletion.suffix("e\u0301", "école")) }
    @Test fun rejectsEmptyPrefix() { assertNull(FoxSuggestionCompletion.suffix("", "hello")) }
    @Test fun englishAutoSpace() {
        assertEquals(FoxSuggestionCompletion.Plan("", "Hello ", "lo "),
            FoxSuggestionCompletion.plan("Hel", "Hello", ""))
    }
    @Test fun sinhalaAutoSpace() {
        assertEquals(FoxSuggestionCompletion.Plan("", "අහන්න ", "න්න "),
            FoxSuggestionCompletion.plan("අහ", "අහන්න", ""))
    }
    @Test fun exactWordAddsSpace() {
        assertEquals(" ", FoxSuggestionCompletion.plan("hello", "hello", "")?.append)
    }
    @Test fun existingSpaceIsReused() {
        assertEquals(FoxSuggestionCompletion.Plan(" ", "Hello ", null),
            FoxSuggestionCompletion.plan("Hel", "Hello", " world"))
    }
    @Test fun midWordReplacesRightSuffix() {
        assertEquals(FoxSuggestionCompletion.Plan("lo ", "Hello ", null),
            FoxSuggestionCompletion.plan("Hel", "Hello", "lo world"))
    }
    @Test fun keepsExistingLineBreakAndPunctuation() {
        assertEquals("lo", FoxSuggestionCompletion.plan("Hel", "Hello", "\nworld")?.append)
        assertEquals("lo", FoxSuggestionCompletion.plan("Hel", "Hello", ", world")?.append)
    }
    @Test fun rejectsTruncatedRightWord() {
        assertNull(FoxSuggestionCompletion.plan("Hel", "Hello", "a".repeat(FoxSuggestionCompletion.RIGHT_CONTEXT_LIMIT)))
    }
    @Test fun nonPrefixSuggestionUsesSafeReplacement() {
        assertEquals(FoxSuggestionCompletion.Plan("", "world ", null),
            FoxSuggestionCompletion.plan("word", "world", ""))
    }
    @Test fun rejectsTruncatedLeftToken() {
        assertNull(FoxSuggestionCompletion.completeLeftToken("a".repeat(51)))
        assertEquals("hello", FoxSuggestionCompletion.completeLeftToken("a".repeat(45) + " hello"))
        assertEquals("අහ", FoxSuggestionCompletion.completeLeftToken("අහ"))
    }
    @Test fun avoidsBreakingCompoundWords() {
        assertNull(FoxSuggestionCompletion.plan("can", "can", "'t go"))
        assertNull(FoxSuggestionCompletion.plan("well", "well", "-known"))
    }
}
