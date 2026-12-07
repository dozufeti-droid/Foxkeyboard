package unicode.sinhala.keyboard.ai

import java.io.StringReader
import org.junit.Assert.*
import org.junit.Test

class BoundedNetworkResponseTest {
    @Test fun preservesUnicodeAndExactLimit() {
        val text = "සිංහල 한국어 😀"
        assertEquals(text, StringReader(text).readBoundedResponse(text.length))
        assertEquals("", StringReader("").readBoundedResponse(1))
    }

    @Test(expected = ResponseTooLargeException::class)
    fun rejectsInsteadOfTruncating() {
        StringReader("abcd").readBoundedResponse(3)
    }

    @Test(expected = ResponseTooLargeException::class)
    fun rejectsOversizedResponseAcrossChunks() {
        StringReader("x".repeat(20_001)).readBoundedResponse(20_000)
    }

    @Test fun acceptsResponseAcrossChunks() {
        val text = "x".repeat(20_000)
        assertEquals(text, StringReader(text).readBoundedResponse(20_000))
    }
}
