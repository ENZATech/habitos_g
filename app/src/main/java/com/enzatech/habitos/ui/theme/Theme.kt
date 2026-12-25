package com.enzatech.habitos.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class AccentPreset(
    val key: String,
    val lightPrimary: Color,
    val darkPrimary: Color,
) {
    INDIGO("INDIGO", Color(0xFF4F5FC9), Color(0xFF8E9BFF)),
    TEAL("TEAL", Color(0xFF2A8C86), Color(0xFF64CBC4)),
    ROSE("ROSE", Color(0xFFB85A7A), Color(0xFFE892AE)),
    AMBER("AMBER", Color(0xFFB87A1E), Color(0xFFF0BC62)),
    SAGE("SAGE", Color(0xFF428B6B), Color(0xFF6BC7A1)),
    SLATE("SLATE", Color(0xFF4E6075), Color(0xFF99B0C8));

    companion object {
        fun fromKey(key: String): AccentPreset =
            entries.firstOrNull { it.key == key } ?: INDIGO
    }
}

fun resolveDarkTheme(themeMode: String, systemDark: Boolean): Boolean =
    when (themeMode) {
        "LIGHT" -> false
        "DARK" -> true
        else -> systemDark
    }

private fun buildLightColorScheme(accent: AccentPreset) = lightColorScheme(
    primary = accent.lightPrimary,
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

private fun buildDarkColorScheme(accent: AccentPreset) = darkColorScheme(
    primary = accent.darkPrimary,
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
    accentKey: String = "INDIGO",
    content: @Composable () -> Unit,
) {
    val accent = AccentPreset.fromKey(accentKey)
    val colorScheme = if (darkTheme) buildDarkColorScheme(accent) else buildLightColorScheme(accent)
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