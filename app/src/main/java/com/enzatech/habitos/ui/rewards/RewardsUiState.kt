package com.enzatech.habitos.ui.rewards

import com.enzatech.habitos.domain.AchievementId
import com.enzatech.habitos.domain.XpCalculator

data class DayDot(
    val epochDay: Long,
    val letter: String,
    val isActive: Boolean,
    val isToday: Boolean,
)

data class AchievementItem(
    val id: AchievementId,
    val isUnlocked: Boolean,
)

data class RewardsUiState(
    val level: Int = 1,
    val totalXp: Int = 0,
    val xpInLevel: Int = 0,
    val xpPerLevel: Int = XpCalculator.XP_PER_LEVEL,
    val levelProgress: Float = 0f,
    val streak: Int = 0,
    val freezeTokens: Int = 0,
    val last7Days: List<DayDot> = emptyList(),
    val achievements: List<AchievementItem> = emptyList(),
)