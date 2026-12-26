package com.glasslauncher.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.glasslauncher.R
import com.glasslauncher.data.CustomShortcut

/**
 * Makes a quick action of your own: a website, a page of the settings, the camera
 * or a phone number. It lands on the home screen like an app.
 */
@Composable
fun CustomShortcutDialog(
    onDismiss: () -> Unit,
    onCreate: (label: String, kind: CustomShortcut.Kind, value: String) -> Unit,
) {
    var label by remember { mutableStateOf("") }
    var value by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(CustomShortcut.Kind.WEBSITE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.action_new_shortcut)) },
        text = {
            Column {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.shortcut_name_hint)) },
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CustomShortcut.Kind.entries.forEach { option ->
                        FilterChip(
                            selected = kind == option,
                            onClick = { kind = option },
                            label = { Text(stringResource(option.labelRes())) },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (kind == CustomShortcut.Kind.SETTINGS) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("wifi", "sound", "battery", "apps").forEach { page ->
                            FilterChip(
                                selected = value == page,
                                onClick = { value = page },
                                label = { Text(stringResource(settingsPageLabelRes(page))) },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                if (kind != CustomShortcut.Kind.CAMERA) {
                    OutlinedTextField(
                        value = value,
                        onValueChange = { value = it },
                        singleLine = true,
                        label = { Text(stringResource(kind.valueHintRes())) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(label, kind, value) }) {
                Text(stringResource(R.string.action_create))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.back)) }
        },
    )
}

private fun CustomShortcut.Kind.labelRes(): Int = when (this) {
    CustomShortcut.Kind.WEBSITE -> R.string.kind_website
    CustomShortcut.Kind.SETTINGS -> R.string.kind_settings
    CustomShortcut.Kind.CAMERA -> R.string.kind_camera
    CustomShortcut.Kind.CALL -> R.string.kind_call
}

private fun CustomShortcut.Kind.valueHintRes(): Int = when (this) {
    CustomShortcut.Kind.WEBSITE -> R.string.shortcut_website_hint
    CustomShortcut.Kind.SETTINGS -> R.string.shortcut_settings_hint
    CustomShortcut.Kind.CAMERA -> R.string.shortcut_camera_hint
    CustomShortcut.Kind.CALL -> R.string.shortcut_call_hint
}

private fun settingsPageLabelRes(page: String): Int = when (page) {
    "wifi" -> R.string.settings_page_wifi
    "sound" -> R.string.settings_page_sound
    "battery" -> R.string.settings_page_battery
    else -> R.string.settings_page_apps
}
