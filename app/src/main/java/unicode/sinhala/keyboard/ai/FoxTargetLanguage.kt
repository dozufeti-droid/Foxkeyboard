package unicode.sinhala.keyboard.ai

import android.content.Context

/** Exactly one persisted outgoing target. Korean remains the default. */
internal enum class FoxTargetLanguage(val code: String, val label: String, val flag: String) {
    KOREAN("ko", "Korean", "🇰🇷"),
    JAPANESE("ja", "Japanese", "🇯🇵"),
    HEBREW("he", "Hebrew", "🇮🇱"),
    ROMANIAN("ro", "Romanian", "🇷🇴"),
    POLISH("pl", "Polish", "🇵🇱"),
    ITALIAN("it", "Italian", "🇮🇹"),
    GERMAN("de", "German", "🇩🇪"),
    FRENCH("fr", "French", "🇫🇷"),
    CZECH("cs", "Czech", "🇨🇿"),
    HUNGARIAN("hu", "Hungarian", "🇭🇺"),
    CROATIAN("hr", "Croatian", "🇭🇷"),
    SPANISH("es", "Spanish", "🇪🇸");

    val buttonLabel: String get() = "$flag $label"

    companion object {
        const val PREF_KEY = "fox_active_translation_language"
        fun fromCode(code: String?): FoxTargetLanguage = values().firstOrNull { it.code == code } ?: KOREAN
        fun selected(context: Context): FoxTargetLanguage = fromCode(
            context.getSharedPreferences("prefs", Context.MODE_PRIVATE).getString(PREF_KEY, null))
        fun select(context: Context, target: FoxTargetLanguage) {
            context.getSharedPreferences("prefs", Context.MODE_PRIVATE).edit().putString(PREF_KEY, target.code).apply()
        }
    }
}
