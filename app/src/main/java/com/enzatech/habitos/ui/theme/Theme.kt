package com.enzatech.habitos.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightTrack,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutline,
    // Never use red anywhere — map error to soft warning amber
    error = LightWarning,
    onError = LightOnSurface,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkTrack,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    error = DarkWarning,
    onError = DarkOnPrimary,
)

val LocalHabitOSColors = staticCompositionLocalOf { LightHabitOSColors }

object HabitOSTheme {
    val colors: HabitOSColors
        @Composable
        @ReadOnlyComposable
        get() = LocalHabitOSColors.current
}

@Composable
fun HabitOSTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extraColors = if (darkTheme) DarkHabitOSColors else LightHabitOSColors

    CompositionLocalProvider(LocalHabitOSColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = HabitOSTypography,
            shapes = HabitOSShapes,
            content = content,
        )
    }
}