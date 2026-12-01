package unicode.sinhala.keyboard.ai

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class FoxKoreanFallbackTest {
    @Test fun papagoSuccessNeverCallsGemini() = runBlocking {
        var calls = 0
        assertEquals("안녕하세요", FoxKoreanFallback.translate({ "안녕하세요" }, { true }, { calls++; "감사합니다" }))
        assertEquals(0, calls)
    }
    @Test fun disabledPropagatesPapagoFailure() = runBlocking {
        val error = IllegalStateException("Papago unavailable")
        var calls = 0
        try {
            FoxKoreanFallback.translate({ throw error }, { false }, { calls++; "안녕하세요" })
            fail("Expected original error")
        } catch (e: IllegalStateException) { assertSame(error, e) }
        assertEquals(0, calls)
    }
    @Test fun enabledUsesGeminiAfterFailure() = runBlocking {
        var calls = 0
        assertEquals("감사합니다", FoxKoreanFallback.translate({ error("Papago unavailable") }, { true }, { calls++; "감사합니다" }))
        assertEquals(1, calls)
    }
    @Test fun cancellationNeverCallsGemini() = runBlocking {
        var calls = 0
        try {
            FoxKoreanFallback.translate({ throw CancellationException("Cancelled") }, { true }, { calls++; "안녕하세요" })
            fail("Expected cancellation")
        } catch (_: CancellationException) { }
        assertEquals(0, calls)
    }
    @Test fun invalidGeminiResponseRejected() = runBlocking {
        try {
            FoxKoreanFallback.translate({ error("Papago unavailable") }, { true }, { "not Korean" })
            fail("Expected validation failure")
        } catch (e: IllegalStateException) { assertEquals("Invalid Gemini Korean response", e.message) }
    }
}
