package com.enzatech.habitos.ui.editor

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.enzatech.habitos.R
import com.enzatech.habitos.data.db.LifeAreaEntity
import com.enzatech.habitos.ui.components.AreaChip
import com.enzatech.habitos.ui.components.BigButton
import com.enzatech.habitos.ui.theme.AreaPalette
import com.enzatech.habitos.ui.theme.HabitOSTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorSheet(
    initialDraft: TaskEditorDraft,
    areas: List<LifeAreaEntity>,
    bufferMultiplier: Float,
    onDismiss: () -> Unit,
    onSave: (TaskEditorDraft) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        TaskEditorContent(
            initialDraft = initialDraft,
            areas = areas,
            bufferMultiplier = bufferMultiplier,
            onSave = onSave,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskEditorContent(
    initialDraft: TaskEditorDraft,
    areas: List<LifeAreaEntity>,
    bufferMultiplier: Float,
    onSave: (TaskEditorDraft) -> Unit,
) {
    val context = LocalContext.current
    var draft by remember(initialDraft.id) { mutableStateOf(initialDraft) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showNotifRationale by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        onSave(draft)
    }

    fun handleSaveClick() {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            draft.reminderEnabled &&
            draft.scheduledEpochDay != null &&
            draft.startMinute != null &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED

        if (needsPermission) {
            showNotifRationale = true
        } else {
            onSave(draft)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(
                    id = if (draft.id == 0L) R.string.editor_title_new else R.string.editor_title_edit,
                ),
                style = MaterialTheme.typography.titleLarge,
            )
            IconButton(
                onClick = { draft = draft.copy(isBig3 = !draft.isBig3) },
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
            ) {
                Icon(
                    imageVector = if (draft.isBig3) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = stringResource(id = R.string.editor_big3_cd),
                    tint = if (draft.isBig3) {
                        HabitOSTheme.colors.warning
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }

        OutlinedTextField(
            value = draft.title,
            onValueChange = { draft = draft.copy(title = it) },
            label = { Text(text = stringResource(id = R.string.editor_field_title)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = draft.notes,
            onValueChange = { draft = draft.copy(notes = it) },
            label = { Text(text = stringResource(id = R.string.editor_field_notes)) },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )

        if (areas.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(id = R.string.editor_section_area),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    areas.forEach { area ->
                        val tokens = AreaPalette.fromHex(area.colorHex)
                        AreaChip(
                            label = area.name,
                            accentColor = tokens?.accent ?: parseHexColor(area.colorHex),
                            lightFillOverride = tokens?.lightFill,
                            lightTextOverride = tokens?.lightText,
                            selected = draft.areaId == area.id,
                            onClick = {
                                val nextId = if (draft.areaId == area.id) null else area.id
                                draft = draft.copy(areaId = nextId)
                            },
                        )
                    }
                }
            }
        }

        ScheduleRow(
            scheduledEpochDay = draft.scheduledEpochDay,
            startMinute = draft.startMinute,
            onPickDate = { showDatePicker = true },
            onClearDate = { draft = draft.copy(scheduledEpochDay = null, startMinute = null) },
            onPickTime = { showTimePicker = true },
            onClearTime = { draft = draft.copy(startMinute = null) },
        )

        DurationAndEstimateSection(
            durationMin = draft.durationMin,
            estimateText = draft.estimateMinText,
            bufferMultiplier = bufferMultiplier,
            onDurationChange = { draft = draft.copy(durationMin = it) },
            onEstimateChange = { draft = draft.copy(estimateMinText = it) },
        )

        SubtasksEditorSection(
            subtasks = draft.subtasks,
            onToggleSubtask = { idx ->
                val updated = draft.subtasks.mapIndexed { i, s ->
                    if (i == idx) s.copy(isDone = !s.isDone) else s
                }
                draft = draft.copy(subtasks = updated)
            },
            onRemoveSubtask = { idx ->
                draft = draft.copy(subtasks = draft.subtasks.filterIndexed { i, _ -> i != idx })
            },
            onAddSubtask = { title ->
                draft = draft.copy(subtasks = draft.subtasks + EditableSubtask(title = title))
            },
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(id = R.string.editor_reminder_label),
                style = MaterialTheme.typography.bodyLarge,
            )
            Switch(
                checked = draft.reminderEnabled,
                onCheckedChange = { draft = draft.copy(reminderEnabled = it) },
            )
        }

        BigButton(
            text = stringResource(id = R.string.editor_save),
            enabled = draft.title.isNotBlank(),
            onClick = { handleSaveClick() },
        )
        Spacer(modifier = Modifier.height(8.dp))
    }

    if (showDatePicker) {
        TaskDatePickerDialog(
            initialEpochDay = draft.scheduledEpochDay,
            onConfirm = { day ->
                draft = draft.copy(scheduledEpochDay = day)
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }

    if (showTimePicker) {
        TaskTimePickerDialog(
            initialMinuteOfDay = draft.startMinute,
            onConfirm = { min ->
                draft = draft.copy(startMinute = min)
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false },
        )
    }

    if (showNotifRationale) {
        AlertDialog(
            onDismissRequest = {
                showNotifRationale = false
                onSave(draft)
            },
            title = { Text(text = stringResource(id = R.string.notif_permission_title)) },
            text = { Text(text = stringResource(id = R.string.notif_permission_rationale)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showNotifRationale = false
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onSave(draft)
                        }
                    },
                ) {
                    Text(text = stringResource(id = R.string.notif_permission_allow))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showNotifRationale = false
                        onSave(draft)
                    },
                ) {
                    Text(text = stringResource(id = R.string.notif_permission_not_now))
                }
            },
        )
    }
}

@Composable
private fun ScheduleRow(
    scheduledEpochDay: Long?,
    startMinute: Int?,
    onPickDate: () -> Unit,
    onClearDate: () -> Unit,
    onPickTime: () -> Unit,
    onClearTime: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(id = R.string.editor_section_schedule),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onPickDate,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Icon(imageVector = Icons.Outlined.CalendarToday, contentDescription = null)
                Text(
                    text = "  " + (scheduledEpochDay?.let(::formatEpochDay)
                        ?: stringResource(id = R.string.editor_pick_date)),
                )
            }
            if (scheduledEpochDay != null) {
                TextButton(onClick = onClearDate, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(text = stringResource(id = R.string.editor_clear))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onPickTime,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Icon(imageVector = Icons.Outlined.Schedule, contentDescription = null)
                Text(
                    text = "  " + (startMinute?.let(::formatMinuteOfDay)
                        ?: stringResource(id = R.string.editor_pick_time)),
                )
            }
            if (startMinute != null) {
                TextButton(onClick = onClearTime, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(text = stringResource(id = R.string.editor_clear))
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TaskEditorContentPreview() {
    HabitOSTheme {
        TaskEditorContent(
            initialDraft = TaskEditorDraft(title = "Read 1 chapter", estimateMinText = "15"),
            areas = listOf(LifeAreaEntity(1L, "Study", "#7C9BE8", "book", 0)),
            bufferMultiplier = 1.5f,
            onSave = {},
        )
    }
}