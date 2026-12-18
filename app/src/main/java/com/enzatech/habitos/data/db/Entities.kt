package com.enzatech.habitos.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "life_areas")
data class LifeAreaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val colorHex: String,
    val iconKey: String,
    val sortOrder: Int,
)

@Entity(
    tableName = "tasks",
    indices = [
        Index(value = ["scheduledEpochDay"]),
        Index(value = ["status"]),
    ],
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val notes: String = "",
    val areaId: Long? = null,
    val status: TaskStatus = TaskStatus.INBOX,
    val isBig3: Boolean = false,
    val scheduledEpochDay: Long? = null,
    val startMinute: Int? = null,
    val durationMin: Int = 25,
    val estimateMin: Int? = null,
    val travelMin: Int = 0,
    val parentTaskId: Long? = null,
    val rolledOverCount: Int = 0,
    val reminderEnabled: Boolean = true,
    val completedAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val areaId: Long? = null,
    val daysMask: Int,
    val startMinute: Int? = null,
    val isEssential: Boolean = false,
    val isActive: Boolean = true,
)

@Entity(
    tableName = "routine_steps",
    indices = [Index(value = ["routineId"])],
)
data class RoutineStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val routineId: Long,
    val title: String,
    val durationMin: Int,
    val sortOrder: Int,
)

@Entity(
    tableName = "routine_logs",
    indices = [Index(value = ["routineId", "epochDay"])],
)
data class RoutineLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val routineId: Long,
    val epochDay: Long,
    val completedStepIds: String = "",
    val finished: Boolean = false,
)

@Entity(
    tableName = "focus_sessions",
    indices = [Index(value = ["taskId"])],
)
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val taskId: Long? = null,
    val startedAtMillis: Long,
    val plannedMin: Int,
    val endAtMillis: Long,
    val status: FocusSessionStatus = FocusSessionStatus.RUNNING,
    val remainingMsWhenPaused: Long? = null,
)

data class RoutineWithSteps(
    @Embedded val routine: RoutineEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "routineId",
    )
    val steps: List<RoutineStepEntity>,
)