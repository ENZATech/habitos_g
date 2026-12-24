package com.enzatech.habitos.ui.recovery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.data.db.TaskStatus
import com.enzatech.habitos.data.repo.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

class WeeklyResetViewModel(
    private val taskRepository: TaskRepository,
) : ViewModel() {

    private val today: LocalDate = LocalDate.now()
    private val weekStartEpochDay: Long = today.minusDays(6).toEpochDay()
    private val todayEpochDay: Long = today.toEpochDay()
    private val nextMondayEpochDay: Long = today
        .with(TemporalAdjusters.next(DayOfWeek.MONDAY))
        .toEpochDay()

    private val doneCountFlow = MutableStateFlow(0)

    val uiState: StateFlow<WeeklyResetUiState> = combine(
        doneCountFlow,
        taskRepository.observeTasksInRange(weekStartEpochDay, todayEpochDay),
        taskRepository.observeTasksInRange(nextMondayEpochDay, nextMondayEpochDay),
    ) { doneCount, weekTasks, mondayTasks ->
        val openThisWeek = weekTasks.filter { it.status == TaskStatus.PLANNED }
        val openMonday = mondayTasks.filter { it.status == TaskStatus.PLANNED }
        WeeklyResetUiState(
            doneThisWeekCount = doneCount,
            openTasks = openThisWeek,
            mondayTasks = openMonday,
            mondayBig3Count = openMonday.count { it.isBig3 },
            nextMondayEpochDay = nextMondayEpochDay,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WeeklyResetUiState(nextMondayEpochDay = nextMondayEpochDay),
    )

    init {
        viewModelScope.launch {
            doneCountFlow.value = taskRepository.getDoneCountInRange(
                startEpochDay = weekStartEpochDay,
                endEpochDay = todayEpochDay,
            )
        }
    }

    fun keepForNextWeek(task: TaskEntity) {
        viewModelScope.launch {
            taskRepository.moveTasksToDay(
                taskIds = listOf(task.id),
                targetEpochDay = nextMondayEpochDay,
            )
        }
    }

    fun dropTask(task: TaskEntity) {
        viewModelScope.launch {
            taskRepository.delete(task)
        }
    }

    fun toggleMondayBig3(task: TaskEntity): Boolean {
        val currentBig3 = uiState.value.mondayBig3Count
        if (!task.isBig3 && currentBig3 >= 3) return false
        viewModelScope.launch {
            taskRepository.update(task.copy(isBig3 = !task.isBig3))
        }
        return true
    }

    companion object {
        fun factory(taskRepository: TaskRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return WeeklyResetViewModel(taskRepository) as T
                }
            }
    }
}