package com.carlese.dispensa.app.data

enum class AppLanguage(val code: String, val label: String, val flag: String) {
    IT("it", "Italiano", "🇮🇹"),
    EN("en", "English", "🇬🇧"),
    FR("fr", "Français", "🇫🇷"),
    DE("de", "Deutsch", "🇩🇪"),
    ES("es", "Español", "🇪🇸"),
    RU("ru", "Русский", "🇷🇺"),
    ZH("zh", "中文", "🇨🇳"),
    JA("ja", "日本語", "🇯🇵"),
    PL("pl", "Polski", "🇵🇱");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: IT
    }
}
