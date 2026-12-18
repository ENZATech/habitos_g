package com.enzatech.habitos.ui.inbox

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.enzatech.habitos.R
import com.enzatech.habitos.data.db.LifeAreaEntity
import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.di.AppContainer
import com.enzatech.habitos.ui.components.EmptyState
import com.enzatech.habitos.ui.editor.TaskEditorDraft
import com.enzatech.habitos.ui.editor.TaskEditorSheet
import com.enzatech.habitos.ui.theme.HabitOSTheme
import kotlinx.coroutines.launch

@Composable
fun InboxRoute(container: AppContainer) {
    val vm: InboxViewModel = viewModel(
        factory = InboxViewModel.factory(
            taskRepository = container.taskRepository,
            areaRepository = container.areaRepository,
            settingsStore = container.settingsStore,
        ),
    )
    val uiState by vm.uiState.collectAsStateWithLifecycle()

    InboxScreen(
        uiState = uiState,
        onQuickCapture = vm::quickCapture,
        onMoveToToday = vm::moveToToday,
        onDeleteTask = vm::deleteTask,
        onUndoDelete = vm::undoDelete,
        onOpenEditor = vm::openEditor,
        onCloseEditor = vm::closeEditor,
        onSaveEditor = vm::saveEditor,
    )
}

@Composable
fun InboxScreen(
    uiState: InboxUiState,
    onQuickCapture: (String) -> Unit,
    onMoveToToday: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onUndoDelete: () -> Unit,
    onOpenEditor: (TaskEntity) -> Unit,
    onCloseEditor: () -> Unit,
    onSaveEditor: (TaskEditorDraft) -> Unit,
) {
    var captureText by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val movedTodayMsg = stringResource(id = R.string.inbox_moved_today)
    val deletedMsg = stringResource(id = R.string.inbox_deleted_snackbar)
    val undoLabel = stringResource(id = R.string.inbox_undo)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(id = R.string.nav_inbox),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            InboxCaptureBar(
                text = captureText,
                onTextChange = { captureText = it },
                onSubmit = {
                    if (captureText.isNotBlank()) {
                        onQuickCapture(captureText)
                        captureText = ""
                    }
                },
                focusRequester = focusRequester,
            )

            if (uiState.items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        icon = Icons.Outlined.Inbox,
                        headline = stringResource(id = R.string.inbox_empty_title),
                        description = stringResource(id = R.string.inbox_empty_body),
                        actionLabel = stringResource(id = R.string.inbox_empty_action),
                        onActionClick = { focusRequester.requestFocus() },
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 80.dp),
                ) {
                    items(items = uiState.items, key = { it.task.id }) { item ->
                        InboxTaskRow(
                            item = item,
                            onTap = { onOpenEditor(item.task) },
                            onDoToday = {
                                onMoveToToday(item.task)
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showSnackbar(
                                        message = movedTodayMsg,
                                        duration = SnackbarDuration.Short,
                                    )
                                }
                            },
                            onDelete = {
                                onDeleteTask(item.task)
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    val result = snackbarHostState.showSnackbar(
                                        message = deletedMsg,
                                        actionLabel = undoLabel,
                                        duration = SnackbarDuration.Short,
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        onUndoDelete()
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }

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
}

@Preview(showBackground = true)
@Composable
private fun InboxScreenPreview() {
    HabitOSTheme {
        InboxScreen(
            uiState = InboxUiState(
                items = listOf(
                    InboxTaskItem(
                        task = TaskEntity(id = 1L, title = "Pay electricity bill", durationMin = 15),
                        area = LifeAreaEntity(1L, "Chores", "#9A93D6", "home", 3),
                    ),
                ),
            ),
            onQuickCapture = {},
            onMoveToToday = {},
            onDeleteTask = {},
            onUndoDelete = {},
            onOpenEditor = {},
            onCloseEditor = {},
            onSaveEditor = {},
        )
    }
}