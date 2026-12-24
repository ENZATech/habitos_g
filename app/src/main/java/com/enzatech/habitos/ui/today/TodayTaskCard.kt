package com.enzatech.habitos.ui.today

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.enzatech.habitos.R
import com.enzatech.habitos.data.db.TaskStatus
import com.enzatech.habitos.domain.RecoveryRules
import com.enzatech.habitos.ui.components.AreaChip
import com.enzatech.habitos.ui.components.HabitOSCard
import com.enzatech.habitos.ui.components.rememberAnimationsEnabled
import com.enzatech.habitos.ui.editor.formatMinuteOfDay
import com.enzatech.habitos.ui.editor.parseHexColor
import com.enzatech.habitos.ui.theme.AreaPalette
import com.enzatech.habitos.ui.theme.HabitOSTheme

@Composable
fun TodayTaskCard(
    item: TodayTaskItem,
    showStartButton: Boolean,
    onToggleDone: () -> Unit,
    onToggleBig3: () -> Unit,
    onTap: () -> Unit,
    onStartFocus: () -> Unit,
    onKeepsMovingClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val isDone = item.task.status == TaskStatus.DONE
    val showKeepsMoving = !isDone && RecoveryRules.isKeepsMoving(item.task.rolledOverCount)
    val haptic = LocalHapticFeedback.current
    val animationsEnabled = rememberAnimationsEnabled()
    val scale = remember { Animatable(1f) }

    LaunchedEffect(isDone) {
        if (isDone && animationsEnabled) {
            scale.animateTo(1.2f, animationSpec = tween(durationMillis = 120))
            scale.animateTo(1.0f, animationSpec = tween(durationMillis = 120))
        } else {
            scale.snapTo(1f)
        }
    }

    val checkboxCd = stringResource(id = R.string.today_task_checkbox_cd, item.task.title)

    HabitOSCard(onClick = onTap, modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Checkbox(
                checked = isDone,
                onCheckedChange = {
                    if (!isDone) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onToggleDone()
                },
                colors = CheckboxDefaults.colors(
                    checkedColor = HabitOSTheme.colors.success,
                    checkmarkColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .scale(scale.value)
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .semantics { contentDescription = checkboxCd },
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = item.task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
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
                    val timeLabel = item.task.startMinute?.let {
                        "${formatMinuteOfDay(it)} · ${item.task.durationMin}m"
                    } ?: stringResource(id = R.string.editor_minutes_short, item.task.durationMin)
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (showKeepsMoving) {
                    AssistChip(
                        onClick = onKeepsMovingClick,
                        label = {
                            Text(
                                text = stringResource(id = R.string.keeps_moving_chip),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = HabitOSTheme.colors.warning.copy(alpha = 0.16f),
                            labelColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    )
                }
            }

            if (showStartButton && !isDone) {
                FilledTonalButton(
                    onClick = onStartFocus,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(text = stringResource(id = R.string.today_start_button))
                }
            } else {
                IconButton(
                    onClick = onToggleBig3,
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
                ) {
                    Icon(
                        imageVector = if (item.task.isBig3) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = stringResource(id = R.string.editor_big3_cd),
                        tint = if (item.task.isBig3) {
                            HabitOSTheme.colors.warning
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }
}