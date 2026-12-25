package com.enzatech.habitos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.enzatech.habitos.data.prefs.AppSettings
import com.enzatech.habitos.ui.navigation.HabitOSAppScaffold
import com.enzatech.habitos.ui.onboarding.OnboardingScreen
import com.enzatech.habitos.ui.theme.HabitOSTheme
import com.enzatech.habitos.ui.theme.resolveDarkTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as HabitOSApp).container
        val focusTaskId = intent?.getLongExtra(EXTRA_FOCUS_TASK_ID, 0L)?.takeIf { it > 0L }
        val openWeeklyReset = intent?.getBooleanExtra(EXTRA_OPEN_WEEKLY_RESET, false) == true
        setContent {
            val loadedSettings by container.settingsStore.settingsFlow
                .collectAsStateWithLifecycle(initialValue = null)
            val effectiveSettings = loadedSettings ?: AppSettings()

            HabitOSTheme(
                darkTheme = resolveDarkTheme(effectiveSettings.themeMode, isSystemInDarkTheme()),
                accentKey = effectiveSettings.accentKey,
            ) {
                when {
                    loadedSettings == null -> {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background,
                        ) {}
                    }
                    !loadedSettings!!.onboardingDone -> {
                        OnboardingScreen(
                            onFinished = {
                                lifecycleScope.launch {
                                    container.settingsStore.setOnboardingDone(true)
                                }
                            },
                        )
                    }
                    else -> {
                        HabitOSAppScaffold(
                            container = container,
                            initialFocusTaskId = focusTaskId,
                            openWeeklyReset = openWeeklyReset,
                        )
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_FOCUS_TASK_ID = "extra_focus_task_id"
        const val EXTRA_OPEN_WEEKLY_RESET = "extra_open_weekly_reset"
    }
}