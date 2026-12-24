@file:OptIn(ExperimentalMaterial3Api::class)

package com.gnoemes.shikimori.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gnoemes.shikimori.R
import org.joda.time.LocalTime

@Composable
internal fun OptionsDialog(title: String? = null, items: List<String>, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val titleContent: (@Composable () -> Unit)? = if (title != null) {
        { Text(title) }
    } else {
        null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        title = titleContent,
        text = {
            Column {
                items.forEachIndexed { index, item ->
                    TextButton(onClick = { onPick(index) }) { Text(item) }
                }
            }
        },
    )
}

@Composable
internal fun NumberDialog(message: String, prefill: Int, range: IntRange, onAccept: (Int) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(prefill.toString()) }
    val value = text.toIntOrNull()
    val valid = value != null && value in range
    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            Column {
                Text(message)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.padding(top = 8.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { if (valid) onAccept(value) }, enabled = valid) {
                Text(stringResource(R.string.common_accept))
            }
        },
    )
}

@Composable
internal fun TimeDialog(initialMillis: Int, onAccept: (Int) -> Unit, onDismiss: () -> Unit) {
    val time = LocalTime.MIDNIGHT.plusMillis(initialMillis)
    val timeState = rememberTimePickerState(initialHour = time.hourOfDay, initialMinute = time.minuteOfHour, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onAccept(timeState.hour * 3_600_000 + timeState.minute * 60_000) }) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        },
        text = { TimePicker(state = timeState) },
    )
}

@Composable
internal fun AddHostingDialog(onAdd: (String) -> Boolean, onDismiss: () -> Unit) {
    var input by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_hosting_filter_dialog_title)) },
        text = {
            Column {
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        showError = false
                    },
                    placeholder = { Text(stringResource(R.string.settings_hosting_filter_input_placeholder)) },
                    isError = showError,
                    singleLine = true,
                )
                Text(
                    stringResource(if (showError) R.string.settings_hosting_filter_input_error else R.string.settings_hosting_filter_input_hint),
                    fontSize = 12.sp,
                    color = if (showError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (!onAdd(input)) showError = true else onDismiss()
            }) { Text(stringResource(R.string.settings_hosting_filter_add)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        },
    )
}

@Composable
internal fun HostingHintDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_hosting_filter_hint_title)) },
        text = { Text(stringResource(R.string.settings_hosting_filter_hint_message)) },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_understand)) }
        },
    )
}