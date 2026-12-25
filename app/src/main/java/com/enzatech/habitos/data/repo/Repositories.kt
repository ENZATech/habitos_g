package com.enzatech.habitos.data.repo

import com.enzatech.habitos.data.db.FocusSessionDao
import com.enzatech.habitos.data.db.FocusSessionEntity
import com.enzatech.habitos.data.db.LifeAreaDao
import com.enzatech.habitos.data.db.LifeAreaEntity
import com.enzatech.habitos.data.db.RoutineDao
import com.enzatech.habitos.data.db.RoutineEntity
import com.enzatech.habitos.data.db.RoutineLogEntity
import com.enzatech.habitos.data.db.RoutineStepEntity
import com.enzatech.habitos.data.db.RoutineWithSteps
import com.enzatech.habitos.data.db.TaskDao
import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.domain.RecoveryRules
import com.enzatech.habitos.notifications.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class AreaRepository(private val dao: LifeAreaDao) {
    fun observeAll(): Flow<List<LifeAreaEntity>> = dao.observeAll()
    suspend fun getAll(): List<LifeAreaEntity> = dao.getAll()
}

class TaskRepository(
    private val dao: TaskDao,
    private val reminderScheduler: ReminderScheduler? = null,
) {
    fun observeTasksForDay(epochDay: Long): Flow<List<TaskEntity>> = dao.observeTasksForDay(epochDay)
    fun observeTasksInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<TaskEntity>> =
        dao.observeTasksInRange(startEpochDay, endEpochDay)
    fun observeInboxTasks(): Flow<List<TaskEntity>> = dao.observeInboxTasks()
    fun observeOpenTasksBeforeDay(epochDay: Long): Flow<List<TaskEntity>> = dao.observeOpenTasksBeforeDay(epochDay)
    fun observeSubtasks(parentId: Long): Flow<List<TaskEntity>> = dao.observeSubtasks(parentId)

    suspend fun getById(id: Long): TaskEntity? = dao.getById(id)
    suspend fun getOpenTasksBeforeDay(epochDay: Long): List<TaskEntity> = dao.getOpenTasksBeforeDay(epochDay)

    suspend fun insert(task: TaskEntity): Long {
        val id = dao.insert(task)
        if (task.parentTaskId == null) {
            reminderScheduler?.scheduleFor(task.copy(id = id))
        }
        return id
    }

    suspend fun update(task: TaskEntity) {
        dao.update(task)
        if (task.parentTaskId == null) {
            reminderScheduler?.scheduleFor(task)
        }
    }

    suspend fun delete(task: TaskEntity) {
        dao.delete(task)
        if (task.parentTaskId == null) {
            reminderScheduler?.cancelFor(task.id)
        }
    }

    suspend fun deleteWithSubtasks(id: Long) {
        dao.deleteWithSubtasks(id)
        reminderScheduler?.cancelFor(id)
    }

    suspend fun rollOverPastTasks(todayEpochDay: Long): Int {
        val pastTasks = dao.getOpenTasksBeforeDay(todayEpochDay)
        pastTasks.forEach { task ->
            val updated = RecoveryRules.applyRollover(task, todayEpochDay)
            dao.update(updated)
            reminderScheduler?.cancelFor(task.id)
        }
        return pastTasks.size
    }

    suspend fun moveTasksToDay(taskIds: List<Long>, targetEpochDay: Long) {
        taskIds.forEach { id ->
            val existing = dao.getById(id) ?: return@forEach
            val updated = existing.copy(
                scheduledEpochDay = targetEpochDay,
                startMinute = null,
                isBig3 = false,
            )
            dao.update(updated)
            reminderScheduler?.cancelFor(id)
        }
    }

    suspend fun getDoneCountInRange(startEpochDay: Long, endEpochDay: Long): Int =
        dao.getDoneCountInRange(startEpochDay, endEpochDay)
}

class RoutineRepository(
    private val dao: RoutineDao,
    private val reminderScheduler: ReminderScheduler? = null,
) {
    fun observeActiveRoutinesWithSteps(): Flow<List<RoutineWithSteps>> = dao.observeActiveRoutinesWithSteps()
    fun observeLog(routineId: Long, epochDay: Long): Flow<RoutineLogEntity?> = dao.observeLog(routineId, epochDay)

    suspend fun saveRoutine(routine: RoutineEntity, steps: List<RoutineStepEntity>): Long {
        val routineId = if (routine.id == 0L) {
            dao.insertRoutine(routine)
        } else {
            dao.updateRoutine(routine)
            dao.deleteStepsForRoutine(routine.id)
            routine.id
        }
        val orderedSteps = steps.mapIndexed { index, step ->
            step.copy(id = 0L, routineId = routineId, sortOrder = index)
        }
        if (orderedSteps.isNotEmpty()) {
            dao.insertSteps(orderedSteps)
        }

        val startMin = routine.startMinute
        if (routine.isActive && startMin != null && routine.daysMask != 0) {
            val nextMillis = computeNextRoutineTriggerMillis(routine.daysMask, startMin)
            if (nextMillis != null) {
                reminderScheduler?.scheduleForRoutine(routineId, routine.name, nextMillis)
            }
        } else {
            reminderScheduler?.cancelForRoutine(routineId)
        }

        return routineId
    }

    suspend fun deleteRoutine(id: Long) {
        dao.deleteStepsForRoutine(id)
        dao.deleteRoutine(id)
        reminderScheduler?.cancelForRoutine(id)
    }

    suspend fun upsertLog(log: RoutineLogEntity): Long = dao.upsertLog(log)

    private fun computeNextRoutineTriggerMillis(daysMask: Int, startMinute: Int): Long? {
        val nowMillis = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val time = LocalTime.of((startMinute / 60).coerceIn(0, 23), (startMinute % 60).coerceIn(0, 59))
        for (offset in 0..7) {
            val candidateDay = today.plusDays(offset.toLong())
            val bit = 1 shl (candidateDay.dayOfWeek.value - 1)
            if ((daysMask and bit) != 0) {
                val millis = ZonedDateTime.of(candidateDay, time, zone).toInstant().toEpochMilli()
                if (millis > nowMillis) return millis
            }
        }
        return null
    }
}

class FocusRepository(private val dao: FocusSessionDao) {
    fun observeActiveSession(): Flow<FocusSessionEntity?> = dao.observeActiveSession()
    fun observeCompletedSessions(): Flow<List<FocusSessionEntity>> = dao.observeCompletedSessions()

    suspend fun insert(session: FocusSessionEntity): Long = dao.insert(session)
    suspend fun update(session: FocusSessionEntity) = dao.update(session)
}