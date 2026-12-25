package com.enzatech.habitos.domain

import com.enzatech.habitos.data.prefs.AppStats
import com.enzatech.habitos.data.prefs.StatsStore
import java.time.LocalDate

enum class AchievementId(val key: String) {
    FIRST_TASK("first_task"),
    THREE_FOCUS("three_focus"),
    SEVEN_DAY_STREAK("seven_day_streak"),
    FIRST_ROUTINE("first_routine"),
    TWENTY_TASKS("twenty_tasks"),
}

data class RewardOutcome(
    val xpAwarded: Int,
    val wasFreshStart: Boolean,
)

class RewardsUseCase(
    private val statsStore: StatsStore,
) {
    suspend fun recordTaskCompleted(
        isBig3: Boolean,
        todayEpochDay: Long = LocalDate.now().toEpochDay(),
    ): RewardOutcome {
        val xpDelta = XpCalculator.xpForTask(isBig3)
        var freshStart = false
        statsStore.updateStats { current ->
            val streakUpdate = StreakCalculator.recordSuccessDay(
                currentStreak = current.streak,
                currentFreezeTokens = current.freezeTokens,
                lastSuccessEpochDay = current.lastSuccessEpochDay,
                todayEpochDay = todayEpochDay,
            )
            freshStart = streakUpdate.wasFreshStart
            val nextTasks = current.tasksCompleted + 1
            val updated = current.copy(
                xp = current.xp + xpDelta,
                streak = streakUpdate.streak,
                freezeTokens = streakUpdate.freezeTokens,
                lastSuccessEpochDay = streakUpdate.lastSuccessEpochDay,
                tasksCompleted = nextTasks,
                successEpochDays = current.successEpochDays + todayEpochDay,
            )
            updated.copy(achievements = evaluateAchievements(updated))
        }
        return RewardOutcome(xpAwarded = xpDelta, wasFreshStart = freshStart)
    }

    suspend fun recordFocusCompleted(
        todayEpochDay: Long = LocalDate.now().toEpochDay(),
    ): RewardOutcome {
        val xpDelta = XpCalculator.XP_FOCUS
        statsStore.updateStats { current ->
            val updated = current.copy(
                xp = current.xp + xpDelta,
                focusCompleted = current.focusCompleted + 1,
                successEpochDays = current.successEpochDays + todayEpochDay,
            )
            updated.copy(achievements = evaluateAchievements(updated))
        }
        return RewardOutcome(xpAwarded = xpDelta, wasFreshStart = false)
    }

    suspend fun recordRoutineCompleted(
        todayEpochDay: Long = LocalDate.now().toEpochDay(),
    ): RewardOutcome {
        val xpDelta = XpCalculator.XP_ROUTINE
        var freshStart = false
        statsStore.updateStats { current ->
            val streakUpdate = StreakCalculator.recordSuccessDay(
                currentStreak = current.streak,
                currentFreezeTokens = current.freezeTokens,
                lastSuccessEpochDay = current.lastSuccessEpochDay,
                todayEpochDay = todayEpochDay,
            )
            freshStart = streakUpdate.wasFreshStart
            val updated = current.copy(
                xp = current.xp + xpDelta,
                streak = streakUpdate.streak,
                freezeTokens = streakUpdate.freezeTokens,
                lastSuccessEpochDay = streakUpdate.lastSuccessEpochDay,
                routinesCompleted = current.routinesCompleted + 1,
                successEpochDays = current.successEpochDays + todayEpochDay,
            )
            updated.copy(achievements = evaluateAchievements(updated))
        }
        return RewardOutcome(xpAwarded = xpDelta, wasFreshStart = freshStart)
    }

    companion object {
        fun evaluateAchievements(stats: AppStats): Set<String> {
            val unlocked = stats.achievements.toMutableSet()
            if (stats.tasksCompleted >= 1) unlocked.add(AchievementId.FIRST_TASK.key)
            if (stats.focusCompleted >= 3) unlocked.add(AchievementId.THREE_FOCUS.key)
            if (stats.streak >= 7) unlocked.add(AchievementId.SEVEN_DAY_STREAK.key)
            if (stats.routinesCompleted >= 1) unlocked.add(AchievementId.FIRST_ROUTINE.key)
            if (stats.tasksCompleted >= 20) unlocked.add(AchievementId.TWENTY_TASKS.key)
            return unlocked
        }
    }
}