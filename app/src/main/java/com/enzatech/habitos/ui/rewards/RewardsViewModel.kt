package com.enzatech.habitos.ui.rewards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.enzatech.habitos.data.prefs.StatsStore
import com.enzatech.habitos.domain.AchievementId
import com.enzatech.habitos.domain.XpCalculator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

class RewardsViewModel(
    statsStore: StatsStore,
) : ViewModel() {

    val uiState: StateFlow<RewardsUiState> = statsStore.statsFlow.map { stats ->
        val today = LocalDate.now()
        val dots = (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val epochDay = date.toEpochDay()
            DayDot(
                epochDay = epochDay,
                letter = date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                isActive = epochDay in stats.successEpochDays,
                isToday = offset == 0,
            )
        }
        val achievements = AchievementId.entries.map { id ->
            AchievementItem(
                id = id,
                isUnlocked = id.key in stats.achievements,
            )
        }
        RewardsUiState(
            level = XpCalculator.levelForXp(stats.xp),
            totalXp = stats.xp,
            xpInLevel = XpCalculator.xpIntoCurrentLevel(stats.xp),
            xpPerLevel = XpCalculator.XP_PER_LEVEL,
            levelProgress = XpCalculator.levelProgress(stats.xp),
            streak = stats.streak,
            freezeTokens = stats.freezeTokens,
            last7Days = dots,
            achievements = achievements,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = RewardsUiState(),
    )

    companion object {
        fun factory(statsStore: StatsStore): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return RewardsViewModel(statsStore) as T
                }
            }
    }
}