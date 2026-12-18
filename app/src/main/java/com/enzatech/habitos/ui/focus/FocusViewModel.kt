package com.enzatech.habitos.ui.focus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.enzatech.habitos.data.db.FocusSessionEntity
import com.enzatech.habitos.data.db.FocusSessionStatus
import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.data.db.TaskStatus
import com.enzatech.habitos.data.repo.FocusRepository
import com.enzatech.habitos.data.repo.TaskRepository
import com.enzatech.habitos.notifications.ReminderScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class FocusViewModel(
    private val initialTaskId: Long,
    private val taskRepository: TaskRepository,
    private val focusRepository: FocusRepository,
    private val reminderScheduler: ReminderScheduler? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FocusUiState())
    val uiState: StateFlow<FocusUiState> = _uiState.asStateFlow()

    private var activeSession: FocusSessionEntity? = null
    private var activeTask: TaskEntity? = null

    init {
        viewModelScope.launch {
            restoreOrStartSession()
            runClockLoop()
        }
    }

    private suspend fun restoreOrStartSession() {
        val existing = focusRepository.observeActiveSession().first()
        val requestedTask = taskRepository.getById(initialTaskId)

        if (existing != null) {
            val sessionTask = existing.taskId?.let { taskRepository.getById(it) }
            val matchesRequested = existing.taskId == initialTaskId ||
                sessionTask?.parentTaskId == initialTaskId ||
                existing.taskId == null

            if (matchesRequested) {
                activeSession = existing
                activeTask = sessionTask ?: requestedTask
                syncStateFromClock()
                return
            } else {
                focusRepository.update(existing.copy(status = FocusSessionStatus.ABANDONED))
            }
        }

        activeTask = requestedTask
        val planned = (requestedTask?.durationMin ?: 25).coerceAtLeast(1)
        startNewSession(
            taskId = requestedTask?.id,
            title = requestedTask?.title.orEmpty(),
            plannedMin = planned,
            isBreak = false,
        )
    }

    private suspend fun startNewSession(
        taskId: Long?,
        title: String,
        plannedMin: Int,
        isBreak: Boolean,
    ) {
        val now = System.currentTimeMillis()
        val durationMs = plannedMin.coerceAtLeast(1) * 60_000L
        val session = FocusSessionEntity(
            taskId = taskId,
            startedAtMillis = now,
            plannedMin = plannedMin.coerceAtLeast(1),
            endAtMillis = now + durationMs,
            status = FocusSessionStatus.RUNNING,
            remainingMsWhenPaused = null,
        )
        val id = focusRepository.insert(session)
        activeSession = session.copy(id = id)
        _uiState.update {
            it.copy(
                title = title,
                plannedMin = session.plannedMin,
                remainingMs = durationMs,
                isPaused = false,
                isBreak = isBreak,
                phase = FocusPhase.ACTIVE,
                showMakeItSmallerSheet = false,
            )
        }
    }

    private suspend fun runClockLoop() {
        while (viewModelScope.isActive) {
            syncStateFromClock()
            delay(500L)
        }
    }

    private suspend fun syncStateFromClock() {
        val session = activeSession ?: return
        if (session.status == FocusSessionStatus.DONE || session.status == FocusSessionStatus.ABANDONED) return

        val isBreak = session.taskId == null
        val title = activeTask?.title.orEmpty()

        if (session.status == FocusSessionStatus.PAUSED) {
            val rem = (session.remainingMsWhenPaused ?: 0L).coerceAtLeast(0L)
            _uiState.update {
                it.copy(
                    title = title,
                    plannedMin = session.plannedMin,
                    remainingMs = rem,
                    isPaused = true,
                    isBreak = isBreak,
                    phase = FocusPhase.ACTIVE,
                )
            }
            return
        }

        val remaining = (session.endAtMillis - System.currentTimeMillis()).coerceAtLeast(0L)
        if (remaining == 0L) {
            val finished = session.copy(status = FocusSessionStatus.DONE, remainingMsWhenPaused = 0L)
            focusRepository.update(finished)
            activeSession = finished
            onSessionFinishedHook(finished, title)
            _uiState.update {
                it.copy(
                    title = title,
                    plannedMin = finished.plannedMin,
                    remainingMs = 0L,
                    isPaused = false,
                    isBreak = isBreak,
                    phase = FocusPhase.FINISHED,
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    title = title,
                    plannedMin = session.plannedMin,
                    remainingMs = remaining,
                    isPaused = false,
                    isBreak = isBreak,
                    phase = FocusPhase.ACTIVE,
                )
            }
        }
    }

    fun togglePauseResume() {
        val session = activeSession ?: return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val updated = if (session.status == FocusSessionStatus.RUNNING) {
                val rem = (session.endAtMillis - now).coerceAtLeast(0L)
                session.copy(status = FocusSessionStatus.PAUSED, remainingMsWhenPaused = rem)
            } else {
                val rem = (session.remainingMsWhenPaused ?: (session.plannedMin * 60_000L)).coerceAtLeast(0L)
                session.copy(
                    status = FocusSessionStatus.RUNNING,
                    endAtMillis = now + rem,
                    remainingMsWhenPaused = null,
                )
            }
            focusRepository.update(updated)
            activeSession = updated
            syncStateFromClock()
        }
    }

    fun addFiveMinutes() {
        val session = activeSession ?: return
        viewModelScope.launch {
            val extraMs = 5 * 60_000L
            val updated = if (session.status == FocusSessionStatus.PAUSED) {
                val rem = (session.remainingMsWhenPaused ?: 0L) + extraMs
                session.copy(plannedMin = session.plannedMin + 5, remainingMsWhenPaused = rem)
            } else {
                session.copy(
                    plannedMin = session.plannedMin + 5,
                    endAtMillis = session.endAtMillis + extraMs,
                )
            }
            focusRepository.update(updated)
            activeSession = updated
            syncStateFromClock()
        }
    }

    fun markDone() {
        viewModelScope.launch {
            val title = activeTask?.title.orEmpty()
            activeSession?.let { session ->
                val doneSession = session.copy(status = FocusSessionStatus.DONE, remainingMsWhenPaused = 0L)
                focusRepository.update(doneSession)
                activeSession = doneSession
                onSessionFinishedHook(doneSession, title)
            }
            activeTask?.let { task ->
                taskRepository.update(
                    task.copy(
                        status = TaskStatus.DONE,
                        completedAtMillis = System.currentTimeMillis(),
                    ),
                )
            }
            _uiState.update { it.copy(remainingMs = 0L, isPaused = false, phase = FocusPhase.FINISHED) }
        }
    }

    fun openMakeItSmaller() {
        _uiState.update { it.copy(showMakeItSmallerSheet = true) }
    }

    fun closeMakeItSmaller() {
        _uiState.update { it.copy(showMakeItSmallerSheet = false) }
    }

    fun startSmallerStep(stepTitle: String, minutes: Int) {
        val trimmed = stepTitle.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            activeSession?.let { old ->
                focusRepository.update(old.copy(status = FocusSessionStatus.ABANDONED))
            }
            val parentId = activeTask?.parentTaskId ?: activeTask?.id ?: initialTaskId
            val subtask = TaskEntity(
                title = trimmed,
                status = TaskStatus.PLANNED,
                parentTaskId = parentId,
                durationMin = minutes.coerceIn(2, 5),
            )
            val subId = taskRepository.insert(subtask)
            activeTask = subtask.copy(id = subId)
            startNewSession(
                taskId = subId,
                title = trimmed,
                plannedMin = minutes.coerceIn(2, 5),
                isBreak = false,
            )
        }
    }

    fun startFiveMinuteBreak() {
        viewModelScope.launch {
            activeTask = null
            startNewSession(
                taskId = null,
                title = "",
                plannedMin = 5,
                isBreak = true,
            )
        }
    }

    private fun onSessionFinishedHook(session: FocusSessionEntity, title: String) {
        reminderScheduler?.showFocusFinishedNotification(title, session.plannedMin)
    }

    companion object {
        fun factory(
            taskId: Long,
            taskRepository: TaskRepository,
            focusRepository: FocusRepository,
            reminderScheduler: ReminderScheduler,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return FocusViewModel(taskId, taskRepository, focusRepository, reminderScheduler) as T
            }
        }
    }
}