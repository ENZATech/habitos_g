package com.enzatech.habitos.ui.focus

import java.util.Locale

enum class FocusPhase {
    ACTIVE,
    FINISHED,
}

data class FocusUiState(
    val title: String = "",
    val plannedMin: Int = 25,
    val remainingMs: Long = 25 * 60_000L,
    val isPaused: Boolean = false,
    val isBreak: Boolean = false,
    val phase: FocusPhase = FocusPhase.ACTIVE,
    val showMakeItSmallerSheet: Boolean = false,
) {
    val progress: Float
        get() {
            val totalMs = (plannedMin.coerceAtLeast(1) * 60_000L).toFloat()
            return (remainingMs.toFloat() / totalMs).coerceIn(0f, 1f)
        }

    val formattedTime: String
        get() = formatMmSs(remainingMs)
}

fun formatMmSs(remainingMs: Long): String {
    val totalSeconds = ((remainingMs.coerceAtLeast(0L) + 999L) / 1_000L).toInt()
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
}