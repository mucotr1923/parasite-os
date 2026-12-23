package io.github.mucotr1923.parasiteos.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val ParasiteBlack = Color(0xFF0A0A0B)
val ParasiteSurface = Color(0xFF141415)
val ParasiteSurfaceVariant = Color(0xFF1E1E20)
val ParasiteBone = Color(0xFFF3EFE8)
val ParasiteGold = Color(0xFFDFC18B)
val ParasiteMuted = Color(0xFFB8B2A6)
val ParasiteOutline = Color(0xFF3A352C)
val ParasiteError = Color(0xFFE08A7B)

private val ParasiteDarkScheme = darkColorScheme(
    primary = ParasiteGold,
    onPrimary = ParasiteBlack,
    secondary = ParasiteGold,
    onSecondary = ParasiteBlack,
    background = ParasiteBlack,
    onBackground = ParasiteBone,
    surface = ParasiteSurface,
    onSurface = ParasiteBone,
    surfaceVariant = ParasiteSurfaceVariant,
    onSurfaceVariant = ParasiteMuted,
    outline = ParasiteOutline,
    error = ParasiteError,
    onError = ParasiteBlack
)

private val ParasiteTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 38.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 27.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 21.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp
    )
)

@Composable
fun ParasiteTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ParasiteDarkScheme,
        typography = ParasiteTypography,
        content = content
    )
}
