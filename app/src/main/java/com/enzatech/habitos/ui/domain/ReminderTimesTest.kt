package com.enzatech.habitos.domain

import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.data.db.TaskStatus
import com.enzatech.habitos.data.prefs.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderTimesTest {
    private val zone = ZoneId.of("UTC")
    private val day = LocalDate.of(2026, 12, 20)
    private val settings = AppSettings(reminderLeadMin = 10)

    private fun millisAt(hour: Int, minute: Int): Long =
        ZonedDateTime.of(day, LocalTime.of(hour, minute), zone).toInstant().toEpochMilli()

    @Test
    fun normalCase_returnsAllFourReminders() {
        val task = TaskEntity(
            id = 1L,
            title = "Study",
            status = TaskStatus.PLANNED,
            scheduledEpochDay = day.toEpochDay(),
            startMinute = 10 * 60, // 10:00
            durationMin = 45,
            reminderEnabled = true,
        )
        val result = computeReminderTimes(task, settings, nowMillis = millisAt(9, 0), zoneId = zone)

        assertEquals(
            listOf(ReminderKind.LEAD, ReminderKind.START, ReminderKind.NUDGE, ReminderKind.WRAP_UP),
            result.map { it.kind },
        )
        assertEquals(millisAt(9, 50), result[0].triggerAtMillis)
        assertEquals(millisAt(10, 0), result[1].triggerAtMillis)
        assertEquals(millisAt(10, 10), result[2].triggerAtMillis)
        assertEquals(millisAt(10, 35), result[3].triggerAtMillis)
    }

    @Test
    fun noStartTime_returnsEmpty() {
        val task = TaskEntity(
            id = 2L,
            title = "Unscheduled",
            status = TaskStatus.PLANNED,
            scheduledEpochDay = day.toEpochDay(),
            startMinute = null,
            reminderEnabled = true,
        )
        val result = computeReminderTimes(task, settings, nowMillis = millisAt(8, 0), zoneId = zone)
        assertTrue(result.isEmpty())
    }

    @Test
    fun travelTime_shiftsLeadEarlier() {
        val task = TaskEntity(
            id = 3L,
            title = "Gym",
            status = TaskStatus.PLANNED,
            scheduledEpochDay = day.toEpochDay(),
            startMinute = 10 * 60,
            durationMin = 60,
            travelMin = 15,
            reminderEnabled = true,
        )
        val result = computeReminderTimes(task, settings, nowMillis = millisAt(9, 0), zoneId = zone)
        val lead = result.first { it.kind == ReminderKind.LEAD }
        assertEquals(millisAt(9, 35), lead.triggerAtMillis)
    }

    @Test
    fun pastTimes_areSkipped() {
        val task = TaskEntity(
            id = 4L,
            title = "Study",
            status = TaskStatus.PLANNED,
            scheduledEpochDay = day.toEpochDay(),
            startMinute = 10 * 60,
            durationMin = 45,
            reminderEnabled = true,
        )
        val result = computeReminderTimes(task, settings, nowMillis = millisAt(10, 5), zoneId = zone)

        assertEquals(listOf(ReminderKind.NUDGE, ReminderKind.WRAP_UP), result.map { it.kind })
    }
}