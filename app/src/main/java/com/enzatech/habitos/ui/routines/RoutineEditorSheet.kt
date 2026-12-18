package com.enzatech.habitos.ui.routines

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.enzatech.habitos.R
import com.enzatech.habitos.data.db.LifeAreaEntity
import com.enzatech.habitos.ui.components.AreaChip
import com.enzatech.habitos.ui.components.BigButton
import com.enzatech.habitos.ui.editor.TaskTimePickerDialog
import com.enzatech.habitos.ui.editor.formatMinuteOfDay
import com.enzatech.habitos.ui.editor.parseHexColor
import com.enzatech.habitos.ui.theme.AreaPalette

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RoutineEditorSheet(
    initialDraft: RoutineEditorDraft,
    areas: List<LifeAreaEntity>,
    onDismiss: () -> Unit,
    onSave: (RoutineEditorDraft) -> Unit,
    onDelete: (Long) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(initialDraft.id) { mutableStateOf(initialDraft) }
    var showTimePicker by remember { mutableStateOf(false) }
    var newStepTitle by remember { mutableStateOf("") }
    var newStepMin by remember { mutableStateOf("5") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(
                    id = if (draft.id == 0L) R.string.routine_editor_new else R.string.routine_editor_edit,
                ),
                style = MaterialTheme.typography.titleLarge,
            )

            OutlinedTextField(
                value = draft.name,
                onValueChange = { draft = draft.copy(name = it) },
                label = { Text(text = stringResource(id = R.string.routine_editor_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            if (areas.isNotEmpty()) {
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
                                draft = draft.copy(areaId = if (draft.areaId == area.id) null else area.id)
                            },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(id = R.string.routine_editor_days),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WEEKDAY_LETTERS.forEachIndexed { idx, letter ->
                        val bit = 1 shl idx
                        val selected = (draft.daysMask and bit) != 0
                        FilterChip(
                            selected = selected,
                            onClick = { draft = draft.copy(daysMask = draft.daysMask xor bit) },
                            label = { Text(text = letter) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showTimePicker = true },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Icon(imageVector = Icons.Outlined.Schedule, contentDescription = null)
                    Text(
                        text = "  " + (draft.startMinute?.let(::formatMinuteOfDay)
                            ?: stringResource(id = R.string.editor_pick_time)),
                    )
                }
                if (draft.startMinute != null) {
                    TextButton(
                        onClick = { draft = draft.copy(startMinute = null) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(text = stringResource(id = R.string.editor_clear))
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(id = R.string.routine_editor_essential),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Switch(
                    checked = draft.isEssential,
                    onCheckedChange = { draft = draft.copy(isEssential = it) },
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(id = R.string.routine_editor_steps),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                draft.steps.forEachIndexed { idx, step ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${step.title} (${step.durationMin}m)",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                if (idx > 0) {
                                    val list = draft.steps.toMutableList()
                                    val item = list.removeAt(idx)
                                    list.add(idx - 1, item)
                                    draft = draft.copy(steps = list)
                                }
                            },
                            enabled = idx > 0,
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ArrowUpward,
                                contentDescription = stringResource(id = R.string.routine_editor_move_up_cd),
                            )
                        }
                        IconButton(
                            onClick = {
                                if (idx < draft.steps.lastIndex) {
                                    val list = draft.steps.toMutableList()
                                    val item = list.removeAt(idx)
                                    list.add(idx + 1, item)
                                    draft = draft.copy(steps = list)
                                }
                            },
                            enabled = idx < draft.steps.lastIndex,
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ArrowDownward,
                                contentDescription = stringResource(id = R.string.routine_editor_move_down_cd),
                            )
                        }
                        IconButton(
                            onClick = {
                                draft = draft.copy(steps = draft.steps.filterIndexed { i, _ -> i != idx })
                            },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(id = R.string.editor_subtask_remove_cd),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = newStepTitle,
                        onValueChange = { newStepTitle = it },
                        placeholder = { Text(text = stringResource(id = R.string.routine_editor_step_hint)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = newStepMin,
                        onValueChange = { input -> newStepMin = input.filter { it.isDigit() }.take(3) },
                        label = { Text(text = stringResource(id = R.string.routine_editor_step_min)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(72.dp),
                    )
                    IconButton(
                        onClick = {
                            val title = newStepTitle.trim()
                            if (title.isNotEmpty()) {
                                val min = (newStepMin.toIntOrNull() ?: 5).coerceAtLeast(1)
                                draft = draft.copy(steps = draft.steps + EditableRoutineStep(title, min))
                                newStepTitle = ""
                                newStepMin = "5"
                            }
                        },
                        enabled = newStepTitle.isNotBlank(),
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = stringResource(id = R.string.editor_subtask_add_cd),
                        )
                    }
                }
            }

            BigButton(
                text = stringResource(id = R.string.editor_save),
                enabled = draft.name.isNotBlank() && draft.steps.isNotEmpty(),
                onClick = { onSave(draft) },
            )

            if (draft.id != 0L) {
                TextButton(
                    onClick = { onDelete(draft.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Text(text = stringResource(id = R.string.routine_editor_delete))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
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
}