package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.model.ThemeMode

private val LightColors = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    primaryContainer = BrandBlueSoft,
    onPrimaryContainer = BrandBlue,
    secondary = MicroGCyan,
    onSecondary = Color.White,
    secondaryContainer = EmeraldBadgeBgLight,
    onSecondaryContainer = EmeraldAccent,
    tertiary = RoseAccent,
    onTertiary = Color.White,
    tertiaryContainer = RoseBadgeBgLight,
    onTertiaryContainer = RoseAccent,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    error = DangerRed,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = BrandBlueDark,
    onPrimary = Color(0xFF062049),
    primaryContainer = BrandBlueDarkContainer,
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = MicroGCyan,
    onSecondary = Color(0xFF003824),
    secondaryContainer = EmeraldBadgeBgDark,
    onSecondaryContainer = Color(0xFF6EE7B7),
    tertiary = Color(0xFFFB7185),
    onTertiary = Color(0xFF4C0519),
    tertiaryContainer = RoseBadgeBgDark,
    onTertiaryContainer = Color(0xFFFDA4AF),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

@Composable
fun MasGuideTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (isDark) DarkColors else LightColors,
        typography = MasGuideTypography,
        content = content
    )
}
