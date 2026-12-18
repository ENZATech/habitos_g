package com.enzatech.habitos.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Light palette (Part 6)
val LightBackground = Color(0xFFF6F4EF)
val LightSurface = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF232733)
val LightOnSurfaceVariant = Color(0xFF5E6472)
val LightPrimary = Color(0xFF4F5FC9)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightNowMarker = Color(0xFFE8694F)
val LightSuccess = Color(0xFF4FAE87)
val LightWarning = Color(0xFFE9A93B)
val LightOutline = Color(0xFFD9D5CA)
val LightTrack = Color(0xFFE6E2D8)

// Dark palette (Part 6)
val DarkBackground = Color(0xFF12151C)
val DarkSurface = Color(0xFF1B202B)
val DarkOnSurface = Color(0xFFECEEF4)
val DarkOnSurfaceVariant = Color(0xFFA3A9B8)
val DarkPrimary = Color(0xFF8E9BFF)
val DarkOnPrimary = Color(0xFF12151C)
val DarkNowMarker = Color(0xFFF08A73)
val DarkSuccess = Color(0xFF6BC7A1)
val DarkWarning = Color(0xFFF0BC62)
val DarkOutline = Color(0xFF2C3340)
val DarkTrack = Color(0xFF2C3340)

// Life-area tokens (Part 6)
@Immutable
data class AreaColorTokens(
    val accent: Color,
    val lightFill: Color,
    val lightText: Color,
)

object AreaPalette {
    val Study = AreaColorTokens(Color(0xFF7C9BE8), Color(0xFFDCE6FB), Color(0xFF1F3A7A))
    val Health = AreaColorTokens(Color(0xFF4FAE87), Color(0xFFDDF0E6), Color(0xFF1E5A3E))
    val Social = AreaColorTokens(Color(0xFFE58AA8), Color(0xFFFBE3EA), Color(0xFF7A2A45))
    val Rest = AreaColorTokens(Color(0xFF5DB5B0), Color(0xFFD8F0EE), Color(0xFF145A57))
    val Fun = AreaColorTokens(Color(0xFFE9A93B), Color(0xFFFCEBC8), Color(0xFF6B4A0F))
    val Chores = AreaColorTokens(Color(0xFF9A93D6), Color(0xFFE9E6F5), Color(0xFF3E3A6B))

    private val byHex: Map<String, AreaColorTokens> = mapOf(
        "#7C9BE8" to Study,
        "#4FAE87" to Health,
        "#E58AA8" to Social,
        "#5DB5B0" to Rest,
        "#E9A93B" to Fun,
        "#9A93D6" to Chores,
    )

    fun fromHex(hex: String): AreaColorTokens? = byHex[hex.uppercase()]
}

@Immutable
data class HabitOSColors(
    val nowMarker: Color,
    val success: Color,
    val warning: Color,
    val track: Color,
    val isDark: Boolean,
)

val LightHabitOSColors = HabitOSColors(
    nowMarker = LightNowMarker,
    success = LightSuccess,
    warning = LightWarning,
    track = LightTrack,
    isDark = false,
)

val DarkHabitOSColors = HabitOSColors(
    nowMarker = DarkNowMarker,
    success = DarkSuccess,
    warning = DarkWarning,
    track = DarkTrack,
    isDark = true,
)