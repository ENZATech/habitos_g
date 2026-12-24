package com.enzatech.habitos.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.enzatech.habitos.data.db.AppDatabase
import com.enzatech.habitos.data.prefs.SettingsStore
import com.enzatech.habitos.data.prefs.StatsStore
import com.enzatech.habitos.data.repo.AreaRepository
import com.enzatech.habitos.data.repo.FocusRepository
import com.enzatech.habitos.data.repo.RoutineRepository
import com.enzatech.habitos.data.repo.TaskRepository
import com.enzatech.habitos.notifications.ReminderScheduler

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "habitos_settings")
private val Context.statsDataStore: DataStore<Preferences> by preferencesDataStore(name = "habitos_stats")

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: AppDatabase = AppDatabase.create(appContext)
    val settingsStore: SettingsStore = SettingsStore(appContext.settingsDataStore)
    val statsStore: StatsStore = StatsStore(appContext.statsDataStore)

    val reminderScheduler: ReminderScheduler = ReminderScheduler(
        context = appContext,
        taskDao = database.taskDao(),
        settingsStore = settingsStore,
    )

    val taskRepository: TaskRepository = TaskRepository(database.taskDao(), reminderScheduler)
    val areaRepository: AreaRepository = AreaRepository(database.lifeAreaDao())
    val routineRepository: RoutineRepository = RoutineRepository(database.routineDao(), reminderScheduler)
    val focusRepository: FocusRepository = FocusRepository(database.focusSessionDao())

    val rolloverUseCase: com.enzatech.habitos.domain.RolloverUseCase by lazy {
    com.enzatech.habitos.domain.RolloverUseCase(taskRepository)
    }
}