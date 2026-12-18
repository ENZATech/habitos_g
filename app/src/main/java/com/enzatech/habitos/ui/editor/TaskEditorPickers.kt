package com.enzatech.habitos.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.enzatech.habitos.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

val DURATION_PRESETS = listOf(5, 15, 25, 45, 60, 90)

fun formatEpochDay(epochDay: Long): String {
    val date = LocalDate.ofEpochDay(epochDay)
    return date.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))
}

fun formatMinuteOfDay(minuteOfDay: Int): String {
    val hour = (minuteOfDay / 60).coerceIn(0, 23)
    val minute = (minuteOfDay % 60).coerceIn(0, 59)
    return String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DurationAndEstimateSection(
    durationMin: Int,
    estimateText: String,
    bufferMultiplier: Float,
    onDurationChange: (Int) -> Unit,
    onEstimateChange: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(id = R.string.editor_section_duration),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DURATION_PRESETS.forEach { preset ->
                FilterChip(
                    selected = durationMin == preset,
                    onClick = { onDurationChange(preset) },
                    label = { Text(text = stringResource(id = R.string.editor_minutes_short, preset)) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = estimateText,
            onValueChange = { input -> onEstimateChange(input.filter { it.isDigit() }.take(3)) },
            label = { Text(text = stringResource(id = R.string.editor_estimate_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        val parsedEstimate = estimateText.toIntOrNull()?.takeIf { it > 0 }
        if (parsedEstimate != null) {
            val buffered = computeBufferedMinutes(parsedEstimate, bufferMultiplier)
            Spacer(modifier = Modifier.height(6.dp))
            SuggestionChip(
                onClick = { onDurationChange(buffered) },
                label = { Text(text = stringResource(id = R.string.editor_plan_for_buffer, buffered)) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDatePickerDialog(
    initialEpochDay: Long?,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val initialMillis = (initialEpochDay ?: LocalDate.now().toEpochDay()) * 86_400_000L
    val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = state.selectedDateMillis
                    if (millis != null) {
                        val day = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                        onConfirm(day)
                    } else {
                        onDismiss()
                    }
                },
            ) {
                Text(text = stringResource(id = R.string.editor_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.editor_cancel))
            }
        },
    ) {
        DatePicker(state = state)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskTimePickerDialog(
    initialMinuteOfDay: Int?,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val startHour = (initialMinuteOfDay ?: 540) / 60
    val startMinute = (initialMinuteOfDay ?: 540) % 60
    val state = rememberTimePickerState(initialHour = startHour, initialMinute = startMinute)

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour * 60 + state.minute) }) {
                Text(text = stringResource(id = R.string.editor_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.editor_cancel))
            }
        },
        text = { TimePicker(state = state) },
    )
}