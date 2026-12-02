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
}
