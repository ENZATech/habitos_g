package com.enzatech.habitos.domain

import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.data.db.TaskStatus
import com.enzatech.habitos.data.prefs.AppSettings
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

enum class ReminderKind {
    LEAD,
    START,
    NUDGE,
    WRAP_UP,
}

data class ScheduledReminder(
    val taskId: Long,
    val kind: ReminderKind,
    val triggerAtMillis: Long,
)

fun computeReminderTimes(
    task: TaskEntity,
    settings: AppSettings,
    nowMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
): List<ScheduledReminder> {
    if (!task.reminderEnabled) return emptyList()
    if (task.status != TaskStatus.PLANNED) return emptyList()
    val epochDay = task.scheduledEpochDay ?: return emptyList()
    val startMinute = task.startMinute ?: return emptyList()

    val date = LocalDate.ofEpochDay(epochDay)
    val startTime = LocalTime.of((startMinute / 60).coerceIn(0, 23), (startMinute % 60).coerceIn(0, 59))
    val startZdt = ZonedDateTime.of(date, startTime, zoneId)
    val startMillis = startZdt.toInstant().toEpochMilli()

    val durationMin = task.durationMin.coerceAtLeast(1)
    val leadOffsetMin = (settings.reminderLeadMin + task.travelMin).coerceAtLeast(0)

    val candidates = mutableListOf<ScheduledReminder>()

    if (leadOffsetMin > 0) {
        val leadMillis = startZdt.minusMinutes(leadOffsetMin.toLong()).toInstant().toEpochMilli()
        candidates.add(ScheduledReminder(task.id, ReminderKind.LEAD, leadMillis))
    }

    candidates.add(ScheduledReminder(task.id, ReminderKind.START, startMillis))

    val nudgeMillis = startZdt.plusMinutes(10L).toInstant().toEpochMilli()
    candidates.add(ScheduledReminder(task.id, ReminderKind.NUDGE, nudgeMillis))

    if (durationMin > 10) {
        val wrapUpMillis = startZdt.plusMinutes((durationMin - 10).toLong()).toInstant().toEpochMilli()
        if (wrapUpMillis > startMillis) {
            candidates.add(ScheduledReminder(task.id, ReminderKind.WRAP_UP, wrapUpMillis))
        }
    }

    return candidates
        .filter { it.triggerAtMillis > nowMillis }
        .sortedBy { it.triggerAtMillis }
}