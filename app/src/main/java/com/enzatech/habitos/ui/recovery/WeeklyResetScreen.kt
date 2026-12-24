package com.enzatech.habitos.ui.recovery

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.enzatech.habitos.R
import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.ui.components.BigButton
import com.enzatech.habitos.ui.components.HabitOSCard
import com.enzatech.habitos.ui.theme.HabitOSTheme
import kotlinx.coroutines.launch

@Composable
fun WeeklyResetScreen(
    viewModel: WeeklyResetViewModel,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val limitMessage = stringResource(R.string.weekly_reset_monday_limit)

    WeeklyResetContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onKeepForNextWeek = viewModel::keepForNextWeek,
        onDropTask = viewModel::dropTask,
        onToggleMondayBig3 = { task ->
            if (!viewModel.toggleMondayBig3(task)) {
                scope.launch { snackbarHostState.showSnackbar(limitMessage) }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeeklyResetContent(
    state: WeeklyResetUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onKeepForNextWeek: (TaskEntity) -> Unit,
    onDropTask: (TaskEntity) -> Unit,
    onToggleMondayBig3: (TaskEntity) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.weekly_reset_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.weekly_reset_finish),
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
            item(key = "weekly_summary") {
                HabitOSCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.weekly_reset_done_count,
                                state.doneThisWeekCount,
                            ),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(R.string.weekly_reset_done_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item(key = "open_heading") {
                Text(
                    text = stringResource(R.string.weekly_reset_open_heading),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            if (state.openTasks.isEmpty()) {
                item(key = "open_empty") {
                    Text(
                        text = stringResource(R.string.weekly_reset_all_clear),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(
                    items = state.openTasks,
                    key = { "open_${it.id}" },
                ) { task ->
                    OpenTaskTriageCard(
                        task = task,
                        onKeep = { onKeepForNextWeek(task) },
                        onDrop = { onDropTask(task) },
                    )
                }
            }

            item(key = "monday_heading") {
                Text(
                    text = stringResource(R.string.weekly_reset_monday_heading),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }

            if (state.mondayTasks.isEmpty()) {
                item(key = "monday_empty") {
                    Text(
                        text = stringResource(R.string.weekly_reset_monday_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(
                    items = state.mondayTasks,
                    key = { "mon_${it.id}" },
                ) { task ->
                    MondayBig3Row(
                        task = task,
                        onToggleBig3 = { onToggleMondayBig3(task) },
                    )
                }
            }

            item(key = "finish_button") {
                Spacer(modifier = Modifier.height(8.dp))
                BigButton(
                    text = stringResource(R.string.weekly_reset_finish),
                    onClick = onNavigateBack,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun OpenTaskTriageCard(
    task: TaskEntity,
    onKeep: () -> Unit,
    onDrop: () -> Unit,
) {
    HabitOSCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(text = task.title, style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onKeep,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.weekly_reset_keep))
                }
                TextButton(
                    onClick = onDrop,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.weekly_reset_drop))
                }
            }
        }
    }
}

@Composable
private fun MondayBig3Row(
    task: TaskEntity,
    onToggleBig3: () -> Unit,
) {
    HabitOSCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onToggleBig3) {
                Icon(
                    imageVector = if (task.isBig3) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = stringResource(R.string.weekly_reset_monday_heading),
                    tint = if (task.isBig3) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun WeeklyResetPreview() {
    HabitOSTheme {
        WeeklyResetContent(
            state = WeeklyResetUiState(
                doneThisWeekCount = 14,
                openTasks = listOf(
                    TaskEntity(id = 1, title = "Organize study notes"),
                    TaskEntity(id = 2, title = "Book dentist checkup"),
                ),
                mondayTasks = listOf(
                    TaskEntity(id = 3, title = "Finish chapter 4 summary", isBig3 = true),
                ),
                mondayBig3Count = 1,
                isLoading = false,
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onNavigateBack = {},
            onKeepForNextWeek = {},
            onDropTask = {},
            onToggleMondayBig3 = {},
        )
    }
}