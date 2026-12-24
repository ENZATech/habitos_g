package com.enzatech.habitos.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LifeAreaDao {
    @Query("SELECT * FROM life_areas ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<LifeAreaEntity>>

    @Query("SELECT * FROM life_areas ORDER BY sortOrder ASC")
    suspend fun getAll(): List<LifeAreaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(areas: List<LifeAreaEntity>)

    @Query("DELETE FROM life_areas")
    suspend fun deleteAll()
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE parentTaskId IS NULL AND scheduledEpochDay = :epochDay ORDER BY startMinute IS NULL, startMinute ASC, createdAtMillis ASC")
    fun observeTasksForDay(epochDay: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE parentTaskId IS NULL AND scheduledEpochDay BETWEEN :startEpochDay AND :endEpochDay ORDER BY scheduledEpochDay ASC, startMinute IS NULL, startMinute ASC, createdAtMillis ASC")
    fun observeTasksInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE parentTaskId IS NULL AND status = 'INBOX' ORDER BY createdAtMillis DESC")
    fun observeInboxTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE parentTaskId IS NULL AND status = 'PLANNED' AND scheduledEpochDay < :epochDay ORDER BY scheduledEpochDay ASC, createdAtMillis ASC")
    fun observeOpenTasksBeforeDay(epochDay: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE parentTaskId = :parentId ORDER BY createdAtMillis ASC")
    fun observeSubtasks(parentId: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE parentTaskId IS NULL AND status = 'PLANNED' AND scheduledEpochDay < :epochDay")
    suspend fun getOpenTasksBeforeDay(epochDay: Long): List<TaskEntity>

    @Query("SELECT * FROM tasks")
    suspend fun getAll(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: TaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<TaskEntity>)

    @Update
    suspend fun update(task: TaskEntity)

    @Delete
    suspend fun delete(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id OR parentTaskId = :id")
    suspend fun deleteWithSubtasks(id: Long)

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()

    @Query(
    """
    SELECT COUNT(*) FROM tasks
    WHERE status = 'DONE'
      AND scheduledEpochDay BETWEEN :startEpochDay AND :endEpochDay
    """
)
suspend fun getDoneCountInRange(startEpochDay: Long, endEpochDay: Long): Int
}

@Dao
interface RoutineDao {
    @Transaction
    @Query("SELECT * FROM routines WHERE isActive = 1 ORDER BY startMinute IS NULL, startMinute ASC, id ASC")
    fun observeActiveRoutinesWithSteps(): Flow<List<RoutineWithSteps>>

    @Transaction
    @Query("SELECT * FROM routines ORDER BY id ASC")
    suspend fun getAllRoutinesWithSteps(): List<RoutineWithSteps>

    @Query("SELECT * FROM routine_logs WHERE routineId = :routineId AND epochDay = :epochDay LIMIT 1")
    fun observeLog(routineId: Long, epochDay: Long): Flow<RoutineLogEntity?>

    @Query("SELECT * FROM routine_logs")
    suspend fun getAllLogs(): List<RoutineLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutine(routine: RoutineEntity): Long

    @Update
    suspend fun updateRoutine(routine: RoutineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSteps(steps: List<RoutineStepEntity>)

    @Query("DELETE FROM routine_steps WHERE routineId = :routineId")
    suspend fun deleteStepsForRoutine(routineId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: RoutineLogEntity): Long

    @Query("DELETE FROM routines WHERE id = :id")
    suspend fun deleteRoutine(id: Long)

    @Query("DELETE FROM routines")
    suspend fun deleteAllRoutines()

    @Query("DELETE FROM routine_steps")
    suspend fun deleteAllSteps()

    @Query("DELETE FROM routine_logs")
    suspend fun deleteAllLogs()
}

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions WHERE status IN ('RUNNING', 'PAUSED') ORDER BY startedAtMillis DESC LIMIT 1")
    fun observeActiveSession(): Flow<FocusSessionEntity?>

    @Query("SELECT * FROM focus_sessions WHERE status = 'DONE'")
    fun observeCompletedSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions")
    suspend fun getAll(): List<FocusSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: FocusSessionEntity): Long

    @Update
    suspend fun update(session: FocusSessionEntity)

    @Query("DELETE FROM focus_sessions")
    suspend fun deleteAll()
}