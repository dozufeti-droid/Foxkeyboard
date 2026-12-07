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

    @Test fun twelveIndependentDirectPrompts() {
        val targets = FoxTargetLanguage.values()
        val prompts = targets.map { FoxLanguagePrompts.forLanguage(it) }
        assertEquals(12, prompts.distinct().size)
        for ((target, prompt) in targets.zip(prompts)) {
            assertTrue(prompt.contains("Sri Lankan Sinhala"))
            assertTrue(prompt.contains("never use an intermediate English translation"))
            assertTrue(prompt.contains("Return only the final ${target.label} translation"))
            assertTrue(prompt.contains("සර්") && prompt.contains("මැඩම්"))
            assertTrue(prompt.contains("respectful professional message"))
        }
    }

    @Test fun detectsProfessionalOpeningOnly() {
        for (text in listOf("සර්, මට උදව් කරන්න", "මැඩම් මට කියන්න", "Sir: please help", "  ser, mata puluwanda", "Madam, good morning"))
            assertTrue(FoxLanguagePrompts.isProfessionalAddress(text))
        for (text in listOf("මචං", "I told sir about it", "sirloin", "මම සර්ට කිව්වා"))
            assertFalse(FoxLanguagePrompts.isProfessionalAddress(text))
    }

    @Test fun acceptsRepresentativeScripts() {
        val cases = mapOf(
            FoxTargetLanguage.KOREAN to "안녕하세요",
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
        for ((target, result) in cases) {
            assertTrue(FoxLanguagePrompts.validOutput(target, "Hello", result))
            assertTrue(FoxLanguagePrompts.validOutput(target, "හෙලෝ", result))
        }
    }

    @Test fun rejectsObviousWrongScriptAndMalformedOutput() {
        assertFalse(FoxLanguagePrompts.validOutput(FoxTargetLanguage.HEBREW, "Hello", "Hello"))
        assertFalse(FoxLanguagePrompts.validOutput(FoxTargetLanguage.JAPANESE, "Hello", "Hello"))
        assertFalse(FoxLanguagePrompts.validOutput(FoxTargetLanguage.FRENCH, "Hello", "안녕하세요"))
        assertFalse(FoxLanguagePrompts.validOutput(FoxTargetLanguage.FRENCH, "Hello", ""))
        assertFalse(FoxLanguagePrompts.validOutput(FoxTargetLanguage.FRENCH, "Hello", "\u202EBonjour"))
    }
}
