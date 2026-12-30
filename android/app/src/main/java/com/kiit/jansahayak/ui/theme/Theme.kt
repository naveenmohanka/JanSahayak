package com.kiit.jansahayak.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CivicColors = lightColorScheme(
    primary = CivicGreen, onPrimary = Color.White,
    primaryContainer = CivicMint, onPrimaryContainer = CivicDeep,
    secondary = CivicMuted, onSecondary = Color.White,
    secondaryContainer = CivicMint, onSecondaryContainer = CivicDeep,
    tertiary = Color(0xFF825900), tertiaryContainer = CivicGold,
    background = CivicPaper, onBackground = CivicInk,
    surface = Color.White, onSurface = CivicInk,
    surfaceVariant = CivicMint, onSurfaceVariant = CivicMuted,
    outline = CivicMuted, outlineVariant = CivicLine
)

// Existing screens use light-only colors; keep contrast consistent until a full dark theme is provided.
@Composable
fun JanSahayakTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = CivicColors, typography = Typography, content = content)
}
