package com.apexride.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = ApexCyanAccent,
    onPrimary = ApexDarkBackground,
    primaryContainer = ApexSurfaceRaised,
    onPrimaryContainer = ApexCyanAccent,
    secondary = ApexBlueAccent,
    onSecondary = ApexDarkBackground,
    background = ApexDarkBackground,
    onBackground = ApexTextPrimary,
    surface = ApexSurfacePrimary,
    onSurface = ApexTextPrimary,
    surfaceVariant = ApexSurfaceRaised,
    onSurfaceVariant = ApexTextSecondary,
    outline = ApexBorder,
    error = ApexRedError,
    onError = ApexTextPrimary
)

@Composable
fun ApexRideTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}
