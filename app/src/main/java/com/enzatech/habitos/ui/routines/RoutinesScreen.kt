package com.enzatech.habitos.ui.routines

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.enzatech.habitos.R
import com.enzatech.habitos.data.db.RoutineWithSteps
import com.enzatech.habitos.di.AppContainer
import com.enzatech.habitos.ui.components.AreaChip
import com.enzatech.habitos.ui.components.BigButton
import com.enzatech.habitos.ui.components.HabitOSCard
import com.enzatech.habitos.ui.editor.formatMinuteOfDay
import com.enzatech.habitos.ui.editor.parseHexColor
import com.enzatech.habitos.ui.theme.AreaPalette
import com.enzatech.habitos.ui.theme.HabitOSTheme

@Composable
fun RoutinesRoute(
    container: AppContainer,
    onRunRoutine: (Long) -> Unit,
) {
    val vm: RoutinesViewModel = viewModel(
        factory = RoutinesViewModel.factory(
            routineRepository = container.routineRepository,
            areaRepository = container.areaRepository,
        ),
    )
    val uiState by vm.uiState.collectAsStateWithLifecycle()

    RoutinesScreen(
        uiState = uiState,
        onNewRoutine = vm::openNewRoutine,
        onEditRoutine = vm::openEditRoutine,
        onRunRoutine = onRunRoutine,
        onAddMorningTemplate = vm::addMorningTemplate,
        onAddNightTemplate = vm::addNightTemplate,
        onCloseEditor = vm::closeEditor,
        onSaveRoutine = vm::saveRoutine,
        onDeleteRoutine = vm::deleteRoutine,
    )
}

@Composable
fun RoutinesScreen(
    uiState: RoutinesUiState,
    onNewRoutine: () -> Unit,
    onEditRoutine: (RoutineWithSteps) -> Unit,
    onRunRoutine: (Long) -> Unit,
    onAddMorningTemplate: () -> Unit,
    onAddNightTemplate: () -> Unit,
    onCloseEditor: () -> Unit,
    onSaveRoutine: (RoutineEditorDraft) -> Unit,
    onDeleteRoutine: (Long) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(id = R.string.nav_routines),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )

        if (uiState.routines.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Repeat,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.heightIn(min = 48.dp),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(id = R.string.routines_empty_title),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(id = R.string.routines_empty_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(20.dp))
                OutlinedButton(
                    onClick = onAddMorningTemplate,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                ) {
                    Text(text = stringResource(id = R.string.routines_template_morning))
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onAddNightTemplate,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                ) {
                    Text(text = stringResource(id = R.string.routines_template_night))
                }
                Spacer(modifier = Modifier.height(16.dp))
                BigButton(
                    text = stringResource(id = R.string.routines_new_button),
                    onClick = onNewRoutine,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                items(items = uiState.routines, key = { it.routineWithSteps.routine.id }) { item ->
                    RoutineCard(
                        item = item,
                        onEdit = { onEditRoutine(item.routineWithSteps) },
                        onRun = { onRunRoutine(item.routineWithSteps.routine.id) },
                    )
                }
            }
            BigButton(
                text = stringResource(id = R.string.routines_new_button),
                onClick = onNewRoutine,
            )
        }
    }

    uiState.editingDraft?.let { draft ->
        RoutineEditorSheet(
            initialDraft = draft,
            areas = uiState.areas,
            onDismiss = onCloseEditor,
            onSave = onSaveRoutine,
            onDelete = onDeleteRoutine,
        )
    }
}

@Composable
private fun RoutineCard(
    item: RoutineListItem,
    onEdit: () -> Unit,
    onRun: () -> Unit,
) {
    val routine = item.routineWithSteps.routine
    HabitOSCard(onClick = onEdit) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = routine.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item.area?.let { area ->
                        val tokens = AreaPalette.fromHex(area.colorHex)
                        AreaChip(
                            label = area.name,
                            accentColor = tokens?.accent ?: parseHexColor(area.colorHex),
                            lightFillOverride = tokens?.lightFill,
                            lightTextOverride = tokens?.lightText,
                        )
                    }
                    Text(
                        text = formatDaysMask(routine.daysMask),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val summary = stringResource(
                    id = R.string.today_routine_steps_summary,
                    item.routineWithSteps.steps.size,
                    item.totalMinutes,
                )
                val timePrefix = routine.startMinute?.let { "${formatMinuteOfDay(it)} · " }.orEmpty()
                Text(
                    text = timePrefix + summary,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FilledTonalButton(
                onClick = onRun,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(text = stringResource(id = R.string.today_run_button))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RoutinesScreenEmptyPreview() {
    HabitOSTheme {
        RoutinesScreen(
            uiState = RoutinesUiState(),
            onNewRoutine = {},
            onEditRoutine = {},
            onRunRoutine = {},
            onAddMorningTemplate = {},
            onAddNightTemplate = {},
            onCloseEditor = {},
            onSaveRoutine = {},
            onDeleteRoutine = {},
        )
    }
}