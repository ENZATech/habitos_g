package com.enzatech.habitos.domain

data class StreakUpdate(
    val streak: Int,
    val freezeTokens: Int,
    val lastSuccessEpochDay: Long,
    val usedFreezeToken: Boolean = false,
    val wasFreshStart: Boolean = false,
)

object StreakCalculator {
    const val MAX_FREEZE_TOKENS = 3
    const val FREEZE_TOKEN_INTERVAL = 7

    fun recordSuccessDay(
        currentStreak: Int,
        currentFreezeTokens: Int,
        lastSuccessEpochDay: Long,
        todayEpochDay: Long,
    ): StreakUpdate {
        // Already counted today (or clock moved backwards)
        if (lastSuccessEpochDay >= todayEpochDay) {
            return StreakUpdate(
                streak = currentStreak.coerceAtLeast(1),
                freezeTokens = currentFreezeTokens.coerceIn(0, MAX_FREEZE_TOKENS),
                lastSuccessEpochDay = lastSuccessEpochDay,
            )
        }

        // First-ever recorded day
        if (lastSuccessEpochDay < 0L) {
            return StreakUpdate(
                streak = 1,
                freezeTokens = currentFreezeTokens.coerceIn(0, MAX_FREEZE_TOKENS),
                lastSuccessEpochDay = todayEpochDay,
            )
        }

        val gapDays = todayEpochDay - lastSuccessEpochDay

        return when {
            gapDays == 1L -> {
                val nextStreak = currentStreak + 1
                val earnedToken = if (nextStreak % FREEZE_TOKEN_INTERVAL == 0) 1 else 0
                StreakUpdate(
                    streak = nextStreak,
                    freezeTokens = (currentFreezeTokens + earnedToken).coerceAtMost(MAX_FREEZE_TOKENS),
                    lastSuccessEpochDay = todayEpochDay,
                )
            }
            gapDays == 2L && currentFreezeTokens > 0 -> {
                val nextStreak = currentStreak + 1
                val afterSpend = currentFreezeTokens - 1
                val earnedToken = if (nextStreak % FREEZE_TOKEN_INTERVAL == 0) 1 else 0
                StreakUpdate(
                    streak = nextStreak,
                    freezeTokens = (afterSpend + earnedToken).coerceAtMost(MAX_FREEZE_TOKENS),
                    lastSuccessEpochDay = todayEpochDay,
                    usedFreezeToken = true,
                )
            }
            else -> {
                StreakUpdate(
                    streak = 1,
                    freezeTokens = currentFreezeTokens.coerceIn(0, MAX_FREEZE_TOKENS),
                    lastSuccessEpochDay = todayEpochDay,
                    wasFreshStart = true,
                )
            }
        }
    }
}
