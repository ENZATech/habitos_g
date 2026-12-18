package com.enzatech.habitos.ui.routines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.enzatech.habitos.data.db.RoutineEntity
import com.enzatech.habitos.data.db.RoutineStepEntity
import com.enzatech.habitos.data.db.RoutineWithSteps
import com.enzatech.habitos.data.repo.AreaRepository
import com.enzatech.habitos.data.repo.RoutineRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RoutinesViewModel(
    private val routineRepository: RoutineRepository,
    private val areaRepository: AreaRepository,
) : ViewModel() {

    private val editingDraft = MutableStateFlow<RoutineEditorDraft?>(null)

    val uiState: StateFlow<RoutinesUiState> = combine(
        routineRepository.observeActiveRoutinesWithSteps(),
        areaRepository.observeAll(),
        editingDraft,
    ) { routines, areas, draft ->
        val areaMap = areas.associateBy { it.id }
        RoutinesUiState(
            routines = routines.map { RoutineListItem(it, areaMap[it.routine.areaId]) },
            areas = areas,
            editingDraft = draft,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = RoutinesUiState(),
    )

    fun openNewRoutine() {
        editingDraft.value = RoutineEditorDraft()
    }

    fun openEditRoutine(item: RoutineWithSteps) {
        editingDraft.value = RoutineEditorDraft.fromRoutineWithSteps(item)
    }

    fun closeEditor() {
        editingDraft.value = null
    }

    fun saveRoutine(draft: RoutineEditorDraft) {
        if (draft.name.isBlank() || draft.steps.isEmpty()) return
        viewModelScope.launch {
            val entity = RoutineEntity(
                id = draft.id,
                name = draft.name.trim(),
                areaId = draft.areaId,
                daysMask = if (draft.daysMask == 0) ALL_DAYS_MASK else draft.daysMask,
                startMinute = draft.startMinute,
                isEssential = draft.isEssential,
                isActive = true,
            )
            val steps = draft.steps.mapIndexed { index, step ->
                RoutineStepEntity(
                    routineId = draft.id,
                    title = step.title.trim(),
                    durationMin = step.durationMin.coerceAtLeast(1),
                    sortOrder = index,
                )
            }
            routineRepository.saveRoutine(entity, steps)
            editingDraft.value = null
        }
    }

    fun deleteRoutine(routineId: Long) {
        if (routineId == 0L) return
        viewModelScope.launch {
            routineRepository.deleteRoutine(routineId)
            editingDraft.value = null
        }
    }

    fun addMorningTemplate() {
        viewModelScope.launch {
            val healthId = uiState.value.areas.firstOrNull { it.name.equals("Health", ignoreCase = true) }?.id
            val entity = RoutineEntity(
                name = "Morning",
                areaId = healthId,
                daysMask = ALL_DAYS_MASK,
                startMinute = 7 * 60 + 30,
                isEssential = true,
                isActive = true,
            )
            val steps = listOf(
                RoutineStepEntity(routineId = 0L, title = "Drink water", durationMin = 2, sortOrder = 0),
                RoutineStepEntity(routineId = 0L, title = "Wash up", durationMin = 5, sortOrder = 1),
                RoutineStepEntity(routineId = 0L, title = "Breakfast", durationMin = 15, sortOrder = 2),
                RoutineStepEntity(routineId = 0L, title = "Plan the day", durationMin = 5, sortOrder = 3),
            )
            routineRepository.saveRoutine(entity, steps)
        }
    }

    fun addNightTemplate() {
        viewModelScope.launch {
            val restId = uiState.value.areas.firstOrNull { it.name.equals("Rest", ignoreCase = true) }?.id
            val entity = RoutineEntity(
                name = "Night",
                areaId = restId,
                daysMask = ALL_DAYS_MASK,
                startMinute = 22 * 60,
                isEssential = true,
                isActive = true,
            )
            val steps = listOf(
                RoutineStepEntity(routineId = 0L, title = "Pack bag", durationMin = 5, sortOrder = 0),
                RoutineStepEntity(routineId = 0L, title = "Phone on charger", durationMin = 2, sortOrder = 1),
                RoutineStepEntity(routineId = 0L, title = "Brush teeth", durationMin = 3, sortOrder = 2),
            )
            routineRepository.saveRoutine(entity, steps)
        }
    }

    companion object {
        fun factory(
            routineRepository: RoutineRepository,
            areaRepository: AreaRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return RoutinesViewModel(routineRepository, areaRepository) as T
            }
        }
    }
}