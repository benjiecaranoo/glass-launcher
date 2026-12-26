package com.glasslauncher.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.glasslauncher.R
import com.glasslauncher.data.AppShortcut

/**
 * Picks which quick actions of an app are shown in its long-press menu. An app that
 * publishes ten of them can be trimmed down to the ones that are actually used.
 */
@Composable
fun ShortcutEditorDialog(
    /** The quick actions of the app. */
    shortcuts: List<AppShortcut>,
    /** The ids that are shown now. */
    selected: List<String>,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit,
) {
    val chosen = remember { mutableStateOf(selected.toSet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.action_edit_actions)) },
        text = {
            Column {
                shortcuts.forEach { shortcut ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                chosen.value = if (shortcut.id in chosen.value) {
                                    chosen.value - shortcut.id
                                } else {
                                    chosen.value + shortcut.id
                                }
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = shortcut.id in chosen.value,
                            onCheckedChange = { checked ->
                                chosen.value = if (checked) {
                                    chosen.value + shortcut.id
                                } else {
                                    chosen.value - shortcut.id
                                }
                            },
                        )
                        Text(text = shortcut.longLabel.ifBlank { shortcut.label })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(shortcuts.map { it.id }.filter { it in chosen.value }) }) {
                Text(stringResource(R.string.action_done))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.back)) }
        },
    )
}
