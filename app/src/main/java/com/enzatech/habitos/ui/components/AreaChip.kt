package com.enzatech.habitos.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.enzatech.habitos.ui.theme.AreaPalette
import com.enzatech.habitos.ui.theme.HabitOSTheme

@Composable
fun AreaChip(
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    lightFillOverride: Color? = null,
    lightTextOverride: Color? = null,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val isDark = HabitOSTheme.colors.isDark
    val fillColor = if (isDark) {
        accentColor.copy(alpha = 0.18f)
    } else {
        lightFillOverride ?: accentColor.copy(alpha = 0.18f)
    }
    val textColor = if (isDark) {
        lerp(accentColor, Color.White, 0.45f)
    } else {
        lightTextOverride ?: lerp(accentColor, Color.Black, 0.55f)
    }
    val shape = MaterialTheme.shapes.small

    val chipModifier = modifier
        .then(if (onClick != null) Modifier.defaultMinSize(minHeight = 48.dp) else Modifier)
        .clip(shape)
        .background(fillColor)
        .then(
            if (selected) Modifier.border(1.5.dp, accentColor, shape) else Modifier,
        )
        .then(
            if (onClick != null) {
                Modifier
                    .clickable(role = Role.Button, onClick = onClick)
                    .semantics { contentDescription = label }
            } else {
                Modifier
            },
        )
        .padding(horizontal = 10.dp, vertical = 4.dp)

    Box(modifier = chipModifier, contentAlignment = Alignment.Center) {
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AreaChipPreview() {
    HabitOSTheme {
        AreaChip(
            label = "Study",
            accentColor = AreaPalette.Study.accent,
            lightFillOverride = AreaPalette.Study.lightFill,
            lightTextOverride = AreaPalette.Study.lightText,
            modifier = Modifier.padding(8.dp),
        )
    }
}