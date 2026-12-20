package com.example.core.orchestrator

import com.example.core.localization.AppLanguage

enum class LanguagePreference(val wireValue: String, val shortLabel: String) {
    AUTO("auto", "Auto"),
    GU("gu", "ગુજરાતી"),
    HI("hi", "हिन्दी"),
    EN("en", "English");

    companion object {
        fun fromWire(value: String?): LanguagePreference =
            entries.firstOrNull { it.wireValue == value } ?: AUTO
    }
}

data class LanguageResolution(
    val detectedLanguage: AppLanguage,
    val responseLanguage: AppLanguage,
    val wasManualOverride: Boolean
)

/**
 * Detects Gujarati (U+0A80..U+0AFF), Hindi/Devanagari (U+0900..U+097F), or English
 * and applies manual language preference override cleanly.
 */
object LanguageDetector {

    fun detectScriptLanguage(text: String, fallback: AppLanguage = AppLanguage.GU): AppLanguage {
        if (text.isBlank()) return fallback
        var gujaratiCount = 0
        var devanagariCount = 0
        var latinCount = 0

        for (ch in text) {
            when (ch.code) {
                in 0x0A80..0x0AFF -> gujaratiCount++
                in 0x0900..0x097F -> devanagariCount++
                in 0x0041..0x005A, in 0x0061..0x007A -> latinCount++
            }
        }

        return when {
            gujaratiCount > 0 && gujaratiCount >= devanagariCount -> AppLanguage.GU
            devanagariCount > 0 && devanagariCount > gujaratiCount -> AppLanguage.HI
            latinCount > 0 -> AppLanguage.EN
            else -> fallback
        }
    }

    fun resolve(
        text: String,
        manualPreference: LanguagePreference,
        appDefaultLanguage: AppLanguage = AppLanguage.GU
    ): LanguageResolution {
        val detected = detectScriptLanguage(text, fallback = appDefaultLanguage)
        return when (manualPreference) {
            LanguagePreference.AUTO -> LanguageResolution(
                detectedLanguage = detected,
                responseLanguage = detected,
                wasManualOverride = false
            )
            LanguagePreference.GU -> LanguageResolution(
                detectedLanguage = detected,
                responseLanguage = AppLanguage.GU,
                wasManualOverride = true
            )
            LanguagePreference.HI -> LanguageResolution(
                detectedLanguage = detected,
                responseLanguage = AppLanguage.HI,
                wasManualOverride = true
            )
            LanguagePreference.EN -> LanguageResolution(
                detectedLanguage = detected,
                responseLanguage = AppLanguage.EN,
                wasManualOverride = true
            )
        }
    }
}
