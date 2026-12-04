package com.example.core.i18n

enum class AppLanguage(
    val code: String,
    val nativeLabel: String,
    val regionNote: String
) {
    UZ("uz", "O'zbekcha (Lotin)", "Asosiy til"),
    RU("ru", "Русский", "Язык интерфейса"),
    EN("en", "English", "Interface language"),
    TG("tg", "Тоҷикӣ", "Забони интерфейс");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: UZ
    }
}
