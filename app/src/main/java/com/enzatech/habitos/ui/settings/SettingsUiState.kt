package com.enzatech.habitos.ui.settings

import com.enzatech.habitos.data.prefs.AppSettings

data class ReliabilityStatus(
    val notificationsEnabled: Boolean = true,
    val exactAlarmsAllowed: Boolean = true,
    val ignoringBatteryOptimizations: Boolean = true,
)

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val reliability: ReliabilityStatus = ReliabilityStatus(),
    val versionName: String = "1.0",
    val snackbarMessageRes: Int? = null,
    val isBusy: Boolean = false,
)