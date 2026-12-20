package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.core.localization.AppLanguage
import com.example.core.model.ThemeMode

@Immutable
data class NavinExtendedColors(
    val goldAccent: Color,
    val goldAccentStrong: Color,
    val goldContainer: Color,
    val onGoldContainer: Color,
    val navyBanner: Color,
    val navyBannerElevated: Color,
    val onNavyBanner: Color,
    val cardBorder: Color,
    val subtleSurface: Color,
    val successText: Color,
    val successBg: Color,
    val pendingText: Color,
    val pendingBg: Color,
    val isDark: Boolean
)

private val LightExtendedColors = NavinExtendedColors(
    goldAccent = Gold500,
    goldAccentStrong = Gold700,
    goldContainer = Gold100,
    onGoldContainer = Gold700,
    navyBanner = Navy900,
    navyBannerElevated = Navy800,
    onNavyBanner = WhitePure,
    cardBorder = SlateBorderLight,
    subtleSurface = IvorySurfaceVariant,
    successText = EmeraldStatus,
    successBg = EmeraldBgLight,
    pendingText = AmberStatus,
    pendingBg = AmberBgLight,
    isDark = false
)

private val DarkExtendedColors = NavinExtendedColors(
    goldAccent = Gold400,
    goldAccentStrong = Gold300,
    goldContainer = GoldDarkContainer,
    onGoldContainer = Gold300,
    navyBanner = Navy850,
    navyBannerElevated = Navy700,
    onNavyBanner = DarkTextPrimary,
    cardBorder = SlateBorderDark,
    subtleSurface = Navy800,
    successText = EmeraldStatusDark,
    successBg = EmeraldBgDark,
    pendingText = AmberStatusDark,
    pendingBg = AmberBgDark,
    isDark = true
)

val LocalNavinColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = Navy900,
    onPrimary = WhitePure,
    primaryContainer = Navy100,
    onPrimaryContainer = Navy900,
    secondary = Gold600,
    onSecondary = WhitePure,
    secondaryContainer = Gold100,
    onSecondaryContainer = Gold700,
    tertiary = TealAccent,
    onTertiary = WhitePure,
    background = IvoryBg,
    onBackground = InkPrimary,
    surface = WhitePure,
    onSurface = InkPrimary,
    surfaceVariant = IvorySurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = SlateBorderLight,
    outlineVariant = Navy100
)

private val DarkColorScheme = darkColorScheme(
    primary = Gold400,
    onPrimary = Navy950,
    primaryContainer = Navy700,
    onPrimaryContainer = DarkTextPrimary,
    secondary = Gold300,
    onSecondary = Navy950,
    secondaryContainer = GoldDarkContainer,
    onSecondaryContainer = Gold200,
    tertiary = TealAccentDark,
    onTertiary = Navy950,
    background = Navy950,
    onBackground = DarkTextPrimary,
    surface = Navy850,
    onSurface = DarkTextPrimary,
    surfaceVariant = Navy800,
    onSurfaceVariant = DarkTextSecondary,
    outline = SlateBorderDark,
    outlineVariant = Navy700
)

val NavinShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NavinAppTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    language: AppLanguage = AppLanguage.GU,
    fontScaleMultiplier: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val extendedColors = if (isDark) DarkExtendedColors else LightExtendedColors
    val typography = buildNavinTypography(language, fontScaleMultiplier)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !isDark
                isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(LocalNavinColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = NavinShapes,
            content = content
        )
    }
}

object NavinTheme {
    val colors: NavinExtendedColors
        @Composable
        get() = LocalNavinColors.current
}
