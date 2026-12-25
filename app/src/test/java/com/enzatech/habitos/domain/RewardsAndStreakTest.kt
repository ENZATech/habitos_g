package com.enzatech.habitos.domain

import com.enzatech.habitos.data.prefs.AppStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RewardsAndStreakTest {

    @Test
    fun xpCalculator_taskAndBig3AndLevel() {
        assertEquals(10, XpCalculator.xpForTask(isBig3 = false))
        assertEquals(20, XpCalculator.xpForTask(isBig3 = true))
        assertEquals(1, XpCalculator.levelForXp(0))
        assertEquals(1, XpCalculator.levelForXp(199))
        assertEquals(2, XpCalculator.levelForXp(200))
        assertEquals(3, XpCalculator.levelForXp(450))
        assertEquals(50, XpCalculator.xpIntoCurrentLevel(450))
    }

    @Test
    fun streak_firstDayAndSameDayAreIdempotent() {
        val first = StreakCalculator.recordSuccessDay(
            currentStreak = 0,
            currentFreezeTokens = 0,
            lastSuccessEpochDay = -1L,
            todayEpochDay = 20_000L,
        )
        assertEquals(1, first.streak)
        assertFalse(first.wasFreshStart)

        val sameDay = StreakCalculator.recordSuccessDay(
            currentStreak = first.streak,
            currentFreezeTokens = first.freezeTokens,
            lastSuccessEpochDay = first.lastSuccessEpochDay,
            todayEpochDay = 20_000L,
        )
        assertEquals(1, sameDay.streak)
        assertFalse(sameDay.wasFreshStart)
    }

    @Test
    fun streak_earnsFreezeTokenEvery7DaysCappedAt3() {
        val day7 = StreakCalculator.recordSuccessDay(
            currentStreak = 6,
            currentFreezeTokens = 0,
            lastSuccessEpochDay = 20_006L,
            todayEpochDay = 20_007L,
        )
        assertEquals(7, day7.streak)
        assertEquals(1, day7.freezeTokens)

        val capped = StreakCalculator.recordSuccessDay(
            currentStreak = 27,
            currentFreezeTokens = 3,
            lastSuccessEpochDay = 20_027L,
            todayEpochDay = 20_028L,
        )
        assertEquals(28, capped.streak)
        assertEquals(3, capped.freezeTokens)
    }

    @Test
    fun streak_missedOneDayWithFreezeToken_silentlyProtectsStreak() {
        val protected = StreakCalculator.recordSuccessDay(
            currentStreak = 8,
            currentFreezeTokens = 2,
            lastSuccessEpochDay = 20_010L,
            todayEpochDay = 20_012L,
        )
        assertEquals(9, protected.streak)
        assertEquals(1, protected.freezeTokens)
        assertTrue(protected.usedFreezeToken)
        assertFalse(protected.wasFreshStart)
    }

    @Test
    fun streak_missedDayWithoutFreezeToken_resetsWithKindFreshStart() {
        val reset = StreakCalculator.recordSuccessDay(
            currentStreak = 5,
            currentFreezeTokens = 0,
            lastSuccessEpochDay = 20_010L,
            todayEpochDay = 20_012L,
        )
        assertEquals(1, reset.streak)
        assertEquals(0, reset.freezeTokens)
        assertTrue(reset.wasFreshStart)
    }

    @Test
    fun achievements_unlockAtThresholds() {
        val stats = AppStats(
            tasksCompleted = 20,
            focusCompleted = 3,
            routinesCompleted = 1,
            streak = 7,
        )
        val unlocked = RewardsUseCase.evaluateAchievements(stats)
        assertEquals(AchievementId.entries.map { it.key }.toSet(), unlocked)
    }
}