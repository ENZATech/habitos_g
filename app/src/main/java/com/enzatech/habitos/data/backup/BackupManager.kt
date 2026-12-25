package com.enzatech.habitos.data.backup

import androidx.room.withTransaction
import com.enzatech.habitos.data.db.AppDatabase
import com.enzatech.habitos.data.db.FocusSessionEntity
import com.enzatech.habitos.data.db.FocusSessionStatus
import com.enzatech.habitos.data.db.LifeAreaEntity
import com.enzatech.habitos.data.db.RoutineEntity
import com.enzatech.habitos.data.db.RoutineLogEntity
import com.enzatech.habitos.data.db.RoutineStepEntity
import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.data.db.TaskStatus
import com.enzatech.habitos.data.prefs.AppSettings
import com.enzatech.habitos.data.prefs.AppStats
import com.enzatech.habitos.data.prefs.SettingsStore
import com.enzatech.habitos.data.prefs.StatsStore
import com.enzatech.habitos.notifications.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupPayload(
    val version: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val settings: BackupSettings = BackupSettings(),
    val stats: BackupStats = BackupStats(),
    val lifeAreas: List<BackupLifeArea> = emptyList(),
    val tasks: List<BackupTask> = emptyList(),
    val routines: List<BackupRoutine> = emptyList(),
    val routineSteps: List<BackupRoutineStep> = emptyList(),
    val routineLogs: List<BackupRoutineLog> = emptyList(),
    val focusSessions: List<BackupFocusSession> = emptyList(),
)

@Serializable
data class BackupSettings(
    val themeMode: String = "SYSTEM",
    val accentKey: String = "INDIGO",
    val bufferMultiplier: Float = 1.5f,
    val reminderLeadMin: Int = 10,
    val onboardingDone: Boolean = false,
)

@Serializable
data class BackupStats(
    val xp: Int = 0,
    val streak: Int = 0,
    val freezeTokens: Int = 0,
    val lastSuccessEpochDay: Long = -1L,
    val badDayEpochDay: Long = -1L,
    val achievements: List<String> = emptyList(),
    val tasksCompleted: Int = 0,
    val focusCompleted: Int = 0,
    val routinesCompleted: Int = 0,
    val successEpochDays: List<Long> = emptyList(),
)

@Serializable
data class BackupLifeArea(
    val id: Long,
    val name: String,
    val colorHex: String,
    val iconKey: String,
    val sortOrder: Int,
)

@Serializable
data class BackupTask(
    val id: Long,
    val title: String,
    val notes: String = "",
    val areaId: Long? = null,
    val status: String = TaskStatus.INBOX.name,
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
    val createdAtMillis: Long = 0L,
)

@Serializable
data class BackupRoutine(
    val id: Long,
    val name: String,
    val areaId: Long? = null,
    val daysMask: Int,
    val startMinute: Int? = null,
    val isEssential: Boolean = false,
    val isActive: Boolean = true,
)

@Serializable
data class BackupRoutineStep(
    val id: Long,
    val routineId: Long,
    val title: String,
    val durationMin: Int,
    val sortOrder: Int,
)

@Serializable
data class BackupRoutineLog(
    val id: Long,
    val routineId: Long,
    val epochDay: Long,
    val completedStepIds: String = "",
    val finished: Boolean = false,
)

@Serializable
data class BackupFocusSession(
    val id: Long,
    val taskId: Long? = null,
    val startedAtMillis: Long,
    val plannedMin: Int,
    val endAtMillis: Long,
    val status: String = FocusSessionStatus.DONE.name,
    val remainingMsWhenPaused: Long? = null,
)

class BackupManager(
    private val database: AppDatabase,
    private val settingsStore: SettingsStore,
    private val statsStore: StatsStore,
    private val reminderScheduler: ReminderScheduler,
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        val settings = settingsStore.settingsFlow.first()
        val stats = statsStore.statsFlow.first()
        val areas = database.lifeAreaDao().getAll()
        val tasks = database.taskDao().getAll()
        val routinesWithSteps = database.routineDao().getAllRoutinesWithSteps()
        val routineLogs = database.routineDao().getAllLogs()
        val focusSessions = database.focusSessionDao().getAll()

        val payload = BackupPayload(
            version = 1,
            exportedAtMillis = System.currentTimeMillis(),
            settings = BackupSettings(
                themeMode = settings.themeMode,
                accentKey = settings.accentKey,
                bufferMultiplier = settings.bufferMultiplier,
                reminderLeadMin = settings.reminderLeadMin,
                onboardingDone = settings.onboardingDone,
            ),
            stats = BackupStats(
                xp = stats.xp,
                streak = stats.streak,
                freezeTokens = stats.freezeTokens,
                lastSuccessEpochDay = stats.lastSuccessEpochDay,
                badDayEpochDay = stats.badDayEpochDay,
                achievements = stats.achievements.toList(),
                tasksCompleted = stats.tasksCompleted,
                focusCompleted = stats.focusCompleted,
                routinesCompleted = stats.routinesCompleted,
                successEpochDays = stats.successEpochDays.toList(),
            ),
            lifeAreas = areas.map {
                BackupLifeArea(it.id, it.name, it.colorHex, it.iconKey, it.sortOrder)
            },
            tasks = tasks.map {
                BackupTask(
                    id = it.id,
                    title = it.title,
                    notes = it.notes,
                    areaId = it.areaId,
                    status = it.status.name,
                    isBig3 = it.isBig3,
                    scheduledEpochDay = it.scheduledEpochDay,
                    startMinute = it.startMinute,
                    durationMin = it.durationMin,
                    estimateMin = it.estimateMin,
                    travelMin = it.travelMin,
                    parentTaskId = it.parentTaskId,
                    rolledOverCount = it.rolledOverCount,
                    reminderEnabled = it.reminderEnabled,
                    completedAtMillis = it.completedAtMillis,
                    createdAtMillis = it.createdAtMillis,
                )
            },
            routines = routinesWithSteps.map { r ->
                val it = r.routine
                BackupRoutine(it.id, it.name, it.areaId, it.daysMask, it.startMinute, it.isEssential, it.isActive)
            },
            routineSteps = routinesWithSteps.flatMap { r ->
                r.steps.map { BackupRoutineStep(it.id, it.routineId, it.title, it.durationMin, it.sortOrder) }
            },
            routineLogs = routineLogs.map {
                BackupRoutineLog(it.id, it.routineId, it.epochDay, it.completedStepIds, it.finished)
            },
            focusSessions = focusSessions.map {
                BackupFocusSession(
                    id = it.id,
                    taskId = it.taskId,
                    startedAtMillis = it.startedAtMillis,
                    plannedMin = it.plannedMin,
                    endAtMillis = it.endAtMillis,
                    status = it.status.name,
                    remainingMsWhenPaused = it.remainingMsWhenPaused,
                )
            },
        )
        json.encodeToString(payload)
    }

    suspend fun importJson(rawJson: String) = withContext(Dispatchers.IO) {
        val payload = json.decodeFromString<BackupPayload>(rawJson)
        require(payload.version >= 1) { "Unsupported backup version" }

        database.withTransaction {
            val areaDao = database.lifeAreaDao()
            val taskDao = database.taskDao()
            val routineDao = database.routineDao()
            val focusDao = database.focusSessionDao()

            focusDao.deleteAll()
            routineDao.deleteAllLogs()
            routineDao.deleteAllSteps()
            routineDao.deleteAllRoutines()
            taskDao.deleteAll()
            areaDao.deleteAll()

            if (payload.lifeAreas.isNotEmpty()) {
                areaDao.insertAll(
                    payload.lifeAreas.map {
                        LifeAreaEntity(it.id, it.name, it.colorHex, it.iconKey, it.sortOrder)
                    },
                )
            }
            if (payload.tasks.isNotEmpty()) {
                taskDao.insertAll(
                    payload.tasks.map {
                        TaskEntity(
                            id = it.id,
                            title = it.title,
                            notes = it.notes,
                            areaId = it.areaId,
                            status = runCatching { TaskStatus.valueOf(it.status) }.getOrDefault(TaskStatus.INBOX),
                            isBig3 = it.isBig3,
                            scheduledEpochDay = it.scheduledEpochDay,
                            startMinute = it.startMinute,
                            durationMin = it.durationMin,
                            estimateMin = it.estimateMin,
                            travelMin = it.travelMin,
                            parentTaskId = it.parentTaskId,
                            rolledOverCount = it.rolledOverCount,
                            reminderEnabled = it.reminderEnabled,
                            completedAtMillis = it.completedAtMillis,
                            createdAtMillis = it.createdAtMillis,
                        )
                    },
                )
            }
            payload.routines.forEach {
                routineDao.insertRoutine(
                    RoutineEntity(it.id, it.name, it.areaId, it.daysMask, it.startMinute, it.isEssential, it.isActive),
                )
            }
            if (payload.routineSteps.isNotEmpty()) {
                routineDao.insertSteps(
                    payload.routineSteps.map {
                        RoutineStepEntity(it.id, it.routineId, it.title, it.durationMin, it.sortOrder)
                    },
                )
            }
            payload.routineLogs.forEach {
                routineDao.upsertLog(
                    RoutineLogEntity(it.id, it.routineId, it.epochDay, it.completedStepIds, it.finished),
                )
            }
            payload.focusSessions.forEach {
                focusDao.insert(
                    FocusSessionEntity(
                        id = it.id,
                        taskId = it.taskId,
                        startedAtMillis = it.startedAtMillis,
                        plannedMin = it.plannedMin,
                        endAtMillis = it.endAtMillis,
                        status = runCatching { FocusSessionStatus.valueOf(it.status) }
                            .getOrDefault(FocusSessionStatus.DONE),
                        remainingMsWhenPaused = it.remainingMsWhenPaused,
                    ),
                )
            }
        }

        settingsStore.restoreSettings(
            AppSettings(
                themeMode = payload.settings.themeMode,
                accentKey = payload.settings.accentKey,
                bufferMultiplier = payload.settings.bufferMultiplier,
                reminderLeadMin = payload.settings.reminderLeadMin,
                onboardingDone = payload.settings.onboardingDone,
            ),
        )
        statsStore.updateStats {
            AppStats(
                xp = payload.stats.xp,
                streak = payload.stats.streak,
                freezeTokens = payload.stats.freezeTokens,
                lastSuccessEpochDay = payload.stats.lastSuccessEpochDay,
                badDayEpochDay = payload.stats.badDayEpochDay,
                achievements = payload.stats.achievements.toSet(),
                tasksCompleted = payload.stats.tasksCompleted,
                focusCompleted = payload.stats.focusCompleted,
                routinesCompleted = payload.stats.routinesCompleted,
                successEpochDays = payload.stats.successEpochDays.toSet(),
            )
        }
        reminderScheduler.rescheduleAllFuture()
    }
}