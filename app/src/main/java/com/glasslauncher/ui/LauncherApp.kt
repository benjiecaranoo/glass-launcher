package com.glasslauncher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import com.glasslauncher.LauncherUiState
import com.glasslauncher.LauncherViewModel
import com.glasslauncher.R
import com.glasslauncher.data.AppShortcut
import com.glasslauncher.data.BadgeCounts
import com.glasslauncher.data.Folder
import com.glasslauncher.data.LauncherSettings
import com.glasslauncher.model.AppEntry
import com.glasslauncher.model.MoveDirection
import com.glasslauncher.ui.components.DragOverlay
import com.glasslauncher.ui.components.DragOverlayState
import com.glasslauncher.ui.components.LocalBadgeCounts
import com.glasslauncher.ui.components.LocalIconCache
import com.glasslauncher.ui.components.LocalIconLoader
import com.glasslauncher.ui.components.LocalMoveHome
import com.glasslauncher.ui.theme.GlassLauncherTheme

@Composable
fun LauncherApp(
    state: LauncherUiState,
    resetSignal: Int,
    iconLoader: suspend (AppEntry) -> ImageBitmap?,
    iconCache: SnapshotStateMap<String, ImageBitmap>,
    folderActions: FolderActions,
    onLaunch: (AppEntry) -> Unit,
    onTogglePin: (AppEntry) -> Unit,
    onReorder: (List<AppEntry>) -> Unit,
    onSetDockSlot: (Int, AppEntry) -> Unit,
    onReorderDock: (List<AppEntry>) -> Unit,
    onSortPins: () -> Unit,
    onToggleHidden: (AppEntry) -> Unit,
    onOpenAppInfo: (AppEntry) -> Unit,
    onUninstall: (AppEntry) -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onOpenHomeSettings: () -> Unit,
    onRetryLoad: () -> Unit,
    onResetLauncher: () -> Unit,
    onExitSafeMode: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    /** Moves an icon on the home screen, used by the screen reader actions. */
    onMoveHome: (AppEntry, MoveDirection) -> Unit,
    /** Starts one of the quick actions an app publishes. */
    onLaunchShortcut: (AppShortcut) -> Unit,
    /** Reads the quick actions of the app whose menu was opened. */
    onLoadShortcuts: (String) -> Unit,
    /** The quick actions of every app that was opened, by package name. */
    shortcutCache: Map<String, List<AppShortcut>> = emptyMap(),
    /** The action that can be taken back, if there is one. */
    undoRequest: LauncherViewModel.UndoRequest? = null,
    /** Takes back the last destructive action. */
    onUndo: () -> Unit = {},
    /** Forgets the pending undo. */
    onClearUndo: () -> Unit = {},
    /** Moves a whole home page to another place. */
    onMovePage: (Int, Int, Int) -> Unit = { _, _, _ -> },
    /** Dissolves a home page; its icons move to the end of the home screen. */
    onDeletePage: (Int, Int) -> Unit = { _, _ -> },
    /** Moves an app inside a folder. */
    onMoveInFolder: (String, String, MoveDirection) -> Unit = { _, _, _ -> },
) {
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var diagnosticsOpen by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    // iOS edit mode: the icons wobble and offer a button to take them off.
    var editing by rememberSaveable { mutableStateOf(false) }
    val dragOverlay = remember { DragOverlayState() }
    var selectedKey by rememberSaveable { mutableStateOf<String?>(null) }
    var openFolderId by rememberSaveable { mutableStateOf<String?>(null) }
    var dialog by remember { mutableStateOf<FolderDialog?>(null) }
    // A folder is not an app, so it is found among the home entries too.
    val selectedApp = remember(state.apps, state.pinned, selectedKey) {
        (state.apps + state.pinned).firstOrNull { it.key == selectedKey }
    }
    val hiddenApps = remember(state.apps, state.hiddenKeys) {
        state.apps.filter { it.key in state.hiddenKeys }
    }
    // Safe mode and the recovery screen replace the home screen completely.
    val fallback = state.loadFailed || state.safeMode
    val openFolder = state.folders.firstOrNull { it.id == openFolderId }

    // Tapping a folder opens it; everything else launches an app.
    val launch: (AppEntry) -> Unit = { entry ->
        if (entry.isFolder) openFolderId = Folder.idOf(entry.key) else onLaunch(entry)
    }

    // The snackbar offers one tap to take back a destructive action.
    LaunchedEffect(undoRequest) {
        val request = undoRequest ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = context.getString(request.messageRes),
            actionLabel = context.getString(R.string.undo),
            duration = SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed) onUndo() else onClearUndo()
    }

    LaunchedEffect(resetSignal) {
        if (resetSignal > 0) {
            settingsOpen = false
            searchOpen = false
            diagnosticsOpen = false
            selectedKey = null
            openFolderId = null
            editing = false
        }
    }

    GlassLauncherTheme(lightTheme = state.settings.lightTheme) {
        CompositionLocalProvider(
            LocalIconLoader provides iconLoader,
            LocalIconCache provides iconCache,
            LocalBadgeCounts provides BadgeCounts.counts,
            LocalMoveHome provides onMoveHome,
        ) {
            Box(Modifier.fillMaxSize()) {
                when {
                    state.loadFailed -> LoadFailedScreen(
                        onRetry = onRetryLoad,
                        onReset = onResetLauncher,
                    )

                    state.safeMode -> SafeModeHome(
                        apps = state.apps,
                        onLaunch = onLaunch,
                        onExitSafeMode = onExitSafeMode,
                        onReset = onResetLauncher,
                    )

                    else -> {
                        IosHome(
                            state = state,
                            onLaunch = launch,
                            onAppLongPress = { entry ->
                selectedKey = entry.key
                onLoadShortcuts(entry.packageName)
            },
                            onReorder = onReorder,
                            onSetDockSlot = onSetDockSlot,
                            onReorderDock = onReorderDock,
                            onDropIntoFolder = { folderKey, entry ->
                                folderActions.moveToFolder(Folder.idOf(folderKey), entry)
                            },
                            editing = editing,
                            onEditModeChange = { editing = it },
                            onRemoveFromHome = { entry -> folderActions.removeFromHome(entry) },
                            onMovePage = onMovePage,
                            onDeletePage = onDeletePage,
                            onLoadShortcuts = onLoadShortcuts,
                            onLaunchShortcut = onLaunchShortcut,
                            onToggleHidden = onToggleHidden,
                            shortcutCache = shortcutCache,
                            dragOverlay = dragOverlay,
                            onOpenSearch = { searchOpen = true },
            onOpenSettings = { settingsOpen = true },
                            onOpenHomeSettings = onOpenHomeSettings,
                        )

                        // Drawn above the home screen so a dragged icon floats over the grid
                        // and the dock instead of colliding with them.
                        DragOverlay(
                            state = dragOverlay,
                            iconSize = state.settings.iconSize.sizeDp.dp,
                        )

                        AnimatedVisibility(
                            visible = settingsOpen,
                            enter = slideInVertically { it } + fadeIn(),
                            exit = slideOutVertically { it } + fadeOut(),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            SettingsScreen(
                                settings = state.settings,
                                hiddenApps = hiddenApps,
                                onUpdate = onUpdateSettings,
                                onSortPins = onSortPins,
                                onUnhide = onToggleHidden,
                                onResetLauncher = onResetLauncher,
                                onOpenNotificationAccess = onOpenNotificationAccess,
                                onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                                onOpenDiagnostics = { diagnosticsOpen = true },
                                onClose = { settingsOpen = false },
                            )
                        }
                    }
                }

                // The undo bar sits above the dock.
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 132.dp),
                )

                // An open folder sits on top of the home screen.
                if (openFolder != null) {
                    FolderScreen(
                        folder = openFolder,
                        apps = state.apps,
                        background = Color(0xFF0B0E13),
                        contentColor = Color.White,
                        iconSize = state.settings.iconSize.sizeDp.dp,
                        showLabels = state.settings.showLabels,
                        onLaunch = onLaunch,
                        onAppLongPress = { entry ->
                selectedKey = entry.key
                onLoadShortcuts(entry.packageName)
            },
                        onRemoveFromFolder = { folderActions.removeFromFolder(openFolder.id, it) },
                        onMoveInFolder = { entry, direction ->
                            onMoveInFolder(openFolder.id, entry.key, direction)
                        },
                        onRename = { dialog = FolderDialog.RenameFolder(openFolder) },
                        onDelete = {
                            folderActions.deleteFolder(openFolder.id)
                            openFolderId = null
                        },
                        onClose = { openFolderId = null },
                    )
                }

                // Search and diagnostics sit on top of the home screen.
                if (searchOpen) {
                    SearchOverlay(
                        apps = state.apps,
                        onLaunch = { entry ->
                            searchOpen = false
                            onLaunch(entry)
                        },
                        onClose = { searchOpen = false },
                    )
                }

                if (diagnosticsOpen) {
                    DiagnosticsScreen(
                        state = state,
                        onClose = { diagnosticsOpen = false },
                    )
                }
            }

            if (selectedApp != null && !fallback) {
                val folder = state.folders.firstOrNull { it.id == Folder.idOf(selectedApp.key) }
                val insideFolder = openFolder?.memberKeys?.contains(selectedApp.key) == true
                val activeFolderId = openFolder?.id
                AppActionSheet(
                    app = selectedApp,
                    isPinned = selectedApp.key in state.pinnedKeys,
                    isHidden = selectedApp.key in state.hiddenKeys,
                    folders = state.folders,
                    shortcuts = state.shortcuts,
                    onLaunchShortcut = {
                        onLaunchShortcut(it)
                        selectedKey = null
                    },
                    onDismiss = { selectedKey = null },
                    onTogglePin = {
                        onTogglePin(selectedApp)
                        selectedKey = null
                    },
                    onToggleHidden = {
                        onToggleHidden(selectedApp)
                        selectedKey = null
                    },
                    onAppInfo = {
                        onOpenAppInfo(selectedApp)
                        selectedKey = null
                    },
                    onUninstall = {
                        onUninstall(selectedApp)
                        selectedKey = null
                    },
                    onRename = {
                        dialog = FolderDialog.RenameApp(selectedApp)
                        selectedKey = null
                    },
                    onResetLabel = {
                        folderActions.resetAppLabel(selectedApp)
                        selectedKey = null
                    },
                    onNewFolder = {
                        dialog = FolderDialog.NewFolder(selectedApp)
                        selectedKey = null
                    },
                    onMoveToFolder = { id ->
                        folderActions.moveToFolder(id, selectedApp)
                        selectedKey = null
                    },
                    onOpenFolder = {
                        openFolderId = Folder.idOf(selectedApp.key)
                        selectedKey = null
                    },
                    onRenameFolder = {
                        if (folder != null) dialog = FolderDialog.RenameFolder(folder)
                        selectedKey = null
                    },
                    onDeleteFolder = {
                        folderActions.deleteFolder(Folder.idOf(selectedApp.key))
                        openFolderId = null
                        selectedKey = null
                    },
                    onRemoveFromFolder = if (insideFolder && activeFolderId != null) {
                        {
                            folderActions.removeFromFolder(activeFolderId, selectedApp)
                            selectedKey = null
                        }
                    } else {
                        null
                    },
                )
            }

            FolderDialogHost(
                dialog = dialog,
                onDismiss = { dialog = null },
                onCreateFolder = { name, app ->
                    folderActions.createFolder(name, app)
                    dialog = null
                },
                onRenameApp = { name, app ->
                    folderActions.renameApp(name, app)
                    dialog = null
                },
                onRenameFolder = { name, folder ->
                    folderActions.renameFolder(folder.id, name)
                    dialog = null
                },
            )
        }
    }

    BackHandler(
        enabled = selectedKey != null || settingsOpen || openFolderId != null ||
            searchOpen || diagnosticsOpen,
    ) {
        when {
            selectedKey != null -> selectedKey = null
            searchOpen -> searchOpen = false
            diagnosticsOpen -> diagnosticsOpen = false
            settingsOpen -> settingsOpen = false
            else -> openFolderId = null
        }
    }
}
