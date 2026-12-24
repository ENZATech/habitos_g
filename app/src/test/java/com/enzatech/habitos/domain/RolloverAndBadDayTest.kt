package com.enzatech.habitos.domain

import com.enzatech.habitos.data.db.TaskEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class RolloverAndBadDayTest {

    @Test
    fun applyRollover_movesToTodayClearsStartTimeAndIncrementsCount() {
        val original = TaskEntity(
            id = 1,
            title = "Read 10 pages",
            scheduledEpochDay = 100L,
            startMinute = 540,
            isBig3 = true,
            rolledOverCount = 2,
        )

        val rolled = RecoveryRules.applyRollover(original, todayEpochDay = 101L)

        assertEquals(101L, rolled.scheduledEpochDay)
        assertNull(rolled.startMinute)
        assertFalse(rolled.isBig3)
        assertEquals(3, rolled.rolledOverCount)
        assertTrue(RecoveryRules.isKeepsMoving(rolled.rolledOverCount))
    }

    @Test
    fun selectBadDayTasks_keepsBigThreeAndMovesRest() {
        val tasks = listOf(
            TaskEntity(id = 1, title = "A", startMinute = 480, isBig3 = false),
            TaskEntity(id = 2, title = "B", startMinute = 540, isBig3 = true),
            TaskEntity(id = 3, title = "C", startMinute = 600, isBig3 = true),
            TaskEntity(id = 4, title = "D", startMinute = 660, isBig3 = false),
        )

        val plan = RecoveryRules.selectBadDayTasks(tasks)

        assertEquals(setOf(2L, 3L), plan.keepIds)
        assertEquals(setOf(1L, 4L), plan.moveToTomorrowIds)
    }

    @Test
    fun selectBadDayTasks_withoutBigThree_keepsFirstThreeByTime() {
        val tasks = listOf(
            TaskEntity(id = 1, title = "Unscheduled", startMinute = null),
            TaskEntity(id = 2, title = "11:00", startMinute = 660),
            TaskEntity(id = 3, title = "09:00", startMinute = 540),
            TaskEntity(id = 4, title = "10:00", startMinute = 600),
        )

        val plan = RecoveryRules.selectBadDayTasks(tasks)

        assertEquals(setOf(3L, 4L, 2L), plan.keepIds)
        assertEquals(setOf(1L), plan.moveToTomorrowIds)
    }

    @Test
    fun selectBadDayTasks_threeOrFewer_keepsAll() {
        val tasks = listOf(
            TaskEntity(id = 1, title = "A"),
            TaskEntity(id = 2, title = "B"),
        )

        val plan = RecoveryRules.selectBadDayTasks(tasks)

        assertEquals(setOf(1L, 2L), plan.keepIds)
        assertTrue(plan.moveToTomorrowIds.isEmpty())
    }

    @Test
    fun nextSunday18DelayMillis_sundayBefore18_targetsSameDay() {
        val zone = ZoneId.of("UTC")
        // 2026-12-20 is a Sunday
        val now = ZonedDateTime.of(2026, 12, 20, 16, 0, 0, 0, zone)

        val delay = RecoveryRules.nextSunday18DelayMillis(now)

        assertEquals(2L * 60L * 60L * 1000L, delay)
    }

    @Test
    fun nextSunday18DelayMillis_sundayAfter18_targetsNextWeek() {
        val zone = ZoneId.of("UTC")
        val now = ZonedDateTime.of(2026, 12, 20, 19, 0, 0, 0, zone)

        val delay = RecoveryRules.nextSunday18DelayMillis(now)

        val expectedMillis = ((7L * 24L) - 1L) * 60L * 60L * 1000L
        assertEquals(expectedMillis, delay)
    }
}