package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val GeometricDarkColorScheme = darkColorScheme(
    primary = MetroCobalt,
    onPrimary = Color.White,
    primaryContainer = MetroNavy,
    onPrimaryContainer = Color.White,
    secondary = MetroEmerald,
    onSecondary = Color.White,
    tertiary = MetroAmber,
    onTertiary = Color.White,
    background = GeometricBg,
    surface = GeometricSurface,
    surfaceVariant = GeometricCard,
    onBackground = MetroTextLight,
    onSurface = MetroTextLight,
    onSurfaceVariant = MetroTextMutedLight,
    outline = GeometricBorder,
    outlineVariant = GeometricBorderLight,
    error = MetroCrimson,
    onError = Color.White
)

private val GeometricLightColorScheme = lightColorScheme(
    primary = MetroCobalt,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = MetroNavy,
    secondary = MetroEmerald,
    onSecondary = Color.White,
    tertiary = MetroAmber,
    onTertiary = Color.White,
    background = MetroLightBg,
    surface = MetroLightSurface,
    surfaceVariant = MetroLightCard,
    onBackground = MetroTextDark,
    onSurface = MetroTextDark,
    onSurfaceVariant = MetroTextMutedDark,
    outline = MetroLightBorder,
    error = MetroCrimson,
    onError = Color.White
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Default to sleek Geometric Balance Obsidian Dark UI
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) GeometricDarkColorScheme else GeometricLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

