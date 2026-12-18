package com.enzatech.habitos.ui.focus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.enzatech.habitos.R
import com.enzatech.habitos.di.AppContainer
import com.enzatech.habitos.ui.components.BigButton
import com.enzatech.habitos.ui.components.FocusRing
import com.enzatech.habitos.ui.theme.HabitOSTheme

@Composable
fun FocusRoute(
    taskId: Long,
    container: AppContainer,
    onExit: () -> Unit,
) {
    val vm: FocusViewModel = viewModel(
        key = "focus_$taskId",
        factory = FocusViewModel.factory(
            taskId = taskId,
            taskRepository = container.taskRepository,
            focusRepository = container.focusRepository,
            reminderScheduler = container.reminderScheduler,
        ),
    )
    val uiState by vm.uiState.collectAsStateWithLifecycle()

    FocusScreen(
        uiState = uiState,
        onBack = onExit,
        onTogglePauseResume = vm::togglePauseResume,
        onAddFiveMinutes = vm::addFiveMinutes,
        onDone = vm::markDone,
        onOpenMakeItSmaller = vm::openMakeItSmaller,
        onCloseMakeItSmaller = vm::closeMakeItSmaller,
        onStartSmallerStep = vm::startSmallerStep,
        onTakeBreak = vm::startFiveMinuteBreak,
        onNextTask = onExit,
    )
}

@Composable
fun FocusScreen(
    uiState: FocusUiState,
    onBack: () -> Unit,
    onTogglePauseResume: () -> Unit,
    onAddFiveMinutes: () -> Unit,
    onDone: () -> Unit,
    onOpenMakeItSmaller: () -> Unit,
    onCloseMakeItSmaller: () -> Unit,
    onStartSmallerStep: (String, Int) -> Unit,
    onTakeBreak: () -> Unit,
    onNextTask: () -> Unit,
) {
    val view = LocalView.current
    DisposableEffect(view) {
        val previous = view.keepScreenOn
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = previous }
    }

    val displayTitle = when {
        uiState.isBreak -> stringResource(id = R.string.focus_break_label)
        uiState.title.isNotBlank() -> uiState.title
        else -> stringResource(id = R.string.focus_default_title)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(id = R.string.focus_back_cd),
                )
            }
        }

        if (uiState.phase == FocusPhase.FINISHED) {
            FocusFinishedContent(
                plannedMin = uiState.plannedMin,
                wasBreak = uiState.isBreak,
                onTakeBreak = onTakeBreak,
                onNextTask = onNextTask,
                modifier = Modifier.weight(1f),
            )
        } else {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = displayTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.weight(1f))

            FocusRing(
                progress = uiState.progress,
                timeLabel = uiState.formattedTime,
                subtitle = stringResource(id = R.string.focus_of_minutes, uiState.plannedMin),
            )

            Spacer(modifier = Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onTogglePauseResume,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp),
                ) {
                    Text(
                        text = stringResource(
                            id = if (uiState.isPaused) R.string.focus_resume else R.string.focus_pause,
                        ),
                    )
                }
                OutlinedButton(
                    onClick = onAddFiveMinutes,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp),
                ) {
                    Text(text = stringResource(id = R.string.focus_plus_five))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            BigButton(
                text = stringResource(id = R.string.focus_done),
                onClick = onDone,
            )

            if (!uiState.isBreak) {
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onOpenMakeItSmaller,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(text = stringResource(id = R.string.focus_stuck_button))
                }
            }
        }
    }

    if (uiState.showMakeItSmallerSheet) {
        MakeItSmallerSheet(
            onDismiss = onCloseMakeItSmaller,
            onSelectStep = onStartSmallerStep,
        )
    }
}

@Composable
private fun FocusFinishedContent(
    plannedMin: Int,
    wasBreak: Boolean,
    onTakeBreak: () -> Unit,
    onNextTask: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = HabitOSTheme.colors.success,
            modifier = Modifier.sizeIn(minWidth = 64.dp, minHeight = 64.dp),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = if (wasBreak) {
                stringResource(id = R.string.focus_finished_break_title)
            } else {
                stringResource(id = R.string.focus_finished_title, plannedMin)
            },
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(32.dp))
        if (!wasBreak) {
            BigButton(
                text = stringResource(id = R.string.focus_take_break),
                onClick = onTakeBreak,
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onNextTask,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
            ) {
                Text(text = stringResource(id = R.string.focus_next_task))
            }
        } else {
            BigButton(
                text = stringResource(id = R.string.focus_next_task),
                onClick = onNextTask,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FocusScreenPreview() {
    HabitOSTheme {
        FocusScreen(
            uiState = FocusUiState(
                title = "Revise Unit 2 notes",
                plannedMin = 25,
                remainingMs = 18 * 60_000L + 42_000L,
            ),
            onBack = {},
            onTogglePauseResume = {},
            onAddFiveMinutes = {},
            onDone = {},
            onOpenMakeItSmaller = {},
            onCloseMakeItSmaller = {},
            onStartSmallerStep = { _, _ -> },
            onTakeBreak = {},
            onNextTask = {},
        )
    }
}