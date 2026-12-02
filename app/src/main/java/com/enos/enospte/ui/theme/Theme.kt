package com.enos.enospte.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val EnosColors = lightColorScheme(
    primary = EnosGreen,
    onPrimary = Color.White,
    primaryContainer = EnosLightGreen,
    onPrimaryContainer = EnosInk,
    secondary = EnosGreen,
    secondaryContainer = EnosCard,
    background = EnosBackground,
    onBackground = EnosInk,
    surface = EnosBackground,
    onSurface = EnosInk,
    surfaceVariant = EnosLightGreen,
    surfaceDim = Color(0xFFE4EEE8),
    surfaceBright = EnosBackground,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = EnosLightGreen,
    surfaceContainer = EnosLightGreen,
    surfaceContainerHigh = EnosLightGreen,
    surfaceContainerHighest = EnosLightGreen,
    onSurfaceVariant = Color(0xFF5B6661),
    outline = Color(0xFF84948C),
    error = EnosRed
)

@Composable
fun EnosPTETheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(colorScheme = EnosColors, typography = Typography, content = content)
}
