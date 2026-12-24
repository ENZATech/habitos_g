package com.enzatech.habitos.ui.recovery

import com.enzatech.habitos.data.db.TaskEntity

data class WeeklyResetUiState(
    val doneThisWeekCount: Int = 0,
    val openTasks: List<TaskEntity> = emptyList(),
    val mondayTasks: List<TaskEntity> = emptyList(),
    val mondayBig3Count: Int = 0,
    val nextMondayEpochDay: Long = 0L,
    val isLoading: Boolean = true,
)