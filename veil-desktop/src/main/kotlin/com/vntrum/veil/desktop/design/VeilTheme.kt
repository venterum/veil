package com.vntrum.veil.desktop.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Sampled from docs/mockups; do not use raw colors elsewhere. */
object VeilColors {
    val Window = Color(0xFF230606)
    val Surface = Color(0xFF3A0F13)
    val SurfaceHigh = Color(0xFF4C1319)
    val SurfaceActive = Color(0xFF5E1B22)
    val Primary = Color(0xFFFF9575)
    val OnPrimary = Color(0xFF230606)
    val Secondary = Color(0xFFE6A8FF)
    val OnSecondary = Color(0xFF2A0A33)
    val Text = Color(0xFFFFE1DA)
    val TextMuted = Color(0xFFA9807C)
    val Error = Color(0xFF8B1A1A)
    val OnError = Color(0xFFFFB4AB)
    val Success = Color(0xFF27B872)
    val Outline = Color(0xFF6B2A31)
}

private val VeilScheme = darkColorScheme(
    primary = VeilColors.Primary,
    onPrimary = VeilColors.OnPrimary,
    secondary = VeilColors.Secondary,
    onSecondary = VeilColors.OnSecondary,
    background = VeilColors.Window,
    onBackground = VeilColors.Text,
    surface = VeilColors.Surface,
    onSurface = VeilColors.Text,
    surfaceVariant = VeilColors.SurfaceHigh,
    onSurfaceVariant = VeilColors.TextMuted,
    error = VeilColors.Error,
    onError = VeilColors.OnError,
    outline = VeilColors.Outline,
)

private val VeilTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
)

object VeilSpacing {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

object VeilRadius {
    val item = 16.dp
    val card = 24.dp
    val panel = 28.dp
    val bar = 32.dp
    val pill = 100.dp
}

@Composable
fun VeilTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VeilScheme,
        typography = VeilTypography,
        content = content,
    )
}
