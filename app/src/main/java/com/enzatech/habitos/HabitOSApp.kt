package com.enzatech.habitos

import android.app.Application
import com.enzatech.habitos.di.AppContainer

class HabitOSApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}