package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SfsLightColorScheme = lightColorScheme(
    primary = SfsNavy,
    onPrimary = Color.White,
    primaryContainer = SfsRoyalBlueLight,
    onPrimaryContainer = SfsNavy,
    secondary = SfsRoyalBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = SfsNavy,
    tertiary = SfsEmerald,
    onTertiary = Color.White,
    background = SfsSlate100,
    onBackground = SfsSlate900,
    surface = Color.White,
    onSurface = SfsSlate900,
    surfaceVariant = SfsSlate50,
    onSurfaceVariant = SfsSlate700,
    outline = SfsSlate300,
    outlineVariant = SfsSlate200,
    error = SfsRed,
    onError = Color.White,
    errorContainer = SfsRedBg,
    onErrorContainer = SfsRed
)

private val SfsDarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = SfsNavyDark,
    primaryContainer = SfsNavyMid,
    onPrimaryContainer = Color.White,
    secondary = SfsRoyalBlue,
    onSecondary = Color.White,
    background = Color(0xFF071321),
    onBackground = SfsSlate100,
    surface = Color(0xFF0D1D31),
    onSurface = SfsSlate100,
    surfaceVariant = Color(0xFF152942),
    onSurfaceVariant = SfsSlate300,
    outline = Color(0xFF2A425E),
    error = Color(0xFFF87171),
    onError = SfsNavyDark
)

val SfsShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun SfsBookkeepersTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val scheme = if (darkTheme) SfsDarkColorScheme else SfsLightColorScheme
    MaterialTheme(
        colorScheme = scheme,
        typography = SfsTypography,
        shapes = SfsShapes,
        content = content
    )
}
