package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.localization.AppLanguage

val NotoSansGujaratiFamily = FontFamily(
    Font(R.font.noto_sans_gujarati, FontWeight.Normal),
    Font(R.font.noto_sans_gujarati, FontWeight.Medium),
    Font(R.font.noto_sans_gujarati, FontWeight.SemiBold),
    Font(R.font.noto_sans_gujarati, FontWeight.Bold)
)

val NotoSansDevanagariFamily = FontFamily(
    Font(R.font.noto_sans_devanagari, FontWeight.Normal),
    Font(R.font.noto_sans_devanagari, FontWeight.Medium),
    Font(R.font.noto_sans_devanagari, FontWeight.SemiBold),
    Font(R.font.noto_sans_devanagari, FontWeight.Bold)
)

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val PlayfairDisplayFamily = FontFamily(
    Font(R.font.playfair_display, FontWeight.Normal),
    Font(R.font.playfair_display, FontWeight.SemiBold),
    Font(R.font.playfair_display, FontWeight.Bold)
)

fun buildNavinTypography(
    language: AppLanguage,
    scaleMultiplier: Float = 1.0f
): Typography {
    val isIndic = language == AppLanguage.GU || language == AppLanguage.HI
    val displayFamily = when (language) {
        AppLanguage.GU -> NotoSansGujaratiFamily
        AppLanguage.HI -> NotoSansDevanagariFamily
        AppLanguage.EN -> PlayfairDisplayFamily
    }
    val bodyFamily = when (language) {
        AppLanguage.GU -> NotoSansGujaratiFamily
        AppLanguage.HI -> NotoSansDevanagariFamily
        AppLanguage.EN -> PlusJakartaSansFamily
    }
    // Indic scripts (Gujarati/Devanagari) need extra line-height for matras and ascenders.
    val lineBoost = if (isIndic) 1.18f else 1.0f

    fun sz(base: Float) = (base * scaleMultiplier).sp
    fun lh(base: Float) = (base * scaleMultiplier * lineBoost).sp

    return Typography(
        displaySmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = sz(28f),
            lineHeight = lh(36f),
            letterSpacing = if (isIndic) 0.sp else (-0.4).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = sz(24f),
            lineHeight = lh(32f),
            letterSpacing = if (isIndic) 0.sp else (-0.2).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Bold,
            fontSize = sz(20f),
            lineHeight = lh(28f),
            letterSpacing = 0.sp
        ),
        titleLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Bold,
            fontSize = sz(18f),
            lineHeight = lh(26f),
            letterSpacing = 0.sp
        ),
        titleMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = sz(15.5f),
            lineHeight = lh(22f),
            letterSpacing = 0.1.sp
        ),
        titleSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = sz(13.5f),
            lineHeight = lh(20f),
            letterSpacing = 0.1.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = sz(15f),
            lineHeight = lh(23f),
            letterSpacing = 0.1.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = sz(13.5f),
            lineHeight = lh(20f),
            letterSpacing = 0.15.sp
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = sz(12f),
            lineHeight = lh(18f),
            letterSpacing = 0.2.sp
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = sz(13.5f),
            lineHeight = lh(19f),
            letterSpacing = 0.1.sp
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = sz(11.5f),
            lineHeight = lh(16f),
            letterSpacing = 0.25.sp
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = sz(10.5f),
            lineHeight = lh(15f),
            letterSpacing = 0.3.sp
        )
    )
}
