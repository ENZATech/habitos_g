package com.enzatech.habitos.ui.inbox

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.data.db.TaskStatus
import com.enzatech.habitos.data.prefs.SettingsStore
import com.enzatech.habitos.data.repo.AreaRepository
import com.enzatech.habitos.data.repo.TaskRepository
import com.enzatech.habitos.ui.editor.TaskEditorDraft
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class InboxViewModel(
    private val taskRepository: TaskRepository,
    private val areaRepository: AreaRepository,
    private val settingsStore: SettingsStore,
) : ViewModel() {

    private val editingDraft = MutableStateFlow<TaskEditorDraft?>(null)
    private val lastDeleted = MutableStateFlow<DeletedTaskSnapshot?>(null)

    val uiState: StateFlow<InboxUiState> = combine(
        taskRepository.observeInboxTasks(),
        areaRepository.observeAll(),
        settingsStore.settingsFlow,
        editingDraft,
        lastDeleted,
    ) { tasks, areas, settings, draft, deleted ->
        val areaMap = areas.associateBy { it.id }
        InboxUiState(
            items = tasks.map { task -> InboxTaskItem(task = task, area = areaMap[task.areaId]) },
            areas = areas,
            bufferMultiplier = settings.bufferMultiplier,
            editingDraft = draft,
            lastDeleted = deleted,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = InboxUiState(),
    )

    fun quickCapture(rawTitle: String) {
        val title = rawTitle.trim()
        if (title.isEmpty()) return
        viewModelScope.launch {
            taskRepository.insert(
                TaskEntity(
                    title = title,
                    status = TaskStatus.INBOX,
                    createdAtMillis = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun moveToToday(task: TaskEntity) {
        viewModelScope.launch {
            val today = LocalDate.now().toEpochDay()
            taskRepository.update(
                task.copy(
                    status = TaskStatus.PLANNED,
                    scheduledEpochDay = today,
                ),
            )
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            val subtasks = taskRepository.observeSubtasks(task.id).first()
            lastDeleted.value = DeletedTaskSnapshot(task = task, subtasks = subtasks)
            taskRepository.deleteWithSubtasks(task.id)
        }
    }

    fun undoDelete() {
        val snapshot = lastDeleted.value ?: return
        lastDeleted.value = null
        viewModelScope.launch {
            val restoredId = taskRepository.insert(snapshot.task.copy(id = 0L))
            snapshot.subtasks.forEach { sub ->
                taskRepository.insert(sub.copy(id = 0L, parentTaskId = restoredId))
            }
        }
    }

    fun openEditor(task: TaskEntity) {
        viewModelScope.launch {
            val subtasks = taskRepository.observeSubtasks(task.id).first()
            editingDraft.value = TaskEditorDraft.fromEntity(task, subtasks)
        }
    }

    fun closeEditor() {
        editingDraft.value = null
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
            existingSubtasks.filter { it.id !in keptIds }.forEach { removed ->
                taskRepository.delete(removed)
            }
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
                    val orig = existingSubtasks.firstOrNull { it.id == sub.id }
                    if (orig != null) {
                        taskRepository.update(
                            orig.copy(
                                title = sub.title,
                                status = subStatus,
                                completedAtMillis = completedAt,
                            ),
                        )
                    }
                }
            }
            editingDraft.value = null
        }
    }

    companion object {
        fun factory(
            taskRepository: TaskRepository,
            areaRepository: AreaRepository,
            settingsStore: SettingsStore,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return InboxViewModel(taskRepository, areaRepository, settingsStore) as T
            }
        }
    }
}