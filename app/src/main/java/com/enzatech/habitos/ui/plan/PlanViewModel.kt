package com.enzatech.habitos.ui.plan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.enzatech.habitos.R
import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.data.db.TaskStatus
import com.enzatech.habitos.data.prefs.SettingsStore
import com.enzatech.habitos.data.repo.AreaRepository
import com.enzatech.habitos.data.repo.TaskRepository
import com.enzatech.habitos.ui.components.TimelineTaskBlock
import com.enzatech.habitos.ui.editor.TaskEditorDraft
import com.enzatech.habitos.ui.editor.formatMinuteOfDay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

private data class PlanControls(
    val selectedDate: LocalDate = LocalDate.now(),
    val weekStart: LocalDate = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
    val editingDraft: TaskEditorDraft? = null,
    val menuTask: TaskEntity? = null,
    val snackbarEvent: PlanSnackbarEvent? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class PlanViewModel(
    private val taskRepository: TaskRepository,
    private val areaRepository: AreaRepository,
    private val settingsStore: SettingsStore,
) : ViewModel() {

    private val controls = MutableStateFlow(PlanControls())

    private val weekTasksFlow = controls
        .flatMapLatest { ctrl ->
            val startEpoch = ctrl.weekStart.toEpochDay()
            taskRepository.observeTasksInRange(startEpoch, startEpoch + 6)
        }

    val uiState: StateFlow<PlanUiState> = combine(
        weekTasksFlow,
        areaRepository.observeAll(),
        settingsStore.settingsFlow,
        controls,
    ) { weekTasks, areas, settings, ctrl ->
        val today = LocalDate.now()
        val areaMap = areas.associateBy { it.id }
        val daysWithTasks = weekTasks.mapNotNull { it.scheduledEpochDay }.toSet()

        val weekDays = (0..6).map { offset ->
            val day = ctrl.weekStart.plusDays(offset.toLong())
            WeekDayItem(
                date = day,
                isSelected = day == ctrl.selectedDate,
                isToday = day == today,
                hasTasks = day.toEpochDay() in daysWithTasks,
            )
        }

        val selectedEpoch = ctrl.selectedDate.toEpochDay()
        val dayTasks = weekTasks.filter { it.scheduledEpochDay == selectedEpoch }
        val scheduled = dayTasks
            .filter { it.startMinute != null }
            .map { TimelineTaskBlock(task = it, area = areaMap[it.areaId]) }
        val unscheduled = dayTasks
            .filter { it.startMinute == null }
            .map { TimelineTaskBlock(task = it, area = areaMap[it.areaId]) }

        PlanUiState(
            selectedDate = ctrl.selectedDate,
            weekStart = ctrl.weekStart,
            weekDays = weekDays,
            scheduledBlocks = scheduled,
            unscheduledTasks = unscheduled,
            areas = areas,
            bufferMultiplier = settings.bufferMultiplier,
            editingDraft = ctrl.editingDraft,
            menuTask = ctrl.menuTask,
            snackbarEvent = ctrl.snackbarEvent,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = PlanUiState(),
    )

    fun selectDate(date: LocalDate) {
        val monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        controls.update { it.copy(selectedDate = date, weekStart = monday) }
    }

    fun shiftWeek(weeksDelta: Long) {
        controls.update { ctrl ->
            val nextDate = ctrl.selectedDate.plusWeeks(weeksDelta)
            ctrl.copy(
                selectedDate = nextDate,
                weekStart = ctrl.weekStart.plusWeeks(weeksDelta),
            )
        }
    }

    fun openNewTaskForSelectedDay() {
        val epochDay = controls.value.selectedDate.toEpochDay()
        controls.update {
            it.copy(
                editingDraft = TaskEditorDraft(
                    status = TaskStatus.PLANNED,
                    scheduledEpochDay = epochDay,
                ),
            )
        }
    }

    fun openEditor(task: TaskEntity) {
        viewModelScope.launch {
            val subtasks = taskRepository.observeSubtasks(task.id).first()
            controls.update { it.copy(editingDraft = TaskEditorDraft.fromEntity(task, subtasks)) }
        }
    }

    fun closeEditor() {
        controls.update { it.copy(editingDraft = null) }
    }

    fun saveEditor(draft: TaskEditorDraft) {
        if (draft.title.isBlank()) return
        viewModelScope.launch {
            val entity = draft.toTaskEntity()
            val parentId = if (entity.id == 0L) {
                taskRepository.insert(entity)
            } else {
                taskRepository.update(entity)
                entity.id
            }

            val existingSubtasks = taskRepository.observeSubtasks(parentId).first()
            val keptIds = draft.subtasks.mapNotNull { it.id.takeIf { id -> id != 0L } }.toSet()
            existingSubtasks.filter { it.id !in keptIds }.forEach { taskRepository.delete(it) }
            draft.subtasks.forEach { sub ->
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

    fun openBlockMenu(task: TaskEntity) {
        controls.update { it.copy(menuTask = task) }
    }

    fun closeBlockMenu() {
        controls.update { it.copy(menuTask = null) }
    }

    fun moveToTomorrow(task: TaskEntity) {
        viewModelScope.launch {
            val nextDay = (task.scheduledEpochDay ?: controls.value.selectedDate.toEpochDay()) + 1L
            taskRepository.update(task.copy(scheduledEpochDay = nextDay))
            controls.update {
                it.copy(
                    menuTask = null,
                    snackbarEvent = PlanSnackbarEvent(R.string.plan_moved_tomorrow),
                )
            }
        }
    }

    fun moveToNextFreeSlot(task: TaskEntity) {
        viewModelScope.launch {
            val selectedDate = controls.value.selectedDate
            val dayEpoch = task.scheduledEpochDay ?: selectedDate.toEpochDay()
            val tasksOnDay = taskRepository.observeTasksForDay(dayEpoch).first()
            val isToday = dayEpoch == LocalDate.now().toEpochDay()
            val startFrom = if (isToday) {
                val now = LocalTime.now()
                val rawMin = now.hour * 60 + now.minute
                ((rawMin + 4) / 5) * 5
            } else {
                6 * 60
            }

            val slot = findNextFreeSlot(
                tasksOnDay = tasksOnDay,
                excludeTaskId = task.id,
                durationMin = task.durationMin,
                startFromMinute = startFrom,
            )

            if (slot != null) {
                taskRepository.update(task.copy(startMinute = slot))
                controls.update {
                    it.copy(
                        menuTask = null,
                        snackbarEvent = PlanSnackbarEvent(
                            messageRes = R.string.plan_moved_next_slot,
                            formatArg = formatMinuteOfDay(slot),
                        ),
                    )
                }
            } else {
                controls.update {
                    it.copy(
                        menuTask = null,
                        snackbarEvent = PlanSnackbarEvent(R.string.plan_no_free_slot),
                    )
                }
            }
        }
    }

    fun clearSnackbar() {
        controls.update { it.copy(snackbarEvent = null) }
    }

    companion object {
        fun factory(
            taskRepository: TaskRepository,
            areaRepository: AreaRepository,
            settingsStore: SettingsStore,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return PlanViewModel(taskRepository, areaRepository, settingsStore) as T
            }
        }
    }
}