package com.enzatech.habitos.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.enzatech.habitos.R
import com.enzatech.habitos.data.backup.BackupManager
import com.enzatech.habitos.data.prefs.SettingsStore
import com.enzatech.habitos.notifications.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class SettingsControls(
    val reliability: ReliabilityStatus = ReliabilityStatus(),
    val snackbarMessageRes: Int? = null,
    val isBusy: Boolean = false,
)

class SettingsViewModel(
    private val settingsStore: SettingsStore,
    private val reminderScheduler: ReminderScheduler,
    private val backupManager: BackupManager,
    private val versionName: String,
) : ViewModel() {

    private val controls = MutableStateFlow(SettingsControls())

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsStore.settingsFlow,
        controls,
    ) { settings, ctrl ->
        SettingsUiState(
            settings = settings,
            reliability = ctrl.reliability,
            versionName = versionName,
            snackbarMessageRes = ctrl.snackbarMessageRes,
            isBusy = ctrl.isBusy,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SettingsUiState(versionName = versionName),
    )

    fun updateReliabilityStatus(status: ReliabilityStatus) {
        controls.update { it.copy(reliability = status) }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { settingsStore.setThemeMode(mode) }
    }

    fun setAccentKey(key: String) {
        viewModelScope.launch { settingsStore.setAccentKey(key) }
    }

    fun setBufferMultiplier(multiplier: Float) {
        viewModelScope.launch { settingsStore.setBufferMultiplier(multiplier) }
    }

    fun setReminderLeadMin(minutes: Int) {
        viewModelScope.launch {
            settingsStore.setReminderLeadMin(minutes)
            reminderScheduler.rescheduleAllFuture()
        }
    }

    fun exportBackup(writeContent: suspend (String) -> Unit) {
        viewModelScope.launch {
            controls.update { it.copy(isBusy = true) }
            val ok = runCatching {
                val json = backupManager.exportJson()
                writeContent(json)
            }.isSuccess
            controls.update {
                it.copy(
                    isBusy = false,
                    snackbarMessageRes = if (ok) R.string.settings_export_success else R.string.settings_backup_error,
                )
            }
        }
    }

    fun importBackup(readContent: suspend () -> String) {
        viewModelScope.launch {
            controls.update { it.copy(isBusy = true) }
            val ok = runCatching {
                val raw = readContent()
                backupManager.importJson(raw)
            }.isSuccess
            controls.update {
                it.copy(
                    isBusy = false,
                    snackbarMessageRes = if (ok) R.string.settings_import_success else R.string.settings_backup_error,
                )
            }
        }
    }

    fun clearSnackbar() {
        controls.update { it.copy(snackbarMessageRes = null) }
    }

    companion object {
        fun factory(
            settingsStore: SettingsStore,
            reminderScheduler: ReminderScheduler,
            backupManager: BackupManager,
            versionName: String,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SettingsViewModel(
                    settingsStore = settingsStore,
                    reminderScheduler = reminderScheduler,
                    backupManager = backupManager,
                    versionName = versionName,
                ) as T
            }
        }
    }
}