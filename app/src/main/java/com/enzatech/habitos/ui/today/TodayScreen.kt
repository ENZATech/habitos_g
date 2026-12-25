package com.enzatech.habitos.ui.today

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import com.enzatech.habitos.data.db.LifeAreaEntity
import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.data.db.TaskStatus
import com.enzatech.habitos.di.AppContainer
import com.enzatech.habitos.ui.components.AreaChip
import com.enzatech.habitos.ui.components.ConfettiOverlay
import com.enzatech.habitos.ui.components.DayTimeline
import com.enzatech.habitos.ui.components.EmptyState
import com.enzatech.habitos.ui.components.HabitOSCard
import com.enzatech.habitos.ui.components.TimelineTaskBlock
import com.enzatech.habitos.ui.editor.TaskEditorDraft
import com.enzatech.habitos.ui.editor.TaskEditorSheet
import com.enzatech.habitos.ui.editor.parseHexColor
import com.enzatech.habitos.ui.recovery.BadDayConfirmSheet
import com.enzatech.habitos.ui.recovery.KeepsMovingSheet
import com.enzatech.habitos.ui.theme.AreaPalette
import com.enzatech.habitos.ui.theme.HabitOSTheme

@Composable
fun TodayRoute(
    container: AppContainer,
    onOpenInbox: () -> Unit,
    onStartFocus: (Long) -> Unit,
    onRunRoutine: (Long) -> Unit,
    onOpenWeeklyReset: () -> Unit,
) {
    val vm: TodayViewModel = viewModel(
        factory = TodayViewModel.factory(
            taskRepository = container.taskRepository,
            areaRepository = container.areaRepository,
            routineRepository = container.routineRepository,
            settingsStore = container.settingsStore,
            statsStore = container.statsStore,
        ),
    )
    val uiState by vm.uiState.collectAsStateWithLifecycle()

    TodayScreen(
        uiState = uiState,
        onToggleViewMode = vm::toggleViewMode,
        onToggleLaterExpanded = vm::toggleLaterExpanded,
        onToggleDone = vm::toggleTaskDone,
        onToggleBig3 = vm::toggleBig3,
        onOpenEditor = vm::openEditor,
        onCloseEditor = vm::closeEditor,
        onSaveEditor = vm::saveEditor,
        onStartFocus = onStartFocus,
        onRunRoutine = onRunRoutine,
        onOpenInbox = onOpenInbox,
        onClearSnackbar = vm::clearSnackbarMessage,
        onConfettiFinished = vm::clearConfetti,
        onRoughDayClick = vm::openBadDaySheet,
        onDismissBadDaySheet = vm::closeBadDaySheet,
        onConfirmBadDay = vm::activateBadDay,
        onClearBadDay = vm::clearBadDay,
        onKeepsMovingClick = vm::openKeepsMoving,
        onDismissKeepsMoving = vm::closeKeepsMoving,
        onMakeKeepsMovingSmaller = vm::makeKeepsMovingSmaller,
        onDropTask = vm::dropTask,
        onOpenWeeklyReset = onOpenWeeklyReset,
    )
}

@Composable
fun TodayScreen(
    uiState: TodayUiState,
    onToggleViewMode: () -> Unit,
    onToggleLaterExpanded: () -> Unit,
    onToggleDone: (TaskEntity) -> Unit,
    onToggleBig3: (TaskEntity) -> Unit,
    onOpenEditor: (TaskEntity) -> Unit,
    onCloseEditor: () -> Unit,
    onSaveEditor: (TaskEditorDraft) -> Unit,
    onStartFocus: (Long) -> Unit,
    onRunRoutine: (Long) -> Unit,
    onOpenInbox: () -> Unit,
    onClearSnackbar: () -> Unit,
    onConfettiFinished: () -> Unit,
    onRoughDayClick: () -> Unit = {},
    onDismissBadDaySheet: () -> Unit = {},
    onConfirmBadDay: () -> Unit = {},
    onClearBadDay: () -> Unit = {},
    onKeepsMovingClick: (TaskEntity) -> Unit = {},
    onDismissKeepsMoving: () -> Unit = {},
    onMakeKeepsMovingSmaller: (TaskEntity) -> Unit = {},
    onDropTask: (TaskEntity) -> Unit = {},
    onOpenWeeklyReset: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarText = uiState.snackbarMessageRes?.let { stringResource(id = it) }

    LaunchedEffect(snackbarText) {
        if (snackbarText != null) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(snackbarText)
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
            TodayHeader(
                date = uiState.date,
                doneCount = uiState.doneCount,
                totalCount = uiState.totalCount,
                progress = uiState.progress,
                viewMode = uiState.viewMode,
                isBadDay = uiState.isBadDay,
                onToggleViewMode = onToggleViewMode,
                onRoughDayClick = onRoughDayClick,
                onClearBadDay = onClearBadDay,
                onOpenWeeklyReset = onOpenWeeklyReset,
            )

            if (uiState.allTasks.isEmpty() && uiState.routinesToday.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        icon = Icons.Outlined.WbSunny,
                        headline = stringResource(id = R.string.today_empty_title),
                        description = stringResource(id = R.string.today_empty_body),
                        actionLabel = stringResource(id = R.string.today_empty_action),
                        onActionClick = onOpenInbox,
                    )
                }
            } else if (uiState.viewMode == TodayViewMode.TIMELINE) {
                DayTimeline(
                    blocks = uiState.allTasks.map { TimelineTaskBlock(it.task, it.area) },
                    showNowLine = true,
                    onBlockClick = onOpenEditor,
                    modifier = Modifier.weight(1f),
                )
            } else {
                TodayListContent(
                    uiState = uiState,
                    onToggleLaterExpanded = onToggleLaterExpanded,
                    onToggleDone = onToggleDone,
                    onToggleBig3 = onToggleBig3,
                    onOpenEditor = onOpenEditor,
                    onStartFocus = onStartFocus,
                    onRunRoutine = onRunRoutine,
                    onKeepsMovingClick = onKeepsMovingClick,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        ConfettiOverlay(
            triggerKey = uiState.confettiTrigger,
            onFinished = onConfettiFinished,
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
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

    if (uiState.showBadDaySheet) {
        BadDayConfirmSheet(
            onConfirm = onConfirmBadDay,
            onDismiss = onDismissBadDaySheet,
        )
    }

    uiState.keepsMovingTask?.let { task ->
        KeepsMovingSheet(
            task = task,
            onMakeSmaller = { onMakeKeepsMovingSmaller(task) },
            onPickTime = { onOpenEditor(task) },
            onDrop = { onDropTask(task) },
            onDismiss = onDismissKeepsMoving,
        )
    }
}

@Composable
private fun TodayListContent(
    uiState: TodayUiState,
    onToggleLaterExpanded: () -> Unit,
    onToggleDone: (TaskEntity) -> Unit,
    onToggleBig3: (TaskEntity) -> Unit,
    onOpenEditor: (TaskEntity) -> Unit,
    onStartFocus: (Long) -> Unit,
    onRunRoutine: (Long) -> Unit,
    onKeepsMovingClick: (TaskEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val allTasksDone = uiState.totalCount > 0 && uiState.doneCount == uiState.totalCount

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        if (allTasksDone) {
            item(key = "all_done_banner") {
                HabitOSCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = HabitOSTheme.colors.success,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(id = R.string.today_all_done_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(id = R.string.today_all_done_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        if (uiState.big3Tasks.isNotEmpty()) {
            item(key = "header_big3") {
                SectionLabel(text = stringResource(id = R.string.today_section_big3))
            }
            items(items = uiState.big3Tasks, key = { "big3_${it.task.id}" }) { item ->
                TodayTaskCard(
                    item = item,
                    showStartButton = true,
                    onToggleDone = { onToggleDone(item.task) },
                    onToggleBig3 = { onToggleBig3(item.task) },
                    onTap = { onOpenEditor(item.task) },
                    onStartFocus = { onStartFocus(item.task.id) },
                    onKeepsMovingClick = { onKeepsMovingClick(item.task) },
                )
            }
        }

        uiState.nowNextLater.now?.let { nowItem ->
            item(key = "header_now") {
                SectionLabel(text = stringResource(id = R.string.today_section_now))
            }
            item(key = "now_${nowItem.task.id}") {
                TodayTaskCard(
                    item = nowItem,
                    showStartButton = true,
                    onToggleDone = { onToggleDone(nowItem.task) },
                    onToggleBig3 = { onToggleBig3(nowItem.task) },
                    onTap = { onOpenEditor(nowItem.task) },
                    onStartFocus = { onStartFocus(nowItem.task.id) },
                    onKeepsMovingClick = { onKeepsMovingClick(nowItem.task) },
                )
            }
        }

        uiState.nowNextLater.next?.let { nextItem ->
            item(key = "header_next") {
                SectionLabel(text = stringResource(id = R.string.today_section_next))
            }
            item(key = "next_${nextItem.task.id}") {
                TodayTaskCard(
                    item = nextItem,
                    showStartButton = false,
                    onToggleDone = { onToggleDone(nextItem.task) },
                    onToggleBig3 = { onToggleBig3(nextItem.task) },
                    onTap = { onOpenEditor(nextItem.task) },
                    onStartFocus = { onStartFocus(nextItem.task.id) },
                    onKeepsMovingClick = { onKeepsMovingClick(nextItem.task) },
                )
            }
        }

        val later = uiState.nowNextLater.later
        if (later.isNotEmpty()) {
            item(key = "header_later") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(onClick = onToggleLaterExpanded),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SectionLabel(text = stringResource(id = R.string.today_section_later, later.size))
                    Icon(
                        imageVector = if (uiState.laterExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = stringResource(
                            id = if (uiState.laterExpanded) R.string.today_collapse_later_cd else R.string.today_expand_later_cd,
                        ),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (uiState.laterExpanded) {
                items(items = later, key = { "later_${it.task.id}" }) { item ->
                    TodayTaskCard(
                        item = item,
                        showStartButton = false,
                        onToggleDone = { onToggleDone(item.task) },
                        onToggleBig3 = { onToggleBig3(item.task) },
                        onTap = { onOpenEditor(item.task) },
                        onStartFocus = { onStartFocus(item.task.id) },
                        onKeepsMovingClick = { onKeepsMovingClick(item.task) },
                    )
                }
            }
        }

        if (uiState.routinesToday.isNotEmpty()) {
            item(key = "header_routines") {
                SectionLabel(text = stringResource(id = R.string.today_section_routines))
            }
            items(items = uiState.routinesToday, key = { "routine_${it.routineWithSteps.routine.id}" }) { r ->
                TodayRoutineCard(item = r, onRun = { onRunRoutine(r.routineWithSteps.routine.id) })
            }
        }
    }
}

@Composable
private fun TodayRoutineCard(
    item: TodayRoutineItem,
    onRun: () -> Unit,
) {
    HabitOSCard {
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
                    text = item.routineWithSteps.routine.name,
                    style = MaterialTheme.typography.bodyLarge,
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
                        text = stringResource(
                            id = R.string.today_routine_steps_summary,
                            item.routineWithSteps.steps.size,
                            item.totalMinutes,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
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

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Preview(showBackground = true)
@Composable
private fun TodayScreenPreview() {
    HabitOSTheme {
        val study = LifeAreaEntity(1L, "Study", "#7C9BE8", "book", 0)
        val task = TaskEntity(id = 1L, title = "Revise Unit 2 notes", areaId = 1L, status = TaskStatus.PLANNED, isBig3 = true, durationMin = 25)
        val item = TodayTaskItem(task = task, area = study)
        TodayScreen(
            uiState = TodayUiState(
                allTasks = listOf(item),
                big3Tasks = listOf(item),
                nowNextLater = NowNextLater(now = item),
            ),
            onToggleViewMode = {},
            onToggleLaterExpanded = {},
            onToggleDone = {},
            onToggleBig3 = {},
            onOpenEditor = {},
            onCloseEditor = {},
            onSaveEditor = {},
            onStartFocus = {},
            onRunRoutine = {},
            onOpenInbox = {},
            onClearSnackbar = {},
            onConfettiFinished = {},
        )
    }
}