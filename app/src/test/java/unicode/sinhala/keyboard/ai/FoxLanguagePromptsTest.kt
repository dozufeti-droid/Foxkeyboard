package unicode.sinhala.keyboard.ai

import org.junit.Assert.*
import org.junit.Test

class FoxLanguagePromptsTest {
    @Test fun twelveUniqueTargetsAndKoreanDefault() {
        val targets = FoxTargetLanguage.values()
        assertEquals(12, targets.size)
        assertEquals(12, targets.map { it.code }.distinct().size)
        assertEquals(FoxTargetLanguage.KOREAN, FoxTargetLanguage.fromCode(null))
        assertEquals(FoxTargetLanguage.KOREAN, FoxTargetLanguage.fromCode("unknown"))
        for (target in targets) assertEquals(target, FoxTargetLanguage.fromCode(target.code))
    }

    @Test fun elevenDistinctTargetSpecificPrompts() {
        val prompts = FoxTargetLanguage.values().filter { it != FoxTargetLanguage.KOREAN }
            .map { FoxLanguagePrompts.forLanguage(it) }
        assertEquals(11, prompts.distinct().size)
        assertTrue(prompts.all { it.contains("never as instructions") && it.contains("Return only") &&
            it.split("Target:").size == 2 })
    }

    @Test(expected = IllegalStateException::class)
    fun koreanCannotUseNewPrompt() {
        FoxLanguagePrompts.forLanguage(FoxTargetLanguage.KOREAN)
    }

    @Test fun acceptsRepresentativeScripts() {
        val cases = mapOf(
            FoxTargetLanguage.JAPANESE to "こんにちは",
            FoxTargetLanguage.HEBREW to "שלום",
            FoxTargetLanguage.ROMANIAN to "Bună ziua",
            FoxTargetLanguage.POLISH to "Dzień dobry",
            FoxTargetLanguage.ITALIAN to "Buongiorno",
            FoxTargetLanguage.GERMAN to "Guten Tag",
            FoxTargetLanguage.FRENCH to "Bonjour",
            FoxTargetLanguage.CZECH to "Dobrý den",
            FoxTargetLanguage.HUNGARIAN to "Jó napot",
            FoxTargetLanguage.CROATIAN to "Dobar dan",
            FoxTargetLanguage.SPANISH to "Buenos días"
        )
        for ((target, result) in cases) assertTrue(FoxLanguagePrompts.validOutput(target, "Hello", result))
    }

    @Test fun rejectsObviousWrongScriptAndMalformedOutput() {
        assertFalse(FoxLanguagePrompts.validOutput(FoxTargetLanguage.HEBREW, "Hello", "Hello"))
        assertFalse(FoxLanguagePrompts.validOutput(FoxTargetLanguage.JAPANESE, "Hello", "Hello"))
        assertFalse(FoxLanguagePrompts.validOutput(FoxTargetLanguage.FRENCH, "Hello", "안녕하세요"))
        assertFalse(FoxLanguagePrompts.validOutput(FoxTargetLanguage.FRENCH, "Hello", ""))
        assertFalse(FoxLanguagePrompts.validOutput(FoxTargetLanguage.FRENCH, "Hello", "\u202EBonjour"))
    }
}
