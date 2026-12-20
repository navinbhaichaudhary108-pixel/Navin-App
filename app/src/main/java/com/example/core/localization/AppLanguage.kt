package com.example.core.localization

enum class AppLanguage(
    val code: String,
    val nativeLabel: String,
    val shortBadge: String,
    val englishName: String
) {
    GU(code = "gu", nativeLabel = "ગુજરાતી", shortBadge = "ગુજ", englishName = "Gujarati"),
    HI(code = "hi", nativeLabel = "हिन्दी", shortBadge = "हिन्", englishName = "Hindi"),
    EN(code = "en", nativeLabel = "English", shortBadge = "EN", englishName = "English");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: GU
    }
}
