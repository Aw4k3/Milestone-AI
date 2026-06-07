package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

// Light Cyber-Neon Theme Accents
val CyberCyan = Color(0xFF00E5FF)
val CyberIndigo = Color(0xFF7C4DFF)

// Static raw constants
val StaticMidnightDark = Color(0xFF050505)
val StaticSurfaceDark = Color(0xFF0B0A14)
val StaticCardDark = Color(0x1BFFFFFF)
val StaticTextPrimary = Color(0xFFF1EEFF)
val StaticTextSecondary = Color(0xFFB1ACCD)

data class CustomColors(
    val textPrimary: Color,
    val textSecondary: Color,
    val background: Color,
    val surface: Color,
    val cardBackground: Color,
    val border: Color,
    val isDark: Boolean
)

val LocalCustomColors = staticCompositionLocalOf {
    CustomColors(
        textPrimary = StaticTextPrimary,
        textSecondary = StaticTextSecondary,
        background = StaticMidnightDark,
        surface = StaticSurfaceDark,
        cardBackground = StaticCardDark,
        border = Color(0x14FFFFFF),
        isDark = true
    )
}

// Adaptive properties using @Composable getters
val TextPrimary: Color
    @Composable
    get() = LocalCustomColors.current.textPrimary

val TextSecondary: Color
    @Composable
    get() = LocalCustomColors.current.textSecondary

val MidnightDark: Color
    @Composable
    get() = LocalCustomColors.current.background

val SurfaceDark: Color
    @Composable
    get() = LocalCustomColors.current.surface

val CardDark: Color
    @Composable
    get() = LocalCustomColors.current.cardBackground

val SuccessGreen = Color(0xFF00E676)
val PendingOrange = Color(0xFFFF9100)

val CyanGlass = Color(0x3300E5FF)
val PurpleGlass = Color(0x337C4DFF)
val DarkGlass = Color(0x99130F26)
