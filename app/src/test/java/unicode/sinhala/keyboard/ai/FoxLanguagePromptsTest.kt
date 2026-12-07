package unicode.sinhala.keyboard.ai

import org.junit.Assert.*
import org.junit.Test

class FoxLanguagePromptsTest {
    @Test fun fortyTwoUniqueTargetsAndKoreanDefault() {
        val targets = FoxTargetLanguage.values()
        assertEquals(42, targets.size)
        assertEquals(42, targets.map { it.code }.distinct().size)
        assertEquals(FoxTargetLanguage.KOREAN, FoxTargetLanguage.fromCode(null))
        assertEquals(FoxTargetLanguage.KOREAN, FoxTargetLanguage.fromCode("unknown"))
        for (target in targets) assertEquals(target, FoxTargetLanguage.fromCode(target.code))
    }

    @Test fun fortyTwoIndependentDirectPrompts() {
        val targets = FoxTargetLanguage.values()
        val prompts = targets.map { FoxLanguagePrompts.forLanguage(it) }
        assertEquals(42, prompts.distinct().size)
        for ((target, prompt) in targets.zip(prompts)) {
            assertTrue(prompt.contains("Sri Lankan Sinhala"))
            assertTrue(prompt.contains("never use an intermediate English translation"))
            assertTrue(prompt.contains("Return only the final ${target.promptName} translation"))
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
            FoxTargetLanguage.SPANISH to "Buenos días",
            FoxTargetLanguage.CHINESE_SIMPLIFIED to "你好",
            FoxTargetLanguage.CHINESE_TRADITIONAL to "您好",
            FoxTargetLanguage.TAMIL to "வணக்கம்",
            FoxTargetLanguage.HINDI to "नमस्ते",
            FoxTargetLanguage.BENGALI to "নমস্কার",
            FoxTargetLanguage.URDU to "السلام علیکم",
            FoxTargetLanguage.NEPALI to "नमस्कार",
            FoxTargetLanguage.ARABIC to "مرحبا",
            FoxTargetLanguage.PERSIAN to "سلام",
            FoxTargetLanguage.RUSSIAN to "Здравствуйте",
            FoxTargetLanguage.UKRAINIAN to "Добрий день",
            FoxTargetLanguage.PORTUGUESE_BRAZIL to "Olá",
            FoxTargetLanguage.TURKISH to "Merhaba",
            FoxTargetLanguage.VIETNAMESE to "Xin chào",
            FoxTargetLanguage.THAI to "สวัสดี",
            FoxTargetLanguage.INDONESIAN to "Selamat pagi",
            FoxTargetLanguage.MALAY to "Selamat pagi",
            FoxTargetLanguage.FILIPINO to "Magandang umaga",
            FoxTargetLanguage.DUTCH to "Goedemorgen",
            FoxTargetLanguage.GREEK to "Καλημέρα",
            FoxTargetLanguage.SWEDISH to "God morgon",
            FoxTargetLanguage.NORWEGIAN to "God morgen",
            FoxTargetLanguage.DANISH to "Godmorgen",
            FoxTargetLanguage.FINNISH to "Hyvää huomenta",
            FoxTargetLanguage.BULGARIAN to "Здравейте",
            FoxTargetLanguage.SLOVAK to "Dobrý deň",
            FoxTargetLanguage.SERBIAN to "Dobar dan",
            FoxTargetLanguage.BURMESE to "မင်္ဂလာပါ",
            FoxTargetLanguage.KHMER to "សួស្តី",
            FoxTargetLanguage.SWAHILI to "Habari"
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
        assertFalse(FoxLanguagePrompts.validOutput(FoxTargetLanguage.ARABIC, "Hello", "Hello"))
        assertFalse(FoxLanguagePrompts.validOutput(FoxTargetLanguage.TAMIL, "Hello", "Hello"))
        assertFalse(FoxLanguagePrompts.validOutput(FoxTargetLanguage.CHINESE_SIMPLIFIED, "Hello", "Hello"))
        assertFalse(FoxLanguagePrompts.validOutput(FoxTargetLanguage.THAI, "Hello", "Hello"))
        assertFalse(FoxLanguagePrompts.validOutput(FoxTargetLanguage.RUSSIAN, "Hello", "Hello"))
        assertFalse(FoxLanguagePrompts.validOutput(FoxTargetLanguage.GREEK, "Hello", "Hello"))
        assertFalse(FoxLanguagePrompts.validOutput(FoxTargetLanguage.FRENCH, "Hello", "\u202EBonjour"))
    }
}
