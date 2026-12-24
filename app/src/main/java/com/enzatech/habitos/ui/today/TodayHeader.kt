package com.enzatech.habitos.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.ViewTimeline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.enzatech.habitos.R
import com.enzatech.habitos.ui.components.HabitOSCard
import com.enzatech.habitos.ui.components.SoftProgressBar
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TodayHeader(
    date: LocalDate,
    doneCount: Int,
    totalCount: Int,
    progress: Float,
    viewMode: TodayViewMode,
    isBadDay: Boolean,
    onToggleViewMode: () -> Unit,
    onRoughDayClick: () -> Unit,
    onClearBadDay: () -> Unit,
    onOpenWeeklyReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val weekdayText = date.format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault()))
    val dateText = date.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = weekdayText,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "$dateText · " + stringResource(id = R.string.today_done_count, doneCount, totalCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onToggleViewMode,
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
            ) {
                val isList = viewMode == TodayViewMode.LIST
                Icon(
                    imageVector = if (isList) Icons.Outlined.ViewTimeline else Icons.Outlined.FormatListBulleted,
                    contentDescription = stringResource(
                        id = if (isList) R.string.today_switch_to_timeline_cd else R.string.today_switch_to_list_cd,
                    ),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!isBadDay) {
                AssistChip(
                    onClick = onRoughDayClick,
                    label = { Text(text = stringResource(id = R.string.rough_day_chip)) },
                    modifier = Modifier.heightIn(min = 40.dp),
                )
            }
            AssistChip(
                onClick = onOpenWeeklyReset,
                label = { Text(text = stringResource(id = R.string.weekly_reset_chip)) },
                modifier = Modifier.heightIn(min = 40.dp),
            )
        }

        if (isBadDay) {
            Spacer(modifier = Modifier.height(8.dp))
            HabitOSCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(id = R.string.gentle_day_banner),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = onClearBadDay,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(text = stringResource(id = R.string.gentle_day_turn_off))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        SoftProgressBar(progress = progress)
    }
}