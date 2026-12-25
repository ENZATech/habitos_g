package com.enzatech.habitos.ui.rewards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.enzatech.habitos.R
import com.enzatech.habitos.di.AppContainer
import com.enzatech.habitos.domain.AchievementId
import com.enzatech.habitos.ui.components.HabitOSCard
import com.enzatech.habitos.ui.components.SoftProgressBar
import com.enzatech.habitos.ui.theme.HabitOSTheme
import kotlinx.coroutines.launch

@Composable
fun RewardsRoute(
    container: AppContainer,
    onOpenSettings: () -> Unit,
) {
    val vm: RewardsViewModel = viewModel(
        factory = RewardsViewModel.factory(container.statsStore),
    )
    val state by vm.uiState.collectAsStateWithLifecycle()
    RewardsScreen(
        state = state,
        onOpenSettings = onOpenSettings,
    )
}

@Composable
fun RewardsScreen(
    state: RewardsUiState,
    onOpenSettings: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val settingsSoon = stringResource(id = R.string.rewards_settings_soon)

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(id = R.string.rewards_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    IconButton(
                        onClick = {
                            onOpenSettings()
                            scope.launch { snackbarHostState.showSnackbar(settingsSoon) }
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(id = R.string.rewards_settings_button),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            item(key = "level_card") {
                HabitOSCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(id = R.string.rewards_level_label, state.level),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = stringResource(id = R.string.rewards_total_xp, state.totalXp),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        SoftProgressBar(progress = state.levelProgress)
                        Text(
                            text = stringResource(
                                id = R.string.rewards_xp_progress,
                                state.xpInLevel,
                                state.xpPerLevel,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item(key = "streak_card") {
                HabitOSCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocalFireDepartment,
                                contentDescription = null,
                                tint = HabitOSTheme.colors.warning,
                            )
                            Column {
                                Text(
                                    text = if (state.streak > 0) {
                                        stringResource(id = R.string.rewards_streak_title, state.streak)
                                    } else {
                                        stringResource(id = R.string.rewards_streak_zero)
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AcUnit,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = stringResource(id = R.string.rewards_freeze_tokens, state.freezeTokens),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        Text(
                            text = stringResource(id = R.string.rewards_freeze_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Text(
                            text = stringResource(id = R.string.rewards_last_7_days),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            state.last7Days.forEach { dot ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (dot.isActive) {
                                                    HabitOSTheme.colors.success
                                                } else {
                                                    HabitOSTheme.colors.track
                                                },
                                            )
                                            .then(
                                                if (dot.isToday) {
                                                    Modifier.border(
                                                        width = 2.dp,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        shape = CircleShape,
                                                    )
                                                } else {
                                                    Modifier
                                                },
                                            ),
                                    )
                                    Text(
                                        text = dot.letter,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (dot.isToday) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "achievements_heading") {
                Text(
                    text = stringResource(id = R.string.rewards_achievements_heading),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            items(
                items = state.achievements,
                key = { it.id.key },
            ) { item ->
                AchievementRow(item = item)
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }
}

@Composable
private fun AchievementRow(item: AchievementItem) {
    val (titleRes, descRes) = when (item.id) {
        AchievementId.FIRST_TASK -> R.string.ach_first_task_title to R.string.ach_first_task_desc
        AchievementId.THREE_FOCUS -> R.string.ach_three_focus_title to R.string.ach_three_focus_desc
        AchievementId.SEVEN_DAY_STREAK -> R.string.ach_seven_day_streak_title to R.string.ach_seven_day_streak_desc
        AchievementId.FIRST_ROUTINE -> R.string.ach_first_routine_title to R.string.ach_first_routine_desc
        AchievementId.TWENTY_TASKS -> R.string.ach_twenty_tasks_title to R.string.ach_twenty_tasks_desc
    }

    HabitOSCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = if (item.isUnlocked) Icons.Outlined.EmojiEvents else Icons.Outlined.Lock,
                contentDescription = null,
                tint = if (item.isUnlocked) {
                    HabitOSTheme.colors.warning
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(id = descRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (item.isUnlocked) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = HabitOSTheme.colors.success,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RewardsScreenPreview() {
    HabitOSTheme {
        RewardsScreen(
            state = RewardsUiState(
                level = 3,
                totalXp = 460,
                xpInLevel = 60,
                levelProgress = 0.3f,
                streak = 5,
                freezeTokens = 1,
                last7Days = listOf(
                    DayDot(1, "M", true, false),
                    DayDot(2, "T", true, false),
                    DayDot(3, "W", false, false),
                    DayDot(4, "T", true, false),
                    DayDot(5, "F", true, false),
                    DayDot(6, "S", true, false),
                    DayDot(7, "S", true, true),
                ),
                achievements = AchievementId.entries.mapIndexed { idx, id ->
                    AchievementItem(id = id, isUnlocked = idx < 2)
                },
            ),
            onOpenSettings = {},
        )
    }
}