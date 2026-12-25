package com.enzatech.habitos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.enzatech.habitos.data.prefs.AppSettings
import com.enzatech.habitos.ui.navigation.HabitOSAppScaffold
import com.enzatech.habitos.ui.theme.HabitOSTheme
import com.enzatech.habitos.ui.theme.resolveDarkTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as HabitOSApp).container
        val focusTaskId = intent?.getLongExtra(EXTRA_FOCUS_TASK_ID, 0L)?.takeIf { it > 0L }
        val openWeeklyReset = intent?.getBooleanExtra(EXTRA_OPEN_WEEKLY_RESET, false) == true
        setContent {
            val settings by container.settingsStore.settingsFlow.collectAsStateWithLifecycle(
                initialValue = AppSettings(),
            )
            HabitOSTheme(
                darkTheme = resolveDarkTheme(settings.themeMode, isSystemInDarkTheme()),
                accentKey = settings.accentKey,
            ) {
                HabitOSAppScaffold(
                    container = container,
                    initialFocusTaskId = focusTaskId,
                    openWeeklyReset = openWeeklyReset,
                )
            }
        }
    }

    companion object {
        const val EXTRA_FOCUS_TASK_ID = "extra_focus_task_id"
        const val EXTRA_OPEN_WEEKLY_RESET = "extra_open_weekly_reset"
    }
}