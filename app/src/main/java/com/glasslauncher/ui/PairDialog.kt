package com.glasslauncher.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.glasslauncher.data.AppPair
import com.glasslauncher.data.AppShortcut
import com.glasslauncher.model.AppEntry

/** What a second icon of an app opens. */
private enum class PairMode { APP, SHORTCUT, WEBSITE }

/**
 * Makes a second icon of an app: the app itself with another name, one of its quick
 * actions, or a website.
 */
@Composable
fun PairDialog(
    /** The app the second icon belongs to. */
    app: AppEntry,
    /** The quick actions the app publishes. */
    shortcuts: List<AppShortcut> = emptyList(),
    onDismiss: () -> Unit,
    onCreate: (label: String, target: AppPair.Target) -> Unit,
) {
    var label by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(PairMode.APP) }
    var chosenShortcut by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.action_add_icon)) },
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
                    FilterChip(
                        selected = mode == PairMode.APP,
                        onClick = { mode = PairMode.APP },
                        label = { Text(stringResource(R.string.pair_mode_app)) },
                    )
                    if (shortcuts.isNotEmpty()) {
                        FilterChip(
                            selected = mode == PairMode.SHORTCUT,
                            onClick = { mode = PairMode.SHORTCUT },
                            label = { Text(stringResource(R.string.pair_mode_shortcut)) },
                        )
                    }
                    FilterChip(
                        selected = mode == PairMode.WEBSITE,
                        onClick = { mode = PairMode.WEBSITE },
                        label = { Text(stringResource(R.string.pair_mode_website)) },
                    )
                }
                Spacer(Modifier.height(12.dp))
                if (mode == PairMode.SHORTCUT) {
                    shortcuts.forEach { shortcut ->
                        TextButton(
                            onClick = { chosenShortcut = shortcut.id },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = shortcut.longLabel.ifBlank { shortcut.label },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                if (mode == PairMode.WEBSITE) {
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.shortcut_website_hint)) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val target = when (mode) {
                        PairMode.APP -> AppPair.Target.App(app.componentName.flattenToString())
                        PairMode.SHORTCUT -> AppPair.Target.Shortcut(chosenShortcut.orEmpty())
                        PairMode.WEBSITE -> AppPair.Target.Website(url.trim())
                    }
                    onCreate(label.ifBlank { app.label }, target)
                },
            ) {
                Text(stringResource(R.string.action_create))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.back)) }
        },
    )
}
