package com.enzatech.habitos.ui.plan

import com.enzatech.habitos.data.db.LifeAreaEntity
import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.data.db.TaskStatus
import com.enzatech.habitos.ui.components.TimelineTaskBlock
import com.enzatech.habitos.ui.editor.TaskEditorDraft
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class WeekDayItem(
    val date: LocalDate,
    val isSelected: Boolean,
    val isToday: Boolean,
    val hasTasks: Boolean,
)

data class PlanSnackbarEvent(
    val messageRes: Int,
    val formatArg: String? = null,
)

data class PlanUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val weekStart: LocalDate = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
    val weekDays: List<WeekDayItem> = emptyList(),
    val scheduledBlocks: List<TimelineTaskBlock> = emptyList(),
    val unscheduledTasks: List<TimelineTaskBlock> = emptyList(),
    val areas: List<LifeAreaEntity> = emptyList(),
    val bufferMultiplier: Float = 1.5f,
    val editingDraft: TaskEditorDraft? = null,
    val menuTask: TaskEntity? = null,
    val snackbarEvent: PlanSnackbarEvent? = null,
) {
    val isSelectedToday: Boolean
        get() = selectedDate == LocalDate.now()
}

fun findNextFreeSlot(
    tasksOnDay: List<TaskEntity>,
    excludeTaskId: Long,
    durationMin: Int,
    startFromMinute: Int,
    dayEndMinute: Int = 23 * 60,
): Int? {
    val needed = durationMin.coerceAtLeast(5)
    val searchStart = startFromMinute.coerceAtLeast(6 * 60)
    if (searchStart + needed > dayEndMinute) return null

    val occupied = tasksOnDay
        .filter { it.id != excludeTaskId && it.startMinute != null && it.status != TaskStatus.SKIPPED }
        .map { task ->
            val start = task.startMinute!!
            start to (start + task.durationMin.coerceAtLeast(5))
        }
        .sortedBy { it.first }

    var candidate = searchStart
    for ((occStart, occEnd) in occupied) {
        if (candidate + needed <= occStart) {
            return candidate
        }
        if (occEnd > candidate) {
            candidate = occEnd
        }
    }
    return if (candidate + needed <= dayEndMinute) candidate else null
}