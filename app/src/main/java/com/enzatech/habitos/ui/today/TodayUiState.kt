package com.enzatech.habitos.ui.today

import com.enzatech.habitos.data.db.LifeAreaEntity
import com.enzatech.habitos.data.db.RoutineWithSteps
import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.data.db.TaskStatus
import com.enzatech.habitos.ui.editor.TaskEditorDraft
import java.time.LocalDate

enum class TodayViewMode {
    LIST,
    TIMELINE,
}

data class TodayTaskItem(
    val task: TaskEntity,
    val area: LifeAreaEntity? = null,
)

data class TodayRoutineItem(
    val routineWithSteps: RoutineWithSteps,
    val area: LifeAreaEntity? = null,
) {
    val totalMinutes: Int
        get() = routineWithSteps.steps.sumOf { it.durationMin }
}

data class NowNextLater(
    val now: TodayTaskItem? = null,
    val next: TodayTaskItem? = null,
    val later: List<TodayTaskItem> = emptyList(),
)

data class TodayUiState(
    val date: LocalDate = LocalDate.now(),
    val allTasks: List<TodayTaskItem> = emptyList(),
    val big3Tasks: List<TodayTaskItem> = emptyList(),
    val nowNextLater: NowNextLater = NowNextLater(),
    val routinesToday: List<TodayRoutineItem> = emptyList(),
    val areas: List<LifeAreaEntity> = emptyList(),
    val bufferMultiplier: Float = 1.5f,
    val viewMode: TodayViewMode = TodayViewMode.LIST,
    val laterExpanded: Boolean = false,
    val editingDraft: TaskEditorDraft? = null,
    val confettiTrigger: Int = 0,
    val snackbarMessageRes: Int? = null,
    val isBadDay: Boolean = false,
    val showBadDaySheet: Boolean = false,
    val keepsMovingTask: TaskEntity? = null,
) {
    val totalCount: Int get() = allTasks.size
    val doneCount: Int get() = allTasks.count { it.task.status == TaskStatus.DONE }
    val progress: Float get() = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount.toFloat()
}

fun computeNowNextLater(
    tasks: List<TodayTaskItem>,
    currentMinuteOfDay: Int,
): NowNextLater {
    val openTasks = tasks.filter {
        it.task.status != TaskStatus.DONE && it.task.status != TaskStatus.SKIPPED
    }
    if (openTasks.isEmpty()) return NowNextLater()

    val coveringNow = openTasks.firstOrNull { item ->
        val start = item.task.startMinute ?: return@firstOrNull false
        currentMinuteOfDay in start until (start + item.task.durationMin.coerceAtLeast(1))
    }
    val nowItem = coveringNow ?: openTasks.firstOrNull { it.task.isBig3 }

    val remainingAfterNow = openTasks.filter { it.task.id != nowItem?.task?.id }
    val nextItem = remainingAfterNow
        .filter { it.task.startMinute != null }
        .sortedBy { it.task.startMinute }
        .firstOrNull { (it.task.startMinute ?: 0) >= currentMinuteOfDay }
        ?: remainingAfterNow.firstOrNull { it.task.startMinute != null }

    val laterItems = tasks.filter { item ->
        item.task.id != nowItem?.task?.id && item.task.id != nextItem?.task?.id
    }

    return NowNextLater(now = nowItem, next = nextItem, later = laterItems)
}