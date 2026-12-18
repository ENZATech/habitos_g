package com.enzatech.habitos.ui.plan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.enzatech.habitos.R
import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.di.AppContainer
import com.enzatech.habitos.ui.components.AreaChip
import com.enzatech.habitos.ui.components.DayTimeline
import com.enzatech.habitos.ui.components.HabitOSCard
import com.enzatech.habitos.ui.components.TimelineTaskBlock
import com.enzatech.habitos.ui.editor.TaskEditorDraft
import com.enzatech.habitos.ui.editor.TaskEditorSheet
import com.enzatech.habitos.ui.editor.parseHexColor
import com.enzatech.habitos.ui.theme.AreaPalette
import com.enzatech.habitos.ui.theme.HabitOSTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

@Composable
fun PlanRoute(container: AppContainer) {
    val vm: PlanViewModel = viewModel(
        factory = PlanViewModel.factory(
            taskRepository = container.taskRepository,
            areaRepository = container.areaRepository,
            settingsStore = container.settingsStore,
        ),
    )
    val uiState by vm.uiState.collectAsStateWithLifecycle()

    PlanScreen(
        uiState = uiState,
        onSelectDate = vm::selectDate,
        onPreviousWeek = { vm.shiftWeek(-1L) },
        onNextWeek = { vm.shiftWeek(1L) },
        onScheduleClick = vm::openNewTaskForSelectedDay,
        onTaskClick = vm::openEditor,
        onBlockLongPress = vm::openBlockMenu,
        onDismissBlockMenu = vm::closeBlockMenu,
        onMoveToTomorrow = vm::moveToTomorrow,
        onMoveToNextFreeSlot = vm::moveToNextFreeSlot,
        onCloseEditor = vm::closeEditor,
        onSaveEditor = vm::saveEditor,
        onClearSnackbar = vm::clearSnackbar,
    )
}

@Composable
fun PlanScreen(
    uiState: PlanUiState,
    onSelectDate: (LocalDate) -> Unit,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onScheduleClick: () -> Unit,
    onTaskClick: (TaskEntity) -> Unit,
    onBlockLongPress: (TaskEntity) -> Unit,
    onDismissBlockMenu: () -> Unit,
    onMoveToTomorrow: (TaskEntity) -> Unit,
    onMoveToNextFreeSlot: (TaskEntity) -> Unit,
    onCloseEditor: () -> Unit,
    onSaveEditor: (TaskEditorDraft) -> Unit,
    onClearSnackbar: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarMessage = uiState.snackbarEvent?.let { event ->
        if (event.formatArg != null) {
            stringResource(id = event.messageRes, event.formatArg)
        } else {
            stringResource(id = event.messageRes)
        }
    }

    LaunchedEffect(snackbarMessage) {
        if (snackbarMessage != null) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(snackbarMessage)
            onClearSnackbar()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            WeekStrip(
                selectedDate = uiState.selectedDate,
                weekDays = uiState.weekDays,
                onSelectDate = onSelectDate,
                onPreviousWeek = onPreviousWeek,
                onNextWeek = onNextWeek,
            )

            if (uiState.unscheduledTasks.isNotEmpty()) {
                UnscheduledRow(
                    tasks = uiState.unscheduledTasks,
                    onTaskClick = onTaskClick,
                )
            }

            DayTimeline(
                blocks = uiState.scheduledBlocks,
                showNowLine = uiState.isSelectedToday,
                onBlockClick = onTaskClick,
                onBlockLongPress = onBlockLongPress,
                modifier = Modifier.weight(1f),
            )
        }

        ExtendedFloatingActionButton(
            onClick = onScheduleClick,
            icon = { Icon(imageVector = Icons.Outlined.Add, contentDescription = null) },
            text = { Text(text = stringResource(id = R.string.plan_schedule_fab)) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 80.dp, start = 16.dp, end = 16.dp),
        )
    }

    uiState.menuTask?.let { task ->
        BlockActionDialog(
            task = task,
            onMoveToTomorrow = { onMoveToTomorrow(task) },
            onMoveToNextFreeSlot = { onMoveToNextFreeSlot(task) },
            onDismiss = onDismissBlockMenu,
        )
    }

    uiState.editingDraft?.let { draft ->
        TaskEditorSheet(
            initialDraft = draft,
            areas = uiState.areas,
            bufferMultiplier = uiState.bufferMultiplier,
            onDismiss = onCloseEditor,
            onSave = onSaveEditor,
        )
    }
}

@Composable
private fun UnscheduledRow(
    tasks: List<TimelineTaskBlock>,
    onTaskClick: (TaskEntity) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(id = R.string.plan_unscheduled_header, tasks.size),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 8.dp),
        ) {
            items(items = tasks, key = { it.task.id }) { item ->
                HabitOSCard(
                    onClick = { onTaskClick(item.task) },
                    contentPadding = 12.dp,
                    modifier = Modifier.fillMaxWidth(0.7f),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = item.task.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        item.area?.let { area ->
                            val tokens = AreaPalette.fromHex(area.colorHex)
                            AreaChip(
                                label = area.name,
                                accentColor = tokens?.accent ?: parseHexColor(area.colorHex),
                                lightFillOverride = tokens?.lightFill,
                                lightTextOverride = tokens?.lightText,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BlockActionDialog(
    task: TaskEntity,
    onMoveToTomorrow: () -> Unit,
    onMoveToNextFreeSlot: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = task.title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = onMoveToTomorrow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Text(text = stringResource(id = R.string.plan_menu_move_tomorrow))
                }
                TextButton(
                    onClick = onMoveToNextFreeSlot,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Text(text = stringResource(id = R.string.plan_menu_move_next_slot))
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.editor_cancel))
            }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun PlanScreenPreview() {
    HabitOSTheme {
        val today = LocalDate.now()
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        PlanScreen(
            uiState = PlanUiState(
                selectedDate = today,
                weekStart = monday,
                weekDays = (0..6).map { offset ->
                    val d = monday.plusDays(offset.toLong())
                    WeekDayItem(d, isSelected = d == today, isToday = d == today, hasTasks = offset % 2 == 0)
                },
            ),
            onSelectDate = {},
            onPreviousWeek = {},
            onNextWeek = {},
            onScheduleClick = {},
            onTaskClick = {},
            onBlockLongPress = {},
            onDismissBlockMenu = {},
            onMoveToTomorrow = {},
            onMoveToNextFreeSlot = {},
            onCloseEditor = {},
            onSaveEditor = {},
            onClearSnackbar = {},
        )
    }
}