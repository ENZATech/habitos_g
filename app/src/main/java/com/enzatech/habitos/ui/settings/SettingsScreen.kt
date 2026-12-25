package com.enzatech.habitos.ui.settings

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.enzatech.habitos.R
import com.enzatech.habitos.data.backup.BackupManager
import com.enzatech.habitos.di.AppContainer
import com.enzatech.habitos.ui.components.HabitOSCard
import com.enzatech.habitos.ui.theme.AccentPreset
import com.enzatech.habitos.ui.theme.HabitOSTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val LEAD_TIME_OPTIONS = listOf(0, 5, 10, 15, 30)

@Composable
fun SettingsRoute(
    container: AppContainer,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val versionName = remember(context) {
        runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "1.0"
    }
    val backupManager = remember(container) {
        BackupManager(
            database = container.database,
            settingsStore = container.settingsStore,
            statsStore = container.statsStore,
            reminderScheduler = container.reminderScheduler,
        )
    }
    val vm: SettingsViewModel = viewModel(
        factory = SettingsViewModel.factory(
            settingsStore = container.settingsStore,
            reminderScheduler = container.reminderScheduler,
            backupManager = backupManager,
            versionName = versionName,
        ),
    )
    val state by vm.uiState.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val refresh = { vm.updateReliabilityStatus(readReliabilityStatus(context)) }
        refresh()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        if (uri != null) {
            vm.exportBackup { json ->
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open output stream")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            vm.importBackup {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Cannot open input stream")
                }
            }
        }
    }

    SettingsScreen(
        state = state,
        onNavigateBack = onNavigateBack,
        onThemeChange = vm::setThemeMode,
        onAccentChange = vm::setAccentKey,
        onBufferChange = vm::setBufferMultiplier,
        onLeadMinChange = vm::setReminderLeadMin,
        onOpenNotifSettings = { openNotificationSettings(context) },
        onOpenExactAlarmSettings = { openExactAlarmSettings(context) },
        onOpenBatterySettings = { openBatterySettings(context) },
        onExportClick = { exportLauncher.launch("habitos-backup.json") },
        onImportClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
        onClearSnackbar = vm::clearSnackbar,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onNavigateBack: () -> Unit,
    onThemeChange: (String) -> Unit,
    onAccentChange: (String) -> Unit,
    onBufferChange: (Float) -> Unit,
    onLeadMinChange: (Int) -> Unit,
    onOpenNotifSettings: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onExportClick: () -> Unit,
    onImportClick: () -> Unit,
    onClearSnackbar: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarText = state.snackbarMessageRes?.let { stringResource(id = it) }
    val isDark = isSystemInDarkTheme()

    LaunchedEffect(snackbarText) {
        if (snackbarText != null) {
            snackbarHostState.showSnackbar(snackbarText)
            onClearSnackbar()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(id = R.string.settings_back_cd),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "appearance") {
                SectionHeading(stringResource(id = R.string.settings_appearance_heading))
                Spacer(modifier = Modifier.height(6.dp))
                HabitOSCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = stringResource(id = R.string.settings_theme_label),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "SYSTEM" to R.string.settings_theme_system,
                                "LIGHT" to R.string.settings_theme_light,
                                "DARK" to R.string.settings_theme_dark,
                            ).forEach { (mode, labelRes) ->
                                FilterChip(
                                    selected = state.settings.themeMode == mode,
                                    onClick = { onThemeChange(mode) },
                                    label = { Text(stringResource(id = labelRes)) },
                                )
                            }
                        }

                        Text(
                            text = stringResource(id = R.string.settings_accent_label),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            AccentPreset.entries.forEach { preset ->
                                val selected = state.settings.accentKey == preset.key
                                val swatchColor = if (isDark) preset.darkPrimary else preset.lightPrimary
                                val label = stringResource(id = accentLabelRes(preset))
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable { onAccentChange(preset.key) }
                                        .semantics { contentDescription = label },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .then(
                                                if (selected) {
                                                    Modifier.border(
                                                        width = 2.dp,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        shape = CircleShape,
                                                    )
                                                } else {
                                                    Modifier
                                                },
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "planning") {
                SectionHeading(stringResource(id = R.string.settings_planning_heading))
                Spacer(modifier = Modifier.height(6.dp))
                HabitOSCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(
                                id = R.string.settings_buffer_label,
                                state.settings.bufferMultiplier,
                            ),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Text(
                            text = stringResource(id = R.string.settings_buffer_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Slider(
                            value = state.settings.bufferMultiplier.coerceIn(1.0f, 2.0f),
                            onValueChange = { raw ->
                                val snapped = (raw * 4f).roundToInt() / 4f
                                onBufferChange(snapped.coerceIn(1.0f, 2.0f))
                            },
                            valueRange = 1.0f..2.0f,
                            steps = 3,
                        )

                        Text(
                            text = stringResource(id = R.string.settings_lead_label),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            LEAD_TIME_OPTIONS.forEach { mins ->
                                FilterChip(
                                    selected = state.settings.reminderLeadMin == mins,
                                    onClick = { onLeadMinChange(mins) },
                                    label = {
                                        Text(
                                            text = if (mins == 0) {
                                                stringResource(id = R.string.settings_lead_option_zero)
                                            } else {
                                                stringResource(id = R.string.settings_lead_option_min, mins)
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }

            item(key = "reliability") {
                SectionHeading(stringResource(id = R.string.settings_reliable_heading))
                Spacer(modifier = Modifier.height(6.dp))
                HabitOSCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReliabilityRow(
                            label = stringResource(id = R.string.settings_notif_status),
                            isReady = state.reliability.notificationsEnabled,
                            onFix = onOpenNotifSettings,
                        )
                        ReliabilityRow(
                            label = stringResource(id = R.string.settings_exact_alarm_status),
                            isReady = state.reliability.exactAlarmsAllowed,
                            onFix = onOpenExactAlarmSettings,
                        )
                        ReliabilityRow(
                            label = stringResource(id = R.string.settings_battery_status),
                            isReady = state.reliability.ignoringBatteryOptimizations,
                            onFix = onOpenBatterySettings,
                        )
                        Text(
                            text = stringResource(id = R.string.settings_autostart_tip),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item(key = "backup") {
                SectionHeading(stringResource(id = R.string.settings_backup_heading))
                Spacer(modifier = Modifier.height(6.dp))
                HabitOSCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(id = R.string.settings_backup_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = onExportClick,
                                enabled = !state.isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                            ) {
                                Text(stringResource(id = R.string.settings_export_button))
                            }
                            OutlinedButton(
                                onClick = onImportClick,
                                enabled = !state.isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                            ) {
                                Text(stringResource(id = R.string.settings_import_button))
                            }
                        }
                    }
                }
            }

            item(key = "about") {
                SectionHeading(stringResource(id = R.string.settings_about_heading))
                Spacer(modifier = Modifier.height(6.dp))
                HabitOSCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(id = R.string.settings_version_label, state.versionName),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = stringResource(id = R.string.settings_privacy_note),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SectionHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun ReliabilityRow(
    label: String,
    isReady: Boolean,
    onFix: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        if (isReady) {
            Text(
                text = stringResource(id = R.string.settings_status_ok),
                style = MaterialTheme.typography.labelLarge,
                color = HabitOSTheme.colors.success,
            )
        } else {
            TextButton(
                onClick = onFix,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(text = stringResource(id = R.string.settings_status_fix))
            }
        }
    }
}

private fun accentLabelRes(preset: AccentPreset): Int = when (preset) {
    AccentPreset.INDIGO -> R.string.settings_accent_indigo
    AccentPreset.TEAL -> R.string.settings_accent_teal
    AccentPreset.ROSE -> R.string.settings_accent_rose
    AccentPreset.AMBER -> R.string.settings_accent_amber
    AccentPreset.SAGE -> R.string.settings_accent_sage
    AccentPreset.SLATE -> R.string.settings_accent_slate
}

private fun readReliabilityStatus(context: Context): ReliabilityStatus {
    val notifEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
    val exactAlarms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        am?.canScheduleExactAlarms() == true
    } else {
        true
    }
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val batteryOk = pm?.isIgnoringBatteryOptimizations(context.packageName) == true
    return ReliabilityStatus(
        notificationsEnabled = notifEnabled,
        exactAlarmsAllowed = exactAlarms,
        ignoringBatteryOptimizations = batteryOk,
    )
}

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    }
    runCatching { context.startActivity(intent) }
}

private fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        runCatching { context.startActivity(intent) }
    }
}

private fun openBatterySettings(context: Context) {
    val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
    runCatching { context.startActivity(intent) }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    HabitOSTheme {
        SettingsScreen(
            state = SettingsUiState(
                reliability = ReliabilityStatus(
                    notificationsEnabled = true,
                    exactAlarmsAllowed = false,
                    ignoringBatteryOptimizations = false,
                ),
            ),
            onNavigateBack = {},
            onThemeChange = {},
            onAccentChange = {},
            onBufferChange = {},
            onLeadMinChange = {},
            onOpenNotifSettings = {},
            onOpenExactAlarmSettings = {},
            onOpenBatterySettings = {},
            onExportClick = {},
            onImportClick = {},
            onClearSnackbar = {},
        )
    }
}