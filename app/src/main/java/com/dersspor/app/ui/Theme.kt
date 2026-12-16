package com.dersspor.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AppColors = lightColorScheme(
    primary = Color(0xFF3B5BA9),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE4F7),
    onPrimaryContainer = Color(0xFF0F2350),
    secondary = Color(0xFF4E8A6B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD7EEDF),
    onSecondaryContainer = Color(0xFF0F3121),
    error = Color(0xFFC0392B),
    background = Color(0xFFF7F8FA),
    onBackground = Color(0xFF1B1D22),
    surface = Color(0xFFF7F8FA),
    onSurface = Color(0xFF1B1D22),
    surfaceVariant = Color(0xFFE8EBF0),
    onSurfaceVariant = Color(0xFF5A6070),
    outline = Color(0xFFC4C9D2),
    outlineVariant = Color(0xFFE1E4EA),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFBFBFC),
    surfaceContainer = Color(0xFFF1F3F6),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFE8EBF0),
)

/** Sade, açık renkli tema. Telefon koyu moddayken de açık kalır. */
@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = AppColors, content = content)
}
