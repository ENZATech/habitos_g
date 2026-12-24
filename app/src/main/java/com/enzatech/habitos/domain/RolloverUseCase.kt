package com.enzatech.habitos.domain

import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.data.repo.TaskRepository
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

data class BadDayPlan(
    val keepIds: Set<Long>,
    val moveToTomorrowIds: Set<Long>,
)

object RecoveryRules {
    const val KEEPS_MOVING_THRESHOLD = 3
    const val BAD_DAY_MAX_TASKS = 3

    fun isKeepsMoving(rolledOverCount: Int): Boolean =
        rolledOverCount >= KEEPS_MOVING_THRESHOLD

    fun applyRollover(task: TaskEntity, todayEpochDay: Long): TaskEntity =
        task.copy(
            scheduledEpochDay = todayEpochDay,
            startMinute = null,
            isBig3 = false,
            rolledOverCount = task.rolledOverCount + 1,
        )

    /**
     * Keeps at most 3 tasks: Big 3 tasks if any exist, otherwise the first 3 by start time (nulls last).
     */
    fun selectBadDayTasks(openTodayTasks: List<TaskEntity>): BadDayPlan {
        if (openTodayTasks.size <= BAD_DAY_MAX_TASKS) {
            return BadDayPlan(
                keepIds = openTodayTasks.map { it.id }.toSet(),
                moveToTomorrowIds = emptySet(),
            )
        }

        val sorted = openTodayTasks.sortedWith(
            compareBy<TaskEntity>(
                { it.startMinute ?: Int.MAX_VALUE },
                { it.id },
            )
        )

        val bigThree = sorted.filter { it.isBig3 }
        val kept = if (bigThree.isNotEmpty()) {
            bigThree.take(BAD_DAY_MAX_TASKS)
        } else {
            sorted.take(BAD_DAY_MAX_TASKS)
        }

        val keepIds = kept.map { it.id }.toSet()
        val moveIds = openTodayTasks.map { it.id }.filterNot { it in keepIds }.toSet()
        return BadDayPlan(keepIds = keepIds, moveToTomorrowIds = moveIds)
    }

    /**
     * Computes milliseconds until the next Sunday at 18:00 local time.
     */
    fun nextSunday18DelayMillis(now: ZonedDateTime): Long {
        val targetTime = LocalTime.of(18, 0)
        var target = now.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
            .with(targetTime)
            .withSecond(0)
            .withNano(0)
        if (!target.isAfter(now)) {
            target = target.plusWeeks(1)
        }
        return Duration.between(now, target).toMillis().coerceAtLeast(60_000L)
    }
}

class RolloverUseCase(
    private val taskRepository: TaskRepository,
) {
    suspend fun run(todayEpochDay: Long = LocalDate.now().toEpochDay()): Int {
        return taskRepository.rollOverPastTasks(todayEpochDay)
    }
}