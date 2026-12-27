package com.glasslauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.glasslauncher.R
import com.glasslauncher.RecentsAccessibilityService
import com.glasslauncher.data.LauncherSettings
import com.glasslauncher.model.AppEntry
import com.glasslauncher.ui.theme.IconShape
import com.glasslauncher.ui.theme.IconSize

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    hiddenApps: List<AppEntry>,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onSortPins: () -> Unit,
    onUnhide: (AppEntry) -> Unit,
    onResetLauncher: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onTidyHome: () -> Unit,
    onPickWallpaper: () -> Unit,
    onClearWallpaper: () -> Unit,
    onExportLayout: () -> Unit,
    onImportLayout: () -> Unit,
    onNewShortcut: () -> Unit = {},
    /** Saves the home screen right now. */
    onSaveSnapshot: () -> Unit = {},
    /** Lets the user pick a saved home screen. */
    onRestoreSnapshot: () -> Unit = {},
    /** Sends a report of what went wrong. */
    onShareBugReport: () -> Unit = {},
    /** Looks for a newer version of the launcher. */
    onCheckForUpdates: () -> Unit = {},
    onClose: () -> Unit,
) {
    var showResetDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                )
            }
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            SectionTitle(stringResource(R.string.settings_appearance))
            SwitchRow(
                label = stringResource(R.string.settings_show_labels),
                checked = settings.showLabels,
                onCheckedChange = { value -> onUpdate { it.copy(showLabels = value) } },
            )

            SwitchRow(
                label = stringResource(R.string.settings_social_first),
                checked = settings.keepSocialsFirst,
                onCheckedChange = { value -> onUpdate { it.copy(keepSocialsFirst = value) } },
            )

            SwitchRow(
                label = stringResource(R.string.settings_light_theme),
                checked = settings.lightTheme,
                onCheckedChange = { value -> onUpdate { it.copy(lightTheme = value) } },
            )
            Text(
                text = stringResource(R.string.settings_social_first_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )

            TextButton(onClick = onOpenNotificationAccess) {
                Text(stringResource(R.string.settings_badges))
            }
            Text(
                text = stringResource(R.string.settings_badges_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )

            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            SectionTitle(stringResource(R.string.settings_grid))

            Text(
                text = stringResource(R.string.settings_columns),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(3, 4, 5).forEach { count ->
                    FilterChip(
                        selected = settings.gridColumns == count,
                        onClick = { onUpdate { it.copy(gridColumns = count) } },
                        label = { Text(count.toString()) },
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.settings_icon_size),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconSize.entries.forEach { size ->
                    FilterChip(
                        selected = settings.iconSize == size,
                        onClick = { onUpdate { it.copy(iconSize = size) } },
                        label = {
                            Text(
                                stringResource(
                                    when (size) {
                                        IconSize.SMALL -> R.string.size_small
                                        IconSize.MEDIUM -> R.string.size_medium
                                        IconSize.LARGE -> R.string.size_large
                                    }
                                )
                            )
                        },
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onSortPins) {
                Text(stringResource(R.string.settings_sort_home))
            }

            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            SectionTitle(stringResource(R.string.settings_hidden_apps))
            if (hiddenApps.isEmpty()) {
                Text(
                    text = stringResource(R.string.settings_no_hidden),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                hiddenApps.forEach { app ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { onUnhide(app) }) {
                            Text(stringResource(R.string.action_unhide))
                        }
                    }
                }
            }

            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            SectionTitle(stringResource(R.string.settings_diagnostics))
            TextButton(onClick = onOpenDiagnostics) {
                Text(stringResource(R.string.settings_diagnostics_open))
            }
            TextButton(onClick = {
                // With the service on the button opens the recent apps, otherwise it
                // takes the user to the page where the service is switched on.
                if (RecentsAccessibilityService.isRunning) {
                    RecentsAccessibilityService.openRecents()
                } else {
                    onOpenAccessibilitySettings()
                }
            }) {
                Text(stringResource(R.string.settings_recents))
            }
            Text(
                text = stringResource(R.string.settings_recents_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )

            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            SectionTitle(stringResource(R.string.settings_layout))
            TextButton(onClick = onTidyHome) {
                Text(stringResource(R.string.settings_tidy))
            }
            Text(
                text = stringResource(R.string.settings_tidy_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            TextButton(onClick = onPickWallpaper) {
                Text(stringResource(R.string.settings_wallpaper))
            }
            TextButton(onClick = onClearWallpaper) {
                Text(stringResource(R.string.settings_wallpaper_clear))
            }
            SwitchRow(
                label = stringResource(R.string.settings_icon_pack),
                checked = settings.useIconPack,
                onCheckedChange = { value -> onUpdate { it.copy(useIconPack = value) } },
            )
            Text(
                text = stringResource(R.string.settings_icon_pack_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            TextButton(onClick = onExportLayout) {
                Text(stringResource(R.string.settings_export))
            }
            TextButton(onClick = onImportLayout) {
                Text(stringResource(R.string.settings_import))
            }
            TextButton(onClick = onNewShortcut) {
                Text(stringResource(R.string.settings_new_shortcut))
            }
            Text(
                text = stringResource(R.string.settings_new_shortcut_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            SwitchRow(
                label = stringResource(R.string.settings_reduce_motion),
                checked = settings.reduceMotion,
                onCheckedChange = { value -> onUpdate { it.copy(reduceMotion = value) } },
            )
            Text(
                text = stringResource(R.string.settings_reduce_motion_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            Text(
                text = stringResource(R.string.settings_wallpaper_dim),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Slider(
                value = settings.wallpaperDim,
                onValueChange = { value -> onUpdate { it.copy(wallpaperDim = value) } },
                valueRange = 0f..0.8f,
            )
            SwitchRow(
                label = stringResource(R.string.settings_wallpaper_blur),
                checked = settings.wallpaperBlur,
                onCheckedChange = { value -> onUpdate { it.copy(wallpaperBlur = value) } },
            )
            Text(
                text = stringResource(R.string.settings_icon_shape),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    IconShape.SQUIRCLE,
                    IconShape.CIRCLE,
                    IconShape.ROUNDED,
                ).forEach { shape ->
                    FilterChip(
                        selected = settings.iconShape == shape,
                        onClick = { onUpdate { it.copy(iconShape = shape) } },
                        label = {
                            Text(
                                stringResource(
                                    when (shape) {
                                        IconShape.SQUIRCLE -> R.string.settings_shape_squircle
                                        IconShape.CIRCLE -> R.string.settings_shape_circle
                                        IconShape.ROUNDED -> R.string.settings_shape_rounded
                                    }
                                )
                            )
                        },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.settings_grid_spacing),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Slider(
                value = settings.gridSpacing.toFloat(),
                onValueChange = { value -> onUpdate { it.copy(gridSpacing = value.toInt()) } },
                valueRange = 0f..16f,
            )
            SwitchRow(
                label = stringResource(R.string.settings_dock_magnification),
                checked = settings.dockMagnification,
                onCheckedChange = { value -> onUpdate { it.copy(dockMagnification = value) } },
            )
            SwitchRow(
                label = stringResource(R.string.settings_clock_home),
                checked = settings.showClockHome,
                onCheckedChange = { value -> onUpdate { it.copy(showClockHome = value) } },
            )
            Text(
                text = stringResource(R.string.settings_backup_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )

            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            SectionTitle(stringResource(R.string.settings_touch))
            Text(
                text = stringResource(R.string.settings_touch_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            SwitchRow(
                label = stringResource(R.string.settings_haptics),
                checked = settings.haptics,
                onCheckedChange = { value -> onUpdate { it.copy(haptics = value) } },
            )
            SwitchRow(
                label = stringResource(R.string.settings_left_handed),
                checked = settings.dockOnRight,
                onCheckedChange = { value -> onUpdate { it.copy(dockOnRight = value) } },
            )
            SwitchRow(
                label = stringResource(R.string.settings_one_handed),
                checked = settings.oneHanded,
                onCheckedChange = { value -> onUpdate { it.copy(oneHanded = value) } },
            )
            SwitchRow(
                label = stringResource(R.string.settings_auto_theme),
                checked = settings.autoTheme,
                onCheckedChange = { value -> onUpdate { it.copy(autoTheme = value) } },
            )
            SwitchRow(
                label = stringResource(R.string.settings_smart_row),
                checked = settings.smartRow,
                onCheckedChange = { value -> onUpdate { it.copy(smartRow = value) } },
            )

            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            SectionTitle(stringResource(R.string.settings_safety))
            Text(
                text = stringResource(R.string.settings_safety_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            TextButton(onClick = onSaveSnapshot) {
                Text(stringResource(R.string.settings_backup_now))
            }
            TextButton(onClick = onRestoreSnapshot) {
                Text(stringResource(R.string.settings_restore_layout))
            }
            TextButton(onClick = onShareBugReport) {
                Text(stringResource(R.string.settings_bug_report))
            }

            // The plain list of apps, for a phone where the full home screen is too
            // much or keeps failing.
            SwitchRow(
                label = stringResource(R.string.settings_simple_home),
                checked = settings.simpleHome,
                onCheckedChange = { value -> onUpdate { it.copy(simpleHome = value) } },
            )

            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            SectionTitle(stringResource(R.string.settings_updates))
            TextButton(onClick = onCheckForUpdates) {
                Text(stringResource(R.string.settings_check_updates))
            }

            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            SectionTitle(stringResource(R.string.settings_reset_launcher))
            Text(
                text = stringResource(R.string.settings_reset_launcher_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            TextButton(onClick = { showResetDialog = true }) {
                Text(stringResource(R.string.settings_reset_launcher))
            }

            Spacer(Modifier.height(32.dp))
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(R.string.settings_reset_launcher)) },
            text = { Text(stringResource(R.string.settings_reset_launcher_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetLauncher()
                    }
                ) {
                    Text(stringResource(R.string.settings_reset_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.back))
                }
            },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
