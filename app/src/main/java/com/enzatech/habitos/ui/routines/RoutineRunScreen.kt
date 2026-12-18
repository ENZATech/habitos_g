package com.enzatech.habitos.ui.routines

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
import com.enzatech.habitos.data.db.RoutineStepEntity
import com.enzatech.habitos.di.AppContainer
import com.enzatech.habitos.ui.components.BigButton
import com.enzatech.habitos.ui.components.FocusRing
import com.enzatech.habitos.ui.theme.HabitOSTheme

@Composable
fun RoutineRunRoute(
    routineId: Long,
    container: AppContainer,
    onExit: () -> Unit,
) {
    val vm: RoutineRunViewModel = viewModel(
        key = "routine_run_$routineId",
        factory = RoutineRunViewModel.factory(
            routineId = routineId,
            routineRepository = container.routineRepository,
        ),
    )
    val uiState by vm.uiState.collectAsStateWithLifecycle()

    RoutineRunScreen(
        uiState = uiState,
        onExit = onExit,
        onTogglePause = vm::togglePauseResume,
        onDoneStep = vm::completeCurrentStep,
        onSkipStep = vm::skipCurrentStep,
        onBackStep = vm::goBackStep,
    )
}

@Composable
fun RoutineRunScreen(
    uiState: RoutineRunUiState,
    onExit: () -> Unit,
    onTogglePause: () -> Unit,
    onDoneStep: () -> Unit,
    onSkipStep: () -> Unit,
    onBackStep: () -> Unit,
) {
    val view = LocalView.current
    DisposableEffect(view) {
        val previous = view.keepScreenOn
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = previous }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onExit,
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(id = R.string.routine_run_exit_cd),
                )
            }
            Text(
                text = uiState.routineName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.sizeIn(minWidth = 48.dp))
        }

        if (uiState.isFinished) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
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
                    text = stringResource(id = R.string.routine_run_finished_title),
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(id = R.string.routine_run_finished_body, uiState.routineName),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(32.dp))
                BigButton(
                    text = stringResource(id = R.string.routine_run_finish_button),
                    onClick = onExit,
                )
            }
        } else {
            val step = uiState.currentStep
            if (step != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(
                        id = R.string.routine_run_step_counter,
                        uiState.currentStepIndex + 1,
                        uiState.steps.size,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = step.title,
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

                Spacer(modifier = Modifier.height(12.dp))
                TextButton(
                    onClick = onTogglePause,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        text = stringResource(
                            id = if (uiState.isPaused) R.string.focus_resume else R.string.focus_pause,
                        ),
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                BigButton(
                    text = stringResource(id = R.string.routine_run_done_step),
                    onClick = onDoneStep,
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onBackStep,
                        enabled = uiState.currentStepIndex > 0,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp),
                    ) {
                        Text(text = stringResource(id = R.string.routine_run_back))
                    }
                    OutlinedButton(
                        onClick = onSkipStep,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp),
                    ) {
                        Text(text = stringResource(id = R.string.routine_run_skip))
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RoutineRunScreenPreview() {
    HabitOSTheme {
        RoutineRunScreen(
            uiState = RoutineRunUiState(
                routineName = "Morning",
                steps = listOf(RoutineStepEntity(1L, 1L, "Drink water", 2, 0)),
                currentStepIndex = 0,
                remainingMs = 95_000L,
            ),
            onExit = {},
            onTogglePause = {},
            onDoneStep = {},
            onSkipStep = {},
            onBackStep = {},
        )
    }
}