package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

// Static-based Color Schemes (since colorScheme values can't use Composable getters directly)
private val DarkColorScheme = darkColorScheme(
    primary = CyberCyan,
    onPrimary = StaticMidnightDark,
    secondary = CyberIndigo,
    onSecondary = Color.White,
    background = StaticMidnightDark,
    onBackground = StaticTextPrimary,
    surface = StaticSurfaceDark,
    onSurface = StaticTextPrimary,
    surfaceVariant = StaticCardDark,
    onSurfaceVariant = StaticTextSecondary,
    tertiary = SuccessGreen,
    onTertiary = StaticMidnightDark,
    error = Color(0xFFFF5252)
)

private val SolarColorScheme = lightColorScheme(
    primary = Color(0xFFF57C00), // Radiant Solar Amber Orange
    onPrimary = Color.White,
    secondary = Color(0xFF6200EA), // Radiant Cyber Deep Purple
    onSecondary = Color.White,
    background = Color(0xFFFFF9F5), // Glowing Amber light bg
    onBackground = Color(0xFF2D1E18),
    surface = Color(0xFFFFECE0), // Sunrise warm surface
    onSurface = Color(0xFF2D1E18),
    surfaceVariant = Color(0xFFF3D4C2),
    onSurfaceVariant = Color(0xFF6C574F),
    tertiary = SuccessGreen,
    onTertiary = Color.White,
    error = Color(0xFFD32F2F)
)

@Composable
fun MyApplicationTheme(
    themeMode: String = "Midnight Cyber",
    content: @Composable () -> Unit
) {
    val isDark = themeMode != "Solar Radiant" // default or Midnight Cyber
    val colorScheme = if (isDark) DarkColorScheme else SolarColorScheme
    val customColors = if (isDark) {
        CustomColors(
            textPrimary = StaticTextPrimary,
            textSecondary = StaticTextSecondary,
            background = StaticMidnightDark,
            surface = StaticSurfaceDark,
            cardBackground = StaticCardDark,
            border = Color(0x14FFFFFF),
            isDark = true
        )
    } else {
        CustomColors(
            textPrimary = Color(0xFF2D1E18),
            textSecondary = Color(0xFF6C574F),
            background = Color(0xFFFFF9F5),
            surface = Color(0xFFFFECE0),
            cardBackground = Color(0x12000000), // light-themed translucent card
            border = Color(0x12000000),
            isDark = false
        )
    }

    CompositionLocalProvider(LocalCustomColors provides customColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
