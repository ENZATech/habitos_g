package com.enzatech.habitos.ui.focus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.enzatech.habitos.R
import com.enzatech.habitos.ui.components.BigButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MakeItSmallerSheet(
    onDismiss: () -> Unit,
    onSelectStep: (title: String, minutes: Int) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customStep by remember { mutableStateOf("") }

    val opt1 = stringResource(id = R.string.focus_stuck_option_1)
    val opt2 = stringResource(id = R.string.focus_stuck_option_2)
    val opt3 = stringResource(id = R.string.focus_stuck_option_3)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(id = R.string.focus_stuck_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            SmallStepButton(label = "$opt1 (2 min)") { onSelectStep(opt1, 2) }
            SmallStepButton(label = "$opt2 (2 min)") { onSelectStep(opt2, 2) }
            SmallStepButton(label = "$opt3 (5 min)") { onSelectStep(opt3, 5) }

            OutlinedTextField(
                value = customStep,
                onValueChange = { customStep = it },
                placeholder = { Text(text = stringResource(id = R.string.focus_stuck_custom_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            BigButton(
                text = stringResource(id = R.string.focus_stuck_start_custom),
                enabled = customStep.isNotBlank(),
                onClick = { onSelectStep(customStep, 5) },
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SmallStepButton(
    label: String,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}