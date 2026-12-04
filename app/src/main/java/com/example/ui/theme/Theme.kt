package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AppThemeMode(val wire: String) {
    DARK("DARK"),
    LIGHT("LIGHT"),
    SYSTEM("SYSTEM");

    companion object {
        fun fromWire(value: String?): AppThemeMode =
            entries.firstOrNull { it.wire == value } ?: DARK
    }
}

@Immutable
data class ItkodersExtendedColors(
    val isDark: Boolean,
    val glassSurface: Color,
    val glassBorder: Color,
    val cyanAccent: Color,
    val verifiedGreen: Color,
    val warningAmber: Color,
    val violetGlow: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color
)

val LocalExtendedColors = staticCompositionLocalOf {
    ItkodersExtendedColors(
        isDark = true,
        glassSurface = DeepNavyCard,
        glassBorder = DeepNavyBorder,
        cyanAccent = CyberCyan,
        verifiedGreen = EmeraldVerified,
        warningAmber = AmberHighlight,
        violetGlow = NeonViolet,
        heroGradientStart = DeepNavySurface,
        heroGradientEnd = DeepNavyElevated
    )
}

private val DarkPremiumColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = ElectricBlueDark,
    onPrimaryContainer = Color(0xFFDCE8FF),
    secondary = NeonViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF2E1E6B),
    onSecondaryContainer = NeonVioletSoft,
    tertiary = CyberCyan,
    onTertiary = DeepNavyVoid,
    tertiaryContainer = Color(0xFF003B4A),
    onTertiaryContainer = Color(0xFFB5F7FF),
    background = DeepNavyVoid,
    onBackground = DarkPrimaryInk,
    surface = DeepNavySurface,
    onSurface = DarkPrimaryInk,
    surfaceVariant = DeepNavyCard,
    onSurfaceVariant = DarkSecondaryInk,
    surfaceContainerLowest = DeepNavyVoid,
    surfaceContainerLow = DeepNavySurface,
    surfaceContainer = DeepNavyCard,
    surfaceContainerHigh = DeepNavyElevated,
    surfaceContainerHighest = Color(0xFF213163),
    outline = DeepNavyBorder,
    outlineVariant = Color(0xFF1A2852),
    error = CoralAlert,
    onError = Color.White
)

private val LightPremiumColorScheme = lightColorScheme(
    primary = Color(0xFF1565FF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE8FF),
    onPrimaryContainer = Color(0xFF00256E),
    secondary = Color(0xFF6200EA),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE2FF),
    onSecondaryContainer = Color(0xFF28006B),
    tertiary = Color(0xFF0097A7),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD3F8FC),
    onTertiaryContainer = Color(0xFF00363D),
    background = LightFrostBg,
    onBackground = LightNavyInk,
    surface = LightCardSurface,
    onSurface = LightNavyInk,
    surfaceVariant = LightElevatedSurface,
    onSurfaceVariant = LightSlateInk,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFE),
    surfaceContainer = LightCardSurface,
    surfaceContainerHigh = LightElevatedSurface,
    surfaceContainerHighest = Color(0xFFDDE7F9),
    outline = LightBorder,
    outlineVariant = Color(0xFFE5ECF8),
    error = Color(0xFFD32F2F),
    onError = Color.White
)

val ItkodersShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
private fun animateColorScheme(target: ColorScheme): ColorScheme {
    val animSpec = tween<Color>(durationMillis = 360)
    val primary by animateColorAsState(target.primary, animSpec, label = "primary")
    val background by animateColorAsState(target.background, animSpec, label = "background")
    val surface by animateColorAsState(target.surface, animSpec, label = "surface")
    val surfaceVariant by animateColorAsState(target.surfaceVariant, animSpec, label = "surfaceVariant")
    val onBackground by animateColorAsState(target.onBackground, animSpec, label = "onBackground")
    val onSurface by animateColorAsState(target.onSurface, animSpec, label = "onSurface")
    val onSurfaceVariant by animateColorAsState(target.onSurfaceVariant, animSpec, label = "onSurfaceVariant")
    return target.copy(
        primary = primary,
        background = background,
        surface = surface,
        surfaceVariant = surfaceVariant,
        onBackground = onBackground,
        onSurface = onSurface,
        onSurfaceVariant = onSurfaceVariant
    )
}

@Composable
fun ItkodersTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val rawScheme = if (darkTheme) DarkPremiumColorScheme else LightPremiumColorScheme
    val animatedScheme = animateColorScheme(rawScheme)

    val extended = if (darkTheme) {
        ItkodersExtendedColors(
            isDark = true,
            glassSurface = DeepNavyCard.copy(alpha = 0.85f),
            glassBorder = DeepNavyBorder.copy(alpha = 0.7f),
            cyanAccent = CyberCyan,
            verifiedGreen = EmeraldVerified,
            warningAmber = AmberHighlight,
            violetGlow = NeonViolet,
            heroGradientStart = Color(0xFF0A1638),
            heroGradientEnd = Color(0xFF1E1348)
        )
    } else {
        ItkodersExtendedColors(
            isDark = false,
            glassSurface = Color.White.copy(alpha = 0.92f),
            glassBorder = LightBorder,
            cyanAccent = Color(0xFF0097A7),
            verifiedGreen = Color(0xFF00A854),
            warningAmber = Color(0xFFE08B00),
            violetGlow = Color(0xFF6200EA),
            heroGradientStart = Color(0xFF1565FF),
            heroGradientEnd = Color(0xFF6200EA)
        )
    }

    CompositionLocalProvider(LocalExtendedColors provides extended) {
        MaterialTheme(
            colorScheme = animatedScheme,
            typography = ItkodersTypography,
            shapes = ItkodersShapes,
            content = content
        )
    }
}
