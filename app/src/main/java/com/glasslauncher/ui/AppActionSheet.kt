package com.glasslauncher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.glasslauncher.R
import com.glasslauncher.data.AppShortcut
import com.glasslauncher.data.Folder
import com.glasslauncher.model.AppEntry
import com.glasslauncher.ui.components.rememberAppIcon

/**
 * Long-press menu for a single app (or folder) on the home screen or in the drawer.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppActionSheet(
    app: AppEntry,
    isPinned: Boolean,
    isHidden: Boolean,
    folders: List<Folder> = emptyList(),
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleHidden: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    /** Renames the app on the home screen. */
    onRename: (() -> Unit)? = null,
    /** Puts the app back to the name the system gave it. */
    onResetLabel: (() -> Unit)? = null,
    /** Puts the app into a brand new folder. */
    onNewFolder: (() -> Unit)? = null,
    /** Moves the app into an existing folder. */
    onMoveToFolder: ((String) -> Unit)? = null,
    /** Opens a folder. Only used for folder entries. */
    onOpenFolder: (() -> Unit)? = null,
    /** Renames a folder. Only used for folder entries. */
    onRenameFolder: (() -> Unit)? = null,
    /** Deletes a folder and puts its apps back on the home screen. */
    onDeleteFolder: (() -> Unit)? = null,
    /** Takes an app out of the folder it is in. */
    onRemoveFromFolder: (() -> Unit)? = null,
    /** The quick actions the app publishes, shown at the top of the menu. */
    shortcuts: List<AppShortcut> = emptyList(),
    /** Starts one of the quick actions. */
    onLaunchShortcut: (AppShortcut) -> Unit = {},
    /** Puts a quick action on the home screen. */
    onPinShortcut: (AppShortcut) -> Unit = {},
    /** Makes a second icon of the app. */
    onAddPair: (() -> Unit)? = null,
    /** Picks which quick actions are shown. */
    onEditActions: (() -> Unit)? = null,
    /** The newest notification of this app, when there is one. */
    notificationPreview: Pair<String, String>? = null,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val icon = rememberAppIcon(app)
                if (icon != null) {
                    Image(
                        bitmap = icon,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                    )
                } else {
                    Spacer(Modifier.size(40.dp))
                }
                Spacer(Modifier.width(16.dp))
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (notificationPreview != null) {
                // What is waiting for this app, shown the way iOS shows it.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(12.dp),
                ) {
                    Text(
                        text = notificationPreview.first,
                        style = MaterialTheme.typography.titleSmall,
                    )
                    if (notificationPreview.second.isNotEmpty()) {
                        Text(
                            text = notificationPreview.second,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            HorizontalDivider()

            if (app.isFolder) {
                ActionRow(
                    icon = null,
                    label = stringResource(R.string.action_open_folder),
                    onClick = { onOpenFolder?.invoke() },
                )
                ActionRow(
                    icon = null,
                    label = stringResource(R.string.action_rename_folder),
                    onClick = { onRenameFolder?.invoke() },
                )
                ActionRow(
                    icon = Icons.Default.Delete,
                    label = stringResource(R.string.action_delete_folder),
                    onClick = { onDeleteFolder?.invoke() },
                )
                return@Column
            }

            if (shortcuts.isNotEmpty()) {
                shortcuts.forEach { shortcut ->
                    ActionRow(
                        icon = null,
                        label = shortcut.longLabel.ifBlank { shortcut.label },
                        onClick = { onLaunchShortcut(shortcut) },
                    )
                }
                shortcuts.forEach { shortcut ->
                    ActionRow(
                        icon = Icons.Default.Add,
                        label = stringResource(
                            R.string.action_pin_shortcut,
                            shortcut.longLabel.ifBlank { shortcut.label },
                        ),
                        onClick = { onPinShortcut(shortcut) },
                    )
                }
                ActionRow(
                    icon = Icons.Default.Edit,
                    label = stringResource(R.string.action_edit_actions),
                    onClick = { onEditActions?.invoke() },
                )
                HorizontalDivider()
            }

            ActionRow(
                icon = Icons.Default.Home,
                label = stringResource(
                    if (isPinned) R.string.action_remove_home else R.string.action_add_home
                ),
                onClick = onTogglePin,
            )
            ActionRow(
                icon = Icons.Default.Add,
                label = stringResource(R.string.action_add_icon),
                onClick = { onAddPair?.invoke() },
            )
            ActionRow(
                icon = Icons.Default.Lock,
                label = stringResource(
                    if (isHidden) R.string.action_unhide else R.string.action_hide
                ),
                onClick = onToggleHidden,
            )
            ActionRow(
                icon = null,
                label = stringResource(R.string.action_rename_app),
                onClick = { onRename?.invoke() },
            )
            if (app.label != app.defaultLabel) {
                ActionRow(
                    icon = null,
                    label = stringResource(R.string.action_reset_name),
                    onClick = { onResetLabel?.invoke() },
                )
            }
            ActionRow(
                icon = null,
                label = stringResource(R.string.action_new_folder),
                onClick = { onNewFolder?.invoke() },
            )
            if (onRemoveFromFolder != null) {
                ActionRow(
                    icon = null,
                    label = stringResource(R.string.action_remove_from_folder),
                    onClick = { onRemoveFromFolder?.invoke() },
                )
            }
            folders.forEach { folder ->
                ActionRow(
                    icon = null,
                    label = stringResource(R.string.action_move_to_folder, folder.name),
                    onClick = { onMoveToFolder?.invoke(folder.id) },
                )
            }
            ActionRow(
                icon = Icons.Default.Info,
                label = stringResource(R.string.action_app_info),
                onClick = onAppInfo,
            )
            ActionRow(
                icon = Icons.Default.Delete,
                label = stringResource(R.string.action_uninstall),
                onClick = onUninstall,
            )
        }
    }
}

@Composable
private fun ActionRow(icon: ImageVector?, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null)
            Spacer(Modifier.width(16.dp))
        }
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}
