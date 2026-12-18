package com.enzatech.habitos.ui.routines

import com.enzatech.habitos.data.db.LifeAreaEntity
import com.enzatech.habitos.data.db.RoutineWithSteps

val WEEKDAY_LETTERS = listOf("M", "T", "W", "T", "F", "S", "S")
const val ALL_DAYS_MASK = 0b1111111

data class RoutineListItem(
    val routineWithSteps: RoutineWithSteps,
    val area: LifeAreaEntity? = null,
) {
    val sortedSteps get() = routineWithSteps.steps.sortedBy { it.sortOrder }
    val totalMinutes: Int get() = routineWithSteps.steps.sumOf { it.durationMin }
}

data class EditableRoutineStep(
    val title: String,
    val durationMin: Int = 5,
)

data class RoutineEditorDraft(
    val id: Long = 0L,
    val name: String = "",
    val areaId: Long? = null,
    val daysMask: Int = ALL_DAYS_MASK,
    val startMinute: Int? = null,
    val isEssential: Boolean = true,
    val steps: List<EditableRoutineStep> = emptyList(),
) {
    companion object {
        fun fromRoutineWithSteps(item: RoutineWithSteps): RoutineEditorDraft =
            RoutineEditorDraft(
                id = item.routine.id,
                name = item.routine.name,
                areaId = item.routine.areaId,
                daysMask = item.routine.daysMask,
                startMinute = item.routine.startMinute,
                isEssential = item.routine.isEssential,
                steps = item.steps.sortedBy { it.sortOrder }.map {
                    EditableRoutineStep(title = it.title, durationMin = it.durationMin)
                },
            )
    }
}

data class RoutinesUiState(
    val routines: List<RoutineListItem> = emptyList(),
    val areas: List<LifeAreaEntity> = emptyList(),
    val editingDraft: RoutineEditorDraft? = null,
)

fun formatDaysMask(mask: Int): String {
    return WEEKDAY_LETTERS.mapIndexedNotNull { index, letter ->
        if ((mask and (1 shl index)) != 0) letter else null
    }.joinToString(" ")
}