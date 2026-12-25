package com.enzatech.habitos.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.enzatech.habitos.R
import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.data.db.TaskStatus
import com.enzatech.habitos.data.prefs.SettingsStore
import com.enzatech.habitos.data.prefs.StatsStore
import com.enzatech.habitos.data.repo.AreaRepository
import com.enzatech.habitos.data.repo.RoutineRepository
import com.enzatech.habitos.data.repo.TaskRepository
import com.enzatech.habitos.domain.RecoveryRules
import com.enzatech.habitos.domain.RewardsUseCase
import com.enzatech.habitos.ui.editor.TaskEditorDraft
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

private data class TodayControls(
    val viewMode: TodayViewMode = TodayViewMode.LIST,
    val laterExpanded: Boolean = false,
    val editingDraft: TaskEditorDraft? = null,
    val confettiTrigger: Int = 0,
    val snackbarMessageRes: Int? = null,
    val showBadDaySheet: Boolean = false,
    val keepsMovingTask: TaskEntity? = null,
)

class TodayViewModel(
    private val taskRepository: TaskRepository,
    private val areaRepository: AreaRepository,
    private val routineRepository: RoutineRepository,
    private val settingsStore: SettingsStore,
    private val statsStore: StatsStore,
) : ViewModel() {

    private val rewardsUseCase = RewardsUseCase(statsStore)
    private val todayDate = LocalDate.now()
    private val todayEpochDay = todayDate.toEpochDay()
    private val todayWeekdayBit = 1 shl (todayDate.dayOfWeek.value - 1)

    private val controls = MutableStateFlow(TodayControls())

    private val prefsFlow = combine(
        settingsStore.settingsFlow,
        statsStore.statsFlow,
    ) { settings, stats ->
        settings.bufferMultiplier to (stats.badDayEpochDay == todayEpochDay)
    }

    val uiState: StateFlow<TodayUiState> = combine(
        taskRepository.observeTasksForDay(todayEpochDay),
        areaRepository.observeAll(),
        routineRepository.observeActiveRoutinesWithSteps(),
        prefsFlow,
        controls,
    ) { tasks, areas, routines, (bufferMultiplier, isBadDay), ctrl ->
        val areaMap = areas.associateBy { it.id }
        val taskItems = tasks.map { TodayTaskItem(task = it, area = areaMap[it.areaId]) }
        val big3 = taskItems.filter { it.task.isBig3 }.take(3)
        val nowTime = LocalTime.now()
        val nowMin = nowTime.hour * 60 + nowTime.minute
        val routinesToday = routines
            .filter { (it.routine.daysMask and todayWeekdayBit) != 0 }
            .filter { !isBadDay || it.routine.isEssential }
            .map { TodayRoutineItem(routineWithSteps = it, area = areaMap[it.routine.areaId]) }

        TodayUiState(
            date = todayDate,
            allTasks = taskItems,
            big3Tasks = big3,
            nowNextLater = computeNowNextLater(taskItems, nowMin),
            routinesToday = routinesToday,
            areas = areas,
            bufferMultiplier = bufferMultiplier,
            viewMode = ctrl.viewMode,
            laterExpanded = ctrl.laterExpanded,
            editingDraft = ctrl.editingDraft,
            confettiTrigger = ctrl.confettiTrigger,
            snackbarMessageRes = ctrl.snackbarMessageRes,
            isBadDay = isBadDay,
            showBadDaySheet = ctrl.showBadDaySheet,
            keepsMovingTask = ctrl.keepsMovingTask,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = TodayUiState(date = todayDate),
    )

    fun toggleViewMode() {
        controls.update {
            it.copy(
                viewMode = if (it.viewMode == TodayViewMode.LIST) {
                    TodayViewMode.TIMELINE
                } else {
                    TodayViewMode.LIST
                },
            )
        }
    }

    fun toggleLaterExpanded() {
        controls.update { it.copy(laterExpanded = !it.laterExpanded) }
    }

    fun toggleTaskDone(task: TaskEntity) {
        viewModelScope.launch {
            val markingDone = task.status != TaskStatus.DONE
            val updated = task.copy(
                status = if (markingDone) TaskStatus.DONE else TaskStatus.PLANNED,
                completedAtMillis = if (markingDone) System.currentTimeMillis() else null,
            )
            taskRepository.update(updated)
            if (markingDone) {
                controls.update { it.copy(confettiTrigger = it.confettiTrigger + 1) }
                onTaskCompletedHook(updated)
            }
        }
    }

    fun toggleBig3(task: TaskEntity) {
        viewModelScope.launch {
            if (!task.isBig3) {
                val currentBig3Count = uiState.value.allTasks.count {
                    it.task.isBig3 && it.task.id != task.id
                }
                if (currentBig3Count >= 3) {
                    controls.update { it.copy(snackbarMessageRes = R.string.today_big3_limit_message) }
                    return@launch
                }
            }
            taskRepository.update(task.copy(isBig3 = !task.isBig3))
        }
    }

    fun openEditor(task: TaskEntity) {
        viewModelScope.launch {
            val subtasks = taskRepository.observeSubtasks(task.id).first()
            controls.update {
                it.copy(
                    editingDraft = TaskEditorDraft.fromEntity(task, subtasks),
                    keepsMovingTask = null,
                )
            }
        }
    }

    fun closeEditor() {
        controls.update { it.copy(editingDraft = null) }
    }

    fun saveEditor(draft: TaskEditorDraft) {
        if (draft.title.isBlank()) return
        viewModelScope.launch {
            var adjustedDraft = draft
            if (draft.isBig3 && draft.scheduledEpochDay == todayEpochDay) {
                val otherBig3Count = uiState.value.allTasks.count {
                    it.task.isBig3 && it.task.id != draft.id
                }
                if (otherBig3Count >= 3) {
                    adjustedDraft = draft.copy(isBig3 = false)
                    controls.update { it.copy(snackbarMessageRes = R.string.today_big3_limit_message) }
                }
            }

            val entity = adjustedDraft.toTaskEntity()
            val parentId = if (entity.id == 0L) {
                taskRepository.insert(entity)
            } else {
                taskRepository.update(entity)
                entity.id
            }

            val existingSubtasks = taskRepository.observeSubtasks(parentId).first()
            val keptIds = adjustedDraft.subtasks.mapNotNull { it.id.takeIf { id -> id != 0L } }.toSet()
            existingSubtasks.filter { it.id !in keptIds }.forEach { taskRepository.delete(it) }
            adjustedDraft.subtasks.forEach { sub ->
                val subStatus = if (sub.isDone) TaskStatus.DONE else TaskStatus.INBOX
                val completedAt = if (sub.isDone) System.currentTimeMillis() else null
                if (sub.id == 0L) {
                    taskRepository.insert(
                        TaskEntity(
                            title = sub.title,
                            status = subStatus,
                            parentTaskId = parentId,
                            completedAtMillis = completedAt,
                        ),
                    )
                } else {
                    existingSubtasks.firstOrNull { it.id == sub.id }?.let { orig ->
                        taskRepository.update(
                            orig.copy(title = sub.title, status = subStatus, completedAtMillis = completedAt),
                        )
                    }
                }
            }
            controls.update { it.copy(editingDraft = null) }
        }
    }

    fun openBadDaySheet() {
        controls.update { it.copy(showBadDaySheet = true) }
    }

    fun closeBadDaySheet() {
        controls.update { it.copy(showBadDaySheet = false) }
    }

    fun activateBadDay() {
        viewModelScope.launch {
            val openTasks = uiState.value.allTasks
                .map { it.task }
                .filter { it.status != TaskStatus.DONE && it.status != TaskStatus.SKIPPED }
            val plan = RecoveryRules.selectBadDayTasks(openTasks)
            if (plan.moveToTomorrowIds.isNotEmpty()) {
                taskRepository.moveTasksToDay(
                    taskIds = plan.moveToTomorrowIds.toList(),
                    targetEpochDay = todayEpochDay + 1L,
                )
            }
            statsStore.setBadDayEpochDay(todayEpochDay)
            controls.update { it.copy(showBadDaySheet = false) }
        }
    }

    fun clearBadDay() {
        viewModelScope.launch {
            statsStore.setBadDayEpochDay(0L)
        }
    }

    fun openKeepsMoving(task: TaskEntity) {
        controls.update { it.copy(keepsMovingTask = task) }
    }

    fun closeKeepsMoving() {
        controls.update { it.copy(keepsMovingTask = null) }
    }

    fun makeKeepsMovingSmaller(task: TaskEntity) {
        viewModelScope.launch {
            taskRepository.update(
                task.copy(
                    durationMin = 5,
                    rolledOverCount = 0,
                ),
            )
            controls.update { it.copy(keepsMovingTask = null) }
        }
    }

    fun dropTask(task: TaskEntity) {
        viewModelScope.launch {
            taskRepository.delete(task)
            controls.update { it.copy(keepsMovingTask = null) }
        }
    }

    fun showComingSoonMessage(messageRes: Int) {
        controls.update { it.copy(snackbarMessageRes = messageRes) }
    }

    fun clearSnackbarMessage() {
        controls.update { it.copy(snackbarMessageRes = null) }
    }

    fun clearConfetti() {
        controls.update { it.copy(confettiTrigger = 0) }
    }

    private suspend fun onTaskCompletedHook(task: TaskEntity) {
        val outcome = rewardsUseCase.recordTaskCompleted(
            isBig3 = task.isBig3,
            todayEpochDay = todayEpochDay,
        )
        if (outcome.wasFreshStart) {
            controls.update { it.copy(snackbarMessageRes = R.string.streak_fresh_start) }
        }
    }

    companion object {
        fun factory(
            taskRepository: TaskRepository,
            areaRepository: AreaRepository,
            routineRepository: RoutineRepository,
            settingsStore: SettingsStore,
            statsStore: StatsStore,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return TodayViewModel(
                    taskRepository = taskRepository,
                    areaRepository = areaRepository,
                    routineRepository = routineRepository,
                    settingsStore = settingsStore,
                    statsStore = statsStore,
                ) as T
            }
        }
    }
}