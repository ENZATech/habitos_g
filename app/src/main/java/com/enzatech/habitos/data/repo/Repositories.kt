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
import com.enzatech.habitos.notifications.ReminderScheduler
import kotlinx.coroutines.flow.Flow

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
}

class RoutineRepository(private val dao: RoutineDao) {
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
        return routineId
    }

    suspend fun deleteRoutine(id: Long) {
        dao.deleteStepsForRoutine(id)
        dao.deleteRoutine(id)
    }

    suspend fun upsertLog(log: RoutineLogEntity): Long = dao.upsertLog(log)
}

class FocusRepository(private val dao: FocusSessionDao) {
    fun observeActiveSession(): Flow<FocusSessionEntity?> = dao.observeActiveSession()
    fun observeCompletedSessions(): Flow<List<FocusSessionEntity>> = dao.observeCompletedSessions()

    suspend fun insert(session: FocusSessionEntity): Long = dao.insert(session)
    suspend fun update(session: FocusSessionEntity) = dao.update(session)
}