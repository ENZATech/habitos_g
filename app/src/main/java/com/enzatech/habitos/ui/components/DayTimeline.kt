package com.enzatech.habitos.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.enzatech.habitos.data.db.LifeAreaEntity
import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.data.db.TaskStatus
import com.enzatech.habitos.ui.editor.formatMinuteOfDay
import com.enzatech.habitos.ui.editor.parseHexColor
import com.enzatech.habitos.ui.theme.AreaPalette
import com.enzatech.habitos.ui.theme.HabitOSTheme
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.util.Locale

private const val START_HOUR = 6
private const val END_HOUR = 23
private const val START_MINUTE = START_HOUR * 60
private const val END_MINUTE = END_HOUR * 60
private val HOUR_HEIGHT = 64.dp
private val LABEL_WIDTH = 52.dp

data class TimelineTaskBlock(
    val task: TaskEntity,
    val area: LifeAreaEntity?,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DayTimeline(
    blocks: List<TimelineTaskBlock>,
    showNowLine: Boolean,
    onBlockClick: (TaskEntity) -> Unit,
    modifier: Modifier = Modifier,
    onBlockLongPress: ((TaskEntity) -> Unit)? = null,
) {
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    var nowMinute by remember {
        val now = LocalTime.now()
        mutableIntStateOf(now.hour * 60 + now.minute)
    }

    LaunchedEffect(showNowLine) {
        if (!showNowLine) return@LaunchedEffect
        val hourPx = with(density) { HOUR_HEIGHT.toPx() }
        val offsetMinutes = (nowMinute - START_MINUTE).coerceIn(0, END_MINUTE - START_MINUTE)
        val targetScroll = ((offsetMinutes / 60f) * hourPx - hourPx).toInt().coerceAtLeast(0)
        scrollState.scrollTo(targetScroll)

        while (true) {
            delay(60_000L)
            val now = LocalTime.now()
            nowMinute = now.hour * 60 + now.minute
        }
    }

    val totalHeight = HOUR_HEIGHT * (END_HOUR - START_HOUR)

    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(vertical = 8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeight),
        ) {
            // Hour grid lines
            for (hour in START_HOUR..END_HOUR) {
                val topDp = HOUR_HEIGHT * (hour - START_HOUR)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = topDp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = String.format(Locale.getDefault(), "%02d:00", hour),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(LABEL_WIDTH),
                    )
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = 6.dp),
                    )
                }
            }

            // Task blocks
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = LABEL_WIDTH + 4.dp, end = 8.dp),
            ) {
                val isDark = HabitOSTheme.colors.isDark
                blocks.forEach { item ->
                    val start = item.task.startMinute ?: return@forEach
                    if (start >= END_MINUTE || start + item.task.durationMin <= START_MINUTE) return@forEach

                    val clampedStart = start.coerceIn(START_MINUTE, END_MINUTE - 15)
                    val visibleMin = item.task.durationMin.coerceAtLeast(15)
                        .coerceAtMost(END_MINUTE - clampedStart)
                    val topDp = HOUR_HEIGHT * ((clampedStart - START_MINUTE) / 60f)
                    val heightDp = (HOUR_HEIGHT * (visibleMin / 60f)).coerceAtLeast(36.dp)

                    val areaTokens = item.area?.let { AreaPalette.fromHex(it.colorHex) }
                    val accent = areaTokens?.accent
                        ?: item.area?.let { parseHexColor(it.colorHex) }
                        ?: MaterialTheme.colorScheme.primary
                    val fill = if (isDark) {
                        accent.copy(alpha = 0.22f)
                    } else {
                        areaTokens?.lightFill ?: accent.copy(alpha = 0.16f)
                    }
                    val isDone = item.task.status == TaskStatus.DONE

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = fill,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = topDp)
                            .height(heightDp)
                            .clip(MaterialTheme.shapes.medium)
                            .combinedClickable(
                                onClick = { onBlockClick(item.task) },
                                onLongClick = { onBlockLongPress?.invoke(item.task) },
                            ),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = item.task.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${formatMinuteOfDay(start)} · ${item.task.durationMin}m",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Coral "now" marker
            if (showNowLine && nowMinute in START_MINUTE..END_MINUTE) {
                val nowTopDp = HOUR_HEIGHT * ((nowMinute - START_MINUTE) / 60f)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = LABEL_WIDTH - 4.dp)
                        .offset(y = nowTopDp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(HabitOSTheme.colors.nowMarker),
                    )
                    HorizontalDivider(
                        thickness = 2.dp,
                        color = HabitOSTheme.colors.nowMarker,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}