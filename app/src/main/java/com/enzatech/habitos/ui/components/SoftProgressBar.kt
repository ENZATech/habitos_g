package com.enzatech.habitos.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.enzatech.habitos.R
import com.enzatech.habitos.ui.theme.HabitOSTheme
import kotlin.math.roundToInt

@Composable
fun SoftProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    fillColor: Color = HabitOSTheme.colors.success,
    trackColor: Color = HabitOSTheme.colors.track,
) {
    val clamped = progress.coerceIn(0f, 1f)
    val percentText = stringResource(
        id = R.string.cd_progress_percent,
        (clamped * 100f).roundToInt(),
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(CircleShape)
            .background(trackColor)
            .semantics { contentDescription = percentText },
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(fillColor),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SoftProgressBarPreview() {
    HabitOSTheme {
        SoftProgressBar(
            progress = 0.65f,
            modifier = Modifier.padding(16.dp),
        )
    }
}