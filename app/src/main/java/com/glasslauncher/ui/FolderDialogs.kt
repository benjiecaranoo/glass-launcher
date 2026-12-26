package com.glasslauncher.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.glasslauncher.R
import com.glasslauncher.data.Folder
import com.glasslauncher.model.AppEntry

/** The three things the user can be asked to type a name for. */
sealed interface FolderDialog {
    data class NewFolder(val app: AppEntry) : FolderDialog
    data class RenameApp(val app: AppEntry) : FolderDialog
    data class RenameFolder(val folder: Folder) : FolderDialog
}

/**
 * One name dialog for folders and apps: the same field, three different titles.
 */
@Composable
fun FolderDialogHost(
    dialog: FolderDialog?,
    onDismiss: () -> Unit,
    onCreateFolder: (String, AppEntry) -> Unit,
    onRenameApp: (String, AppEntry) -> Unit,
    onRenameFolder: (String, Folder) -> Unit,
) {
    when (dialog) {
        null -> Unit
        is FolderDialog.NewFolder -> NameDialog(
            key = dialog,
            title = stringResource(R.string.folder_new_title),
            hint = stringResource(R.string.folder_name_hint),
            initial = dialog.app.label,
            confirmLabel = stringResource(R.string.action_create),
            onDismiss = onDismiss,
            onConfirm = { name -> onCreateFolder(name, dialog.app) },
        )
        is FolderDialog.RenameApp -> NameDialog(
            key = dialog,
            title = stringResource(R.string.app_rename_title),
            hint = stringResource(R.string.app_name_hint),
            initial = dialog.app.label,
            confirmLabel = stringResource(R.string.action_save),
            onDismiss = onDismiss,
            onConfirm = { name -> onRenameApp(name, dialog.app) },
        )
        is FolderDialog.RenameFolder -> NameDialog(
            key = dialog,
            title = stringResource(R.string.folder_rename_title),
            hint = stringResource(R.string.folder_name_hint),
            initial = dialog.folder.name,
            confirmLabel = stringResource(R.string.action_save),
            onDismiss = onDismiss,
            onConfirm = { name -> onRenameFolder(name, dialog.folder) },
        )
    }
}

@Composable
private fun NameDialog(
    key: Any,
    title: String,
    hint: String,
    initial: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember(key) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                label = { Text(hint) },
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.back)) }
        },
    )
}
