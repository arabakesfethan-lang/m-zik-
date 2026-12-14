package com.nova.music.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object NovaColors {
    val Bg = Color(0xFF08090D)
    val Bg2 = Color(0xFF111522)
    val Card = Color(0xFF171C2B)
    val Accent = Color(0xFFA78BFA)
    val Accent2 = Color(0xFF818CF8)
    val TextSec = Color(0xFFA1A1AA)
}

private val NovaScheme = darkColorScheme(
    primary = NovaColors.Accent,
    onPrimary = NovaColors.Bg,
    primaryContainer = Color(0xFF2A2347),
    onPrimaryContainer = Color.White,
    secondary = NovaColors.Accent2,
    onSecondary = NovaColors.Bg,
    secondaryContainer = Color(0xFF232A4D),
    onSecondaryContainer = Color.White,
    background = NovaColors.Bg,
    onBackground = Color.White,
    surface = NovaColors.Bg2,
    onSurface = Color.White,
    surfaceVariant = NovaColors.Card,
    onSurfaceVariant = NovaColors.TextSec,
    surfaceContainerLowest = NovaColors.Bg,
    surfaceContainerLow = NovaColors.Bg2,
    surfaceContainer = NovaColors.Bg2,
    surfaceContainerHigh = NovaColors.Card,
    surfaceContainerHighest = Color(0xFF212840),
    outline = Color(0xFF3A4057),
    outlineVariant = Color(0xFF262C40),
    error = Color(0xFFFF6B7A)
)

private val NovaTypography = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp)
)

private val NovaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun NovaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = NovaScheme, typography = NovaTypography, shapes = NovaShapes, content = content)
}
