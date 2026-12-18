package com.enzatech.habitos.ui.routines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.enzatech.habitos.data.db.RoutineLogEntity
import com.enzatech.habitos.data.db.RoutineStepEntity
import com.enzatech.habitos.data.repo.RoutineRepository
import com.enzatech.habitos.ui.focus.formatMmSs
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate

data class RoutineRunUiState(
    val routineName: String = "",
    val steps: List<RoutineStepEntity> = emptyList(),
    val currentStepIndex: Int = 0,
    val remainingMs: Long = 0L,
    val isPaused: Boolean = false,
    val isFinished: Boolean = false,
) {
    val currentStep: RoutineStepEntity? get() = steps.getOrNull(currentStepIndex)
    val plannedMin: Int get() = (currentStep?.durationMin ?: 1).coerceAtLeast(1)
    val progress: Float
        get() {
            val total = (plannedMin * 60_000L).toFloat()
            return (remainingMs.toFloat() / total).coerceIn(0f, 1f)
        }
    val formattedTime: String get() = formatMmSs(remainingMs)
}

class RoutineRunViewModel(
    private val routineId: Long,
    private val routineRepository: RoutineRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RoutineRunUiState())
    val uiState: StateFlow<RoutineRunUiState> = _uiState.asStateFlow()

    private val todayEpochDay = LocalDate.now().toEpochDay()
    private var currentLogId: Long = 0L
    private val completedStepIds = mutableSetOf<Long>()
    private var stepEndAtMillis: Long = 0L

    init {
        viewModelScope.launch {
            loadAndResume()
            runTicker()
        }
    }

    private suspend fun loadAndResume() {
        val routineWithSteps = routineRepository.observeActiveRoutinesWithSteps()
            .first()
            .firstOrNull { it.routine.id == routineId } ?: return

        val orderedSteps = routineWithSteps.steps.sortedBy { it.sortOrder }
        val existingLog = routineRepository.observeLog(routineId, todayEpochDay).first()
        if (existingLog != null) {
            currentLogId = existingLog.id
            existingLog.completedStepIds
                .split(",")
                .mapNotNull { it.trim().toLongOrNull() }
                .forEach { completedStepIds.add(it) }
        }

        val resumeIndex = orderedSteps.indexOfFirst { it.id !in completedStepIds }
        if (orderedSteps.isEmpty() || (existingLog?.finished == true && resumeIndex == -1)) {
            _uiState.value = RoutineRunUiState(
                routineName = routineWithSteps.routine.name,
                steps = orderedSteps,
                currentStepIndex = 0,
                isFinished = true,
            )
            return
        }

        val startIdx = if (resumeIndex >= 0) resumeIndex else 0
        startStep(routineWithSteps.routine.name, orderedSteps, startIdx)
    }

    private fun startStep(
        routineName: String,
        steps: List<RoutineStepEntity>,
        index: Int,
    ) {
        val step = steps.getOrNull(index) ?: return
        val durationMs = step.durationMin.coerceAtLeast(1) * 60_000L
        stepEndAtMillis = System.currentTimeMillis() + durationMs
        _uiState.value = RoutineRunUiState(
            routineName = routineName,
            steps = steps,
            currentStepIndex = index,
            remainingMs = durationMs,
            isPaused = false,
            isFinished = false,
        )
    }

    private suspend fun runTicker() {
        while (viewModelScope.isActive) {
            val state = _uiState.value
            if (!state.isFinished && !state.isPaused && state.currentStep != null) {
                val rem = (stepEndAtMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                _uiState.update { it.copy(remainingMs = rem) }
            }
            delay(500L)
        }
    }

    fun togglePauseResume() {
        val state = _uiState.value
        if (state.isFinished) return
        if (state.isPaused) {
            stepEndAtMillis = System.currentTimeMillis() + state.remainingMs
            _uiState.update { it.copy(isPaused = false) }
        } else {
            val rem = (stepEndAtMillis - System.currentTimeMillis()).coerceAtLeast(0L)
            _uiState.update { it.copy(isPaused = true, remainingMs = rem) }
        }
    }

    fun completeCurrentStep() {
        val state = _uiState.value
        val step = state.currentStep ?: return
        viewModelScope.launch {
            completedStepIds.add(step.id)
            advanceOrFinish(state)
        }
    }

    fun skipCurrentStep() {
        val state = _uiState.value
        if (state.currentStep == null) return
        viewModelScope.launch {
            advanceOrFinish(state)
        }
    }

    fun goBackStep() {
        val state = _uiState.value
        if (state.currentStepIndex <= 0) return
        startStep(state.routineName, state.steps, state.currentStepIndex - 1)
    }

    private suspend fun advanceOrFinish(state: RoutineRunUiState) {
        val nextIndex = state.currentStepIndex + 1
        val finished = nextIndex >= state.steps.size
        val log = RoutineLogEntity(
            id = currentLogId,
            routineId = routineId,
            epochDay = todayEpochDay,
            completedStepIds = completedStepIds.joinToString(","),
            finished = finished,
        )
        currentLogId = routineRepository.upsertLog(log)

        if (finished) {
            onRoutineFinishedHook()
            _uiState.update { it.copy(isFinished = true, remainingMs = 0L) }
        } else {
            startStep(state.routineName, state.steps, nextIndex)
        }
    }

    private fun onRoutineFinishedHook() {
        // Hook for XP and streak updates in Phase 10
    }

    companion object {
        fun factory(
            routineId: Long,
            routineRepository: RoutineRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return RoutineRunViewModel(routineId, routineRepository) as T
            }
        }
    }
}