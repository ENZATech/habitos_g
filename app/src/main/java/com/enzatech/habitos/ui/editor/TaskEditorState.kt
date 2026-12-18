package com.enzatech.habitos.ui.editor

import androidx.compose.ui.graphics.Color
import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.data.db.TaskStatus
import kotlin.math.ceil

data class EditableSubtask(
    val id: Long = 0L,
    val title: String,
    val isDone: Boolean = false,
)

data class TaskEditorDraft(
    val id: Long = 0L,
    val title: String = "",
    val notes: String = "",
    val areaId: Long? = null,
    val status: TaskStatus = TaskStatus.INBOX,
    val scheduledEpochDay: Long? = null,
    val startMinute: Int? = null,
    val durationMin: Int = 25,
    val estimateMinText: String = "",
    val isBig3: Boolean = false,
    val reminderEnabled: Boolean = true,
    val rolledOverCount: Int = 0,
    val travelMin: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val completedAtMillis: Long? = null,
    val subtasks: List<EditableSubtask> = emptyList(),
) {
    val estimateMin: Int?
        get() = estimateMinText.trim().toIntOrNull()?.takeIf { it > 0 }

    fun toTaskEntity(): TaskEntity {
        val resolvedStatus = when {
            status == TaskStatus.DONE || status == TaskStatus.SKIPPED -> status
            scheduledEpochDay != null -> TaskStatus.PLANNED
            else -> TaskStatus.INBOX
        }
        return TaskEntity(
            id = id,
            title = title.trim(),
            notes = notes.trim(),
            areaId = areaId,
            status = resolvedStatus,
            isBig3 = isBig3,
            scheduledEpochDay = scheduledEpochDay,
            startMinute = startMinute,
            durationMin = durationMin.coerceAtLeast(5),
            estimateMin = estimateMin,
            travelMin = travelMin,
            parentTaskId = null,
            rolledOverCount = rolledOverCount,
            reminderEnabled = reminderEnabled,
            completedAtMillis = completedAtMillis,
            createdAtMillis = createdAtMillis,
        )
    }

    companion object {
        fun fromEntity(task: TaskEntity, subtasks: List<TaskEntity>): TaskEditorDraft =
            TaskEditorDraft(
                id = task.id,
                title = task.title,
                notes = task.notes,
                areaId = task.areaId,
                status = task.status,
                scheduledEpochDay = task.scheduledEpochDay,
                startMinute = task.startMinute,
                durationMin = task.durationMin,
                estimateMinText = task.estimateMin?.toString().orEmpty(),
                isBig3 = task.isBig3,
                reminderEnabled = task.reminderEnabled,
                rolledOverCount = task.rolledOverCount,
                travelMin = task.travelMin,
                createdAtMillis = task.createdAtMillis,
                completedAtMillis = task.completedAtMillis,
                subtasks = subtasks.map {
                    EditableSubtask(
                        id = it.id,
                        title = it.title,
                        isDone = it.status == TaskStatus.DONE,
                    )
                },
            )
    }
}

fun computeBufferedMinutes(estimateMin: Int, bufferMultiplier: Float): Int {
    if (estimateMin <= 0) return 5
    val raw = estimateMin * bufferMultiplier
    return (ceil(raw / 5.0).toInt() * 5).coerceAtLeast(5)
}

fun parseHexColor(hex: String, fallback: Color = Color(0xFF4F5FC9)): Color {
    return runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)
}