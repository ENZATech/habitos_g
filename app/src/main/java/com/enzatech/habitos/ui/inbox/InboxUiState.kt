package com.enzatech.habitos.ui.inbox

import com.enzatech.habitos.data.db.LifeAreaEntity
import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.ui.editor.TaskEditorDraft

data class InboxTaskItem(
    val task: TaskEntity,
    val area: LifeAreaEntity? = null,
)

data class DeletedTaskSnapshot(
    val task: TaskEntity,
    val subtasks: List<TaskEntity>,
)

data class InboxUiState(
    val items: List<InboxTaskItem> = emptyList(),
    val areas: List<LifeAreaEntity> = emptyList(),
    val bufferMultiplier: Float = 1.5f,
    val editingDraft: TaskEditorDraft? = null,
    val lastDeleted: DeletedTaskSnapshot? = null,
)