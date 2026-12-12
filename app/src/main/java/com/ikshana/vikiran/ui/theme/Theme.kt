package com.ikshana.vikiran.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Teal = Color(0xFF0F6E6B)
val TealDark = Color(0xFF7DCEC8)
val Ink = Color(0xFF14221F)
val Paper = Color(0xFFF3F6F5)
val NormalColor = Color(0xFF15803D)
val ModerateColor = Color(0xFFB45309)
val HighColor = Color(0xFFBE123C)

private val LightColors = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5F3EF),
    onPrimaryContainer = Color(0xFF062E2C),
    secondary = Color(0xFF3F5C58),
    background = Paper,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE4EEEC),
    onSurfaceVariant = Color(0xFF3C4A47),
    outline = Color(0xFFD3DEDB),
)

private val DarkColors = darkColorScheme(
    primary = TealDark,
    onPrimary = Color(0xFF06312F),
    primaryContainer = Color(0xFF134E4A),
    onPrimaryContainer = Color(0xFFD5F3EF),
    secondary = Color(0xFFB7CCC7),
    background = Color(0xFF0E1514),
    onBackground = Color(0xFFE6F1EE),
    surface = Color(0xFF172221),
    onSurface = Color(0xFFE6F1EE),
    surfaceVariant = Color(0xFF24312F),
    onSurfaceVariant = Color(0xFFC5D5D1),
    outline = Color(0xFF3A4A47),
)

private val AppTypography = Typography(
    displayLarge = TextStyle(
        fontSize = 64.sp,
        lineHeight = 68.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-1.5).sp,
    ),
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
    ),
)

@Composable
fun VikiranTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = AppTypography,
        content = content,
    )
}
