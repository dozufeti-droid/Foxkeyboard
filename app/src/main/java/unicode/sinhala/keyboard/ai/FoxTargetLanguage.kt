package unicode.sinhala.keyboard.ai

import android.content.Context

/** Exactly one persisted outgoing target. Korean remains the default. */
internal enum class FoxTargetLanguage(
    val code: String, val label: String, val flag: String, val nativeLabel: String,
    val promptName: String = label, val shortLabel: String = label
) {
    KOREAN("ko", "Korean", "🇰🇷", "한국어"),
    JAPANESE("ja", "Japanese", "🇯🇵", "日本語"),
    HEBREW("he", "Hebrew", "🇮🇱", "עברית"),
    ROMANIAN("ro", "Romanian", "🇷🇴", "Română"),
    POLISH("pl", "Polish", "🇵🇱", "Polski"),
    ITALIAN("it", "Italian", "🇮🇹", "Italiano"),
    GERMAN("de", "German", "🇩🇪", "Deutsch"),
    FRENCH("fr", "French", "🇫🇷", "Français"),
    CZECH("cs", "Czech", "🇨🇿", "Čeština"),
    HUNGARIAN("hu", "Hungarian", "🇭🇺", "Magyar"),
    CROATIAN("hr", "Croatian", "🇭🇷", "Hrvatski"),
    SPANISH("es", "Spanish", "🇪🇸", "Español"),
    CHINESE_SIMPLIFIED("zh-Hans", "Chinese (Simplified)", "🇨🇳", "简体中文", "Mandarin Chinese", "Chinese (简)"),
    CHINESE_TRADITIONAL("zh-Hant", "Chinese (Traditional)", "🇹🇼", "繁體中文", "Mandarin Chinese", "Chinese (繁)"),
    TAMIL("ta", "Tamil", "🇮🇳", "தமிழ்", "Tamil"),
    HINDI("hi", "Hindi", "🇮🇳", "हिन्दी", "Hindi"),
    BENGALI("bn", "Bengali", "🇧🇩", "বাংলা", "Bengali"),
    URDU("ur", "Urdu", "🇵🇰", "اردو", "Urdu"),
    NEPALI("ne", "Nepali", "🇳🇵", "नेपाली", "Nepali"),
    ARABIC("ar", "Arabic", "🇸🇦", "العربية", "Arabic"),
    PERSIAN("fa", "Persian", "🇮🇷", "فارسی", "Persian"),
    RUSSIAN("ru", "Russian", "🇷🇺", "Русский", "Russian"),
    UKRAINIAN("uk", "Ukrainian", "🇺🇦", "Українська", "Ukrainian"),
    PORTUGUESE_BRAZIL("pt-BR", "Portuguese (Brazil)", "🇧🇷", "Português (Brasil)", "Brazilian Portuguese", "Portuguese"),
    TURKISH("tr", "Turkish", "🇹🇷", "Türkçe", "Turkish"),
    VIETNAMESE("vi", "Vietnamese", "🇻🇳", "Tiếng Việt", "Vietnamese"),
    THAI("th", "Thai", "🇹🇭", "ไทย", "Thai"),
    INDONESIAN("id", "Indonesian", "🇮🇩", "Bahasa Indonesia", "Indonesian"),
    MALAY("ms", "Malay", "🇲🇾", "Bahasa Melayu", "Malay"),
    FILIPINO("fil", "Filipino", "🇵🇭", "Filipino", "Filipino"),
    DUTCH("nl", "Dutch", "🇳🇱", "Nederlands", "Dutch"),
    GREEK("el", "Greek", "🇬🇷", "Ελληνικά", "Greek"),
    SWEDISH("sv", "Swedish", "🇸🇪", "Svenska", "Swedish"),
    NORWEGIAN("nb", "Norwegian (Bokmål)", "🇳🇴", "Norsk bokmål", "Norwegian Bokmål", "Norwegian"),
    DANISH("da", "Danish", "🇩🇰", "Dansk", "Danish"),
    FINNISH("fi", "Finnish", "🇫🇮", "Suomi", "Finnish"),
    BULGARIAN("bg", "Bulgarian", "🇧🇬", "Български", "Bulgarian"),
    SLOVAK("sk", "Slovak", "🇸🇰", "Slovenčina", "Slovak"),
    SERBIAN("sr-Latn", "Serbian (Latin)", "🇷🇸", "Srpski (latinica)", "Serbian", "Serbian"),
    BURMESE("my", "Burmese", "🇲🇲", "မြန်မာဘာသာ", "Burmese"),
    KHMER("km", "Khmer", "🇰🇭", "ភាសាខ្មែរ", "Khmer"),
    SWAHILI("sw", "Swahili", "🇰🇪", "Kiswahili", "Swahili");

    val buttonLabel: String get() = "$flag $shortLabel"

    companion object {
        const val PREF_KEY = "fox_active_translation_language"
        fun fromCode(code: String?): FoxTargetLanguage = values().firstOrNull { it.code == code } ?: KOREAN
        fun selected(context: Context): FoxTargetLanguage = fromCode(
            context.getSharedPreferences("prefs", Context.MODE_PRIVATE).getString(PREF_KEY, null))
        fun select(context: Context, target: FoxTargetLanguage) {
            val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
            if (prefs.getString(PREF_KEY, null) != target.code)
                prefs.edit().putString(PREF_KEY, target.code).apply()
        }
    }
}
