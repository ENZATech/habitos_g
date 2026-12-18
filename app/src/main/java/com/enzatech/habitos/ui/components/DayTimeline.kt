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
private val COLUMN_GAP = 4.dp

data class TimelineTaskBlock(
    val task: TaskEntity,
    val area: LifeAreaEntity?,
)

private data class PositionedBlock(
    val item: TimelineTaskBlock,
    val startMin: Int,
    val endMin: Int,
    val column: Int,
    val columnCount: Int,
)

private fun layoutTimelineBlocks(blocks: List<TimelineTaskBlock>): List<PositionedBlock> {
    val visible = blocks.mapNotNull { item ->
        val rawStart = item.task.startMinute ?: return@mapNotNull null
        val rawEnd = rawStart + item.task.durationMin.coerceAtLeast(15)
        if (rawStart >= END_MINUTE || rawEnd <= START_MINUTE) return@mapNotNull null
        val clampedStart = rawStart.coerceIn(START_MINUTE, END_MINUTE - 15)
        val clampedEnd = rawEnd.coerceIn(clampedStart + 15, END_MINUTE)
        Triple(item, clampedStart, clampedEnd)
    }.sortedWith(compareBy<Triple<TimelineTaskBlock, Int, Int>> { it.second }.thenBy { it.third })

    if (visible.isEmpty()) return emptyList()

    val result = mutableListOf<PositionedBlock>()
    var cluster = mutableListOf<Triple<TimelineTaskBlock, Int, Int>>()
    var clusterMaxEnd = -1

    fun flushCluster() {
        if (cluster.isEmpty()) return
        val colEnds = mutableListOf<Int>()
        val assigned = cluster.map { entry ->
            val colIndex = colEnds.indexOfFirst { it <= entry.second }
            val chosen = if (colIndex >= 0) {
                colEnds[colIndex] = entry.third
                colIndex
            } else {
                colEnds.add(entry.third)
                colEnds.lastIndex
            }
            entry to chosen
        }
        val totalCols = colEnds.size.coerceAtLeast(1)
        assigned.forEach { (entry, col) ->
            result.add(
                PositionedBlock(
                    item = entry.first,
                    startMin = entry.second,
                    endMin = entry.third,
                    column = col,
                    columnCount = totalCols,
                ),
            )
        }
        cluster = mutableListOf()
    }

    visible.forEach { entry ->
        if (cluster.isEmpty() || entry.second < clusterMaxEnd) {
            cluster.add(entry)
            if (entry.third > clusterMaxEnd) clusterMaxEnd = entry.third
        } else {
            flushCluster()
            cluster.add(entry)
            clusterMaxEnd = entry.third
        }
    }
    flushCluster()
    return result
}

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

    val positioned = remember(blocks) { layoutTimelineBlocks(blocks) }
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

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = LABEL_WIDTH + 4.dp, end = 8.dp),
            ) {
                val isDark = HabitOSTheme.colors.isDark
                val availableWidth = maxWidth

                positioned.forEach { block ->
                    val cols = block.columnCount
                    val blockWidth = (availableWidth - COLUMN_GAP * (cols - 1)) / cols
                    val offsetX = (blockWidth + COLUMN_GAP) * block.column
                    val topDp = HOUR_HEIGHT * ((block.startMin - START_MINUTE) / 60f)
                    val heightDp = (HOUR_HEIGHT * ((block.endMin - block.startMin) / 60f)).coerceAtLeast(36.dp)

                    val areaTokens = block.item.area?.let { AreaPalette.fromHex(it.colorHex) }
                    val accent = areaTokens?.accent
                        ?: block.item.area?.let { parseHexColor(it.colorHex) }
                        ?: MaterialTheme.colorScheme.primary
                    val fill = if (isDark) {
                        accent.copy(alpha = 0.22f)
                    } else {
                        areaTokens?.lightFill ?: accent.copy(alpha = 0.16f)
                    }
                    val isDone = block.item.task.status == TaskStatus.DONE
                    val rawStart = block.item.task.startMinute ?: block.startMin

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = fill,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .offset(x = offsetX, y = topDp)
                            .width(blockWidth)
                            .height(heightDp)
                            .clip(MaterialTheme.shapes.medium)
                            .combinedClickable(
                                onClick = { onBlockClick(block.item.task) },
                                onLongClick = { onBlockLongPress?.invoke(block.item.task) },
                            ),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = block.item.task.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${formatMinuteOfDay(rawStart)} · ${block.item.task.durationMin}m",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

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