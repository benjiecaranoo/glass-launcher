package com.glasslauncher.ui

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import com.glasslauncher.LauncherUiState
import com.glasslauncher.LauncherViewModel
import com.glasslauncher.R
import android.content.ComponentName
import com.glasslauncher.data.AppShortcut
import com.glasslauncher.data.BadgeCounts
import com.glasslauncher.data.Changelog
import com.glasslauncher.data.CustomShortcut
import com.glasslauncher.data.AppPair
import com.glasslauncher.data.Folder
import com.glasslauncher.data.LauncherSettings
import com.glasslauncher.data.NotificationPreviews
import com.glasslauncher.data.ThemeSchedule
import com.glasslauncher.model.AppEntry
import com.glasslauncher.model.MoveDirection
import com.glasslauncher.ui.components.DragOverlay
import com.glasslauncher.ui.components.DragOverlayState
import com.glasslauncher.ui.components.LocalBadgeCounts
import com.glasslauncher.ui.components.LocalIconCache
import com.glasslauncher.ui.components.LocalIconLoader
import com.glasslauncher.ui.components.LocalMoveHome
import com.glasslauncher.ui.theme.GlassLauncherTheme
import com.glasslauncher.ui.theme.LocalIconShape
import com.glasslauncher.ui.theme.LocalPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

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
    /** Puts a quick action on the home screen. */
    onPinShortcut: (AppShortcut) -> Unit = {},
    /** Takes an app off the home screen but leaves the empty cell behind. */
    onLeaveSpace: (AppEntry) -> Unit = {},
    /** Takes several apps off the home screen at once. */
    onRemoveMany: (Set<String>) -> Unit = {},
    /** Puts several apps into a folder at once. */
    onMoveManyToFolder: (String, List<AppEntry>) -> Unit = { _, _ -> },
    /** Puts the apps of the home screen into folders. */
    onTidyHome: () -> Unit = {},
    /** Opens the gallery to pick a background picture. */
    onPickWallpaper: () -> Unit = {},
    /** Goes back to the wallpaper of the phone. */
    onClearWallpaper: () -> Unit = {},
    /** Saves the home screen to a file. */
    onExportLayout: () -> Unit = {},
    /** Reads the home screen back from a file. */
    onImportLayout: () -> Unit = {},
    /** Makes a quick action of the user's own. */
    onCreateCustomShortcut: (String, CustomShortcut.Kind, String) -> Unit = { _, _, _ -> },
    /** Makes a second icon of an app. */
    onCreatePair: (String, String, AppPair.Target) -> Unit = { _, _, _ -> },
    /** The quick actions of an app that should be shown. */
    onSelectedShortcuts: (String, List<AppShortcut>) -> List<AppShortcut> = { _, all -> all },
    /** The quick actions an app has, for the editor. */
    onShortcutSelectionForEditor: (String, List<AppShortcut>) -> List<String> = { _, all -> all.map { it.id } },
    /** Saves which quick actions of an app are shown. */
    onSaveShortcutSelection: (String, List<String>) -> Unit = { _, _ -> },
    /** The welcome flow is done, with the apps the user picked. */
    onFinishOnboarding: (Set<String>) -> Unit = {},
    /** Sends the user to the page where the default launcher is set. */
    onSetDefault: () -> Unit = {},
    /** Saves the home screen right now. */
    onSaveSnapshot: () -> Unit = {},
    /** Lets the user pick a saved home screen. */
    onRestoreSnapshot: () -> Unit = {},
    /** Sends a report of what went wrong. */
    onShareBugReport: () -> Unit = {},
    /** Looks for a newer version of the launcher. */
    onCheckForUpdates: () -> Unit = {},
    /** Opens the download of a new version. */
    onOpenDownload: (String) -> Unit = {},
    /** Remembers that the user has seen what is new. */
    onMarkVersionSeen: () -> Unit = {},
    /** Forgets the newer version of the launcher. */
    onClearUpdate: () -> Unit = {},
    /** Puts a saved home screen back. */
    onPickSnapshot: (Long) -> Unit = {},
    /** Bumped when the recents button should open the app switcher. */
    switcherSignal: Int = 0,
    /** Forgets one app, so it leaves the app switcher. */
    onForgetRecent: (String) -> Unit = {},
    /** Forgets every app that was opened. */
    onClearRecents: () -> Unit = {},
    /** Forgets the message of an app that did not open. */
    onClearLaunchError: () -> Unit = {},
    /** The crash notice has been read. */
    onClearCrashNotice: () -> Unit = {},
) {
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var switcherOpen by rememberSaveable { mutableStateOf(false) }
    var diagnosticsOpen by rememberSaveable { mutableStateOf(false) }
    var customShortcutOpen by rememberSaveable { mutableStateOf(false) }
    // The hour of the day, so the launcher can follow the light of the day.
    val hour by produceState(initialValue = java.time.LocalTime.now().hour) {
        while (true) {
            value = java.time.LocalTime.now().hour
            val now = java.time.LocalTime.now()
            delay(60_000L - (now.second * 1_000L + now.nano / 1_000_000L))
        }
    }
    val isLightTheme = state.settings.lightTheme ||
        (state.settings.autoTheme && ThemeSchedule.isLightAt(hour))
    // The headings of the rows of suggested apps.
    val suggestionTitle = stringResource(R.string.settings_suggestions)
    val mostUsedTitle = stringResource(R.string.settings_most_used)
    var pairOpen by rememberSaveable { mutableStateOf(false) }
    var showSnapshots by rememberSaveable { mutableStateOf(false) }
    var whatsNewShown by remember { mutableStateOf(false) }
    var shortcutEditorOpen by rememberSaveable { mutableStateOf(false) }
    // The recents button of the phone opens the app switcher of the launcher.
    LaunchedEffect(switcherSignal) {
        if (switcherSignal > 0) switcherOpen = true
    }
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    // An app that could not be opened says so, instead of the launcher
    // looking like it did nothing.
    LaunchedEffect(state.launchError) {
        val reason = state.launchError
        if (reason.isNotBlank()) {
            snackbarHostState.showSnackbar(
                context.getString(
                    R.string.launch_failed,
                    state.launchErrorApp,
                    reason,
                )
            )
            onClearLaunchError()
        }
    }

    // The wallpaper knows which colour reads well on it, so the labels follow it.
    // That is what makes the launcher readable on a pale wallpaper without a switch.
    val wallpaperColours = produceState<WallpaperColors?>(null, state.settings.wallpaperPath) {
        value = withContext<WallpaperColors?>(Dispatchers.IO) {
            if (state.settings.wallpaperPath != null) return@withContext null
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return@withContext null
            runCatching {
                WallpaperManager.getInstance(context)
                    .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            }.getOrNull()
        }
    }
    val basePalette = LocalPalette.current
    val palette = if (state.settings.lightTheme) {
        // The light theme has its own colours, so the wallpaper keeps out of it.
        basePalette
    } else {
        wallpaperColours.value?.let { colours ->
            // The platform says whether dark text reads well on this wallpaper.
            val darkText = colours.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT != 0
            val readable = if (darkText) Color(0xFF101317) else Color.White
            // The colour of the wallpaper is mixed into the chrome, so the dock and
            // the search pill belong to the picture behind them.
            val tint = colours.secondaryColor?.let { Color(it.toArgb()) } ?: Color.White
            basePalette.copy(
                onWallpaper = readable,
                onWallpaperMuted = readable.copy(alpha = 0.7f),
                pill = lerp(Color.White, tint, 0.18f),
                glass = lerp(Color.White, tint, 0.12f),
            )
        } ?: basePalette
    }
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
    // The apps and the folders, so a search can find a folder by one of its apps.
    val searchEntries = remember(state.apps, state.folders) {
        val byKey = state.apps.associateBy { it.key }
        state.apps + state.folders.map { folder ->
            AppEntry(
                key = Folder.keyOf(folder.id),
                label = folder.name,
                packageName = "",
                componentName = ComponentName("folder", folder.id),
                isFolder = true,
                folderMembers = folder.memberKeys.mapNotNull { byKey[it] },
            )
        }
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

    GlassLauncherTheme(lightTheme = isLightTheme) {
        CompositionLocalProvider(
            LocalIconLoader provides iconLoader,
            LocalIconCache provides iconCache,
            LocalBadgeCounts provides BadgeCounts.counts,
            LocalMoveHome provides onMoveHome,
            LocalPalette provides palette,
            LocalIconShape provides state.settings.iconShape,
            // A screen that is not a Surface has no text colour of its own, so
            // the colour of the theme is given here. Without it, every label
            // that does not pick a colour is drawn in black.
            LocalContentColor provides MaterialTheme.colorScheme.onSurface,
        ) {
            Box(Modifier.fillMaxSize()) {
                when {
                    // The launcher crashed the last time it ran: say what happened,
                    // so the problem can be found.
                    state.crashNotice -> CrashNoticeScreen(
                        reason = state.crashReason,
                        trace = state.crashTrace,
                        onContinue = onClearCrashNotice,
                        onReset = onResetLauncher,
                    )

                    // The welcome flow comes first, until it is done.
                    !state.settings.onboardingDone -> OnboardingScreen(
                        apps = state.apps,
                        onSetDefault = onSetDefault,
                        onFinish = onFinishOnboarding,
                    )

                    state.loadFailed -> LoadFailedScreen(
                        onRetry = onRetryLoad,
                        onReset = onResetLauncher,
                        error = state.loadError,
                    )

                    // The plain list of apps, when the user asks for it or when
                    // the full home screen keeps failing.
                    state.safeMode || state.settings.simpleHome -> SafeModeHome(
                        apps = state.apps,
                        onLaunch = onLaunch,
                        onExitSafeMode = onExitSafeMode,
                        onReset = onResetLauncher,
                        lastCrash = state.crashReason,
                    )

                    else -> {
                        IosHome(
                            state = state,
                            onOpenRecents = { switcherOpen = true },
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
                            onLeaveSpace = onLeaveSpace,
                            onRemoveMany = onRemoveMany,
                            onMoveManyToFolder = onMoveManyToFolder,
                            onLoadShortcuts = onLoadShortcuts,
                            onLaunchShortcut = onLaunchShortcut,
                            onToggleHidden = onToggleHidden,
                            shortcutCache = shortcutCache,
                            dragOverlay = dragOverlay,
                            onOpenSearch = { searchOpen = true },
            onOpenSettings = { settingsOpen = true },
                            onOpenHomeSettings = onOpenHomeSettings,
                            dockOnRight = state.settings.dockOnRight,
                            oneHanded = state.settings.oneHanded,
                            haptics = state.settings.haptics,
                            suggestedApps = state.suggestedApps,
                            mostUsedApps = state.mostUsedApps,
                            suggestionTitle = suggestionTitle,
                            mostUsedTitle = mostUsedTitle,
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
                                onTidyHome = onTidyHome,
                                onPickWallpaper = onPickWallpaper,
                                onClearWallpaper = onClearWallpaper,
                                onExportLayout = onExportLayout,
                                onImportLayout = onImportLayout,
                                onNewShortcut = { customShortcutOpen = true },
                                onSaveSnapshot = onSaveSnapshot,
                                onRestoreSnapshot = { showSnapshots = true },
                                onShareBugReport = onShareBugReport,
                                onCheckForUpdates = onCheckForUpdates,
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
                        apps = searchEntries,
                        onLaunch = { entry ->
                            searchOpen = false
                            launch(entry)
                        },
                        onClose = { searchOpen = false },
                    )
                }

                if (switcherOpen) {
                    AppSwitcher(
                        recentApps = state.recentApps,
                        apps = state.apps,
                        onLaunch = { entry ->
                            switcherOpen = false
                            launch(entry)
                        },
                        onForget = onForgetRecent,
                        onClearAll = {
                            onClearRecents()
                            switcherOpen = false
                        },
                        onClose = { switcherOpen = false },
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
                    shortcuts = onSelectedShortcuts(
                        selectedApp.packageName,
                        state.shortcuts,
                    ),
                    onLaunchShortcut = {
                        onLaunchShortcut(it)
                        selectedKey = null
                    },
                    onPinShortcut = {
                        onPinShortcut(it)
                        selectedKey = null
                    },
                    onAddPair = {
                        pairOpen = true
                        selectedKey = null
                    },
                    onEditActions = if (state.shortcuts.isNotEmpty()) {
                        {
                            shortcutEditorOpen = true
                            selectedKey = null
                        }
                    } else {
                        null
                    },
                    notificationPreview = NotificationPreviews.forPackage(selectedApp.packageName),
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

    // A newer version of the launcher is waiting to be downloaded.
    state.availableUpdate?.let { release ->
        UpdateDialog(
            release = release,
            onDownload = {
                onOpenDownload(release.downloadUrl.ifEmpty { release.pageUrl })
                onClearUpdate()
            },
            onDismiss = { onClearUpdate() },
        )
    }

    // What changed in this version, shown once after an update.
    val showWhatsNew = !whatsNewShown &&
        state.appVersion.isNotEmpty() &&
        state.settings.lastSeenVersion != state.appVersion
    if (showWhatsNew) {
        WhatsNewScreen(
            version = state.appVersion,
            notes = Changelog.notesFor(state.appVersion),
            onClose = {
                whatsNewShown = true
                onMarkVersionSeen()
            },
        )
    }

    // The home screens that were saved automatically.
    if (showSnapshots) {
        SnapshotPickerDialog(
            snapshots = state.snapshots,
            onDismiss = { showSnapshots = false },
            onPick = { timestamp ->
                onPickSnapshot(timestamp)
                showSnapshots = false
            },
        )
    }

    if (customShortcutOpen) {
        CustomShortcutDialog(
            onDismiss = { customShortcutOpen = false },
            onCreate = { label, kind, value ->
                onCreateCustomShortcut(label, kind, value)
                customShortcutOpen = false
            },
        )
    }

    if (pairOpen && selectedApp != null) {
        PairDialog(
            app = selectedApp,
            shortcuts = state.shortcuts,
            onDismiss = { pairOpen = false },
            onCreate = { label, target ->
                onCreatePair(label, selectedApp.packageName, target)
                pairOpen = false
            },
        )
    }

    if (shortcutEditorOpen && selectedApp != null) {
        ShortcutEditorDialog(
            shortcuts = state.shortcuts,
            selected = onShortcutSelectionForEditor(
                selectedApp.packageName,
                state.shortcuts,
            ),
            onDismiss = { shortcutEditorOpen = false },
            onSave = { ids ->
                onSaveShortcutSelection(selectedApp.packageName, ids)
                shortcutEditorOpen = false
            },
        )
    }

    BackHandler(
        enabled = selectedKey != null || settingsOpen || openFolderId != null ||
            searchOpen || diagnosticsOpen || customShortcutOpen || pairOpen ||
            shortcutEditorOpen || switcherOpen,
    ) {
        when {
            switcherOpen -> switcherOpen = false
            selectedKey != null -> selectedKey = null
            pairOpen -> pairOpen = false
            shortcutEditorOpen -> shortcutEditorOpen = false
            customShortcutOpen -> customShortcutOpen = false
            searchOpen -> searchOpen = false
            diagnosticsOpen -> diagnosticsOpen = false
            settingsOpen -> settingsOpen = false
            else -> openFolderId = null
        }
    }
}
