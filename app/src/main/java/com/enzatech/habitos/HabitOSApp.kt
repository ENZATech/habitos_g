package com.enzatech.habitos

import android.app.Application
import com.enzatech.habitos.di.AppContainer
import com.enzatech.habitos.notifications.NotificationChannels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class HabitOSApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationChannels.createAll(this)
        appScope.launch {
            container.reminderScheduler.rescheduleAllFuture()
        }
    }
}