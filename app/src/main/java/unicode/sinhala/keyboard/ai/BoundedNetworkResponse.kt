package unicode.sinhala.keyboard.ai

import java.io.Reader

/**
 * Limit decoded response characters, including compressed HTTP responses.
 * Reject oversized bodies rather than parsing or committing truncated text.
 * This does not change provider prompts, request configuration or normal output.
 */
internal const val MAX_NETWORK_RESPONSE_CHARS = 1_048_576

internal class ResponseTooLargeException :
    IllegalStateException("Translation response exceeded the safe size limit")

internal fun Reader.readBoundedResponse(maxChars: Int = MAX_NETWORK_RESPONSE_CHARS): String {
    require(maxChars in 1..MAX_NETWORK_RESPONSE_CHARS)
    val result = StringBuilder(minOf(maxChars, 8192))
    val buffer = CharArray(minOf(maxChars, 8192))
    while (true) {
        val count = read(buffer, 0, buffer.size)
        if (count < 0) return result.toString()
        if (count == 0) {
            val next = read()
            if (next < 0) return result.toString()
            if (result.length == maxChars) throw ResponseTooLargeException()
            result.append(next.toChar())
            continue
        }
        if (count > maxChars - result.length) throw ResponseTooLargeException()
        result.append(buffer, 0, count)
    }
}
