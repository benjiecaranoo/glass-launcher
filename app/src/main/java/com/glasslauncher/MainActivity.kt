package com.glasslauncher

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.lifecycle.lifecycleScope
import com.glasslauncher.data.CrashTracker
import com.glasslauncher.ui.FolderActions
import com.glasslauncher.ui.LauncherApp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    /**
     * Bumped whenever the launcher should return to its resting state: the system HOME
     * button was pressed while we were already in front, or we are resumed after having
     * been in the background (another app was launched, then Home brought us back).
     */
    private val resetSignal = mutableIntStateOf(0)

    /**
     * Bumped when the recents button of the phone should open the app switcher
     * of the launcher.
     */
    private val switcherSignal = mutableIntStateOf(0)

    /** The key of the recents button, when the phone does not name it. */
    private val keyCodeAppSwitchTarget = 293

    /** The key of the window button, when the phone does not name it. */
    private val keyCodeWindow = 464
    private var wasStopped = false

    /** The picture the user picks as the background of the home screen. */
    private val pickWallpaper = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { viewModel.setWallpaper(it) } }

    /** Saves the home screen to a file the user chooses. */
    private val exportLayout = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri -> uri?.let { writeLayout(it) } }

    /** Reads a home screen back from a file the user chooses. */
    private val importLayout = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { readLayout(it) } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        installCrashHandler()
        // The launcher starts apps from its own screen, so they come to the
        // front the way the user expects.
        viewModel.attachActivity(this)
        setContent {
            val state by viewModel.state.collectAsState()
            val undo by viewModel.undo.collectAsState()
            val shortcutCache by viewModel.shortcutCache.collectAsState()
            LauncherApp(
                state = state,
                iconLoader = viewModel::loadIcon,
                iconCache = viewModel.iconCache,
                folderActions = FolderActions(
                    createFolder = { name, app -> viewModel.createFolder(app, name) },
                    moveToFolder = { id, app -> viewModel.moveToFolder(id, app) },
                    removeFromFolder = { id, app -> viewModel.removeFromFolder(id, app) },
                    renameFolder = { id, name -> viewModel.renameFolder(id, name) },
                    deleteFolder = { id -> viewModel.deleteFolder(id) },
                    renameApp = { name, app -> viewModel.renameApp(app, name) },
                    resetAppLabel = { app -> viewModel.resetAppLabel(app) },
                    removeFromHome = { app -> viewModel.removeFromHome(app) },
                ),
                resetSignal = resetSignal.intValue,
                onLaunch = viewModel::launch,
                onTogglePin = viewModel::togglePin,
                onReorder = viewModel::reorderPins,
                onSetDockSlot = viewModel::setDockSlot,
                onReorderDock = viewModel::reorderDock,
                onSortPins = viewModel::sortPinsAlphabetically,
                onToggleHidden = viewModel::toggleHidden,
                onOpenAppInfo = viewModel::openAppInfo,
                onUninstall = viewModel::uninstall,
                onUpdateSettings = viewModel::updateSettings,
                onOpenHomeSettings = ::openHomeSettings,
                onRetryLoad = viewModel::retryLoad,
                onResetLauncher = viewModel::resetLauncher,
                onExitSafeMode = viewModel::exitSafeMode,
                onOpenNotificationAccess = ::openNotificationAccess,
                onOpenAccessibilitySettings = ::openAccessibilitySettings,
                onMoveHome = viewModel::moveHome,
                onLaunchShortcut = viewModel::launchShortcut,
                onLoadShortcuts = viewModel::loadShortcuts,
                shortcutCache = shortcutCache,
                undoRequest = undo,
                onUndo = viewModel::undo,
                onClearUndo = viewModel::clearUndo,
                onMovePage = { from, to, pageSize -> viewModel.reorderPages(from, to, pageSize) },
                onDeletePage = { page, pageSize -> viewModel.dissolvePage(page, pageSize) },
                onMoveInFolder = { folderId, key, direction ->
                    viewModel.moveInFolder(folderId, key, direction)
                },
                onPinShortcut = viewModel::pinShortcut,
                onLeaveSpace = viewModel::leaveSpace,
                onRemoveMany = viewModel::removeManyFromHome,
                onMoveManyToFolder = viewModel::moveManyToFolder,
                onTidyHome = viewModel::tidyHome,
                onPickWallpaper = { pickWallpaper.launch(
                    androidx.activity.result.PickVisualMediaRequest(
                        ActivityResultContracts.PickVisualMedia.ImageOnly
                    )
                ) },
                onClearWallpaper = viewModel::clearWallpaper,
                onExportLayout = { exportLayout.launch("glass-launcher-layout.txt") },
                onImportLayout = { importLayout.launch(arrayOf("text/plain")) },
                onCreateCustomShortcut = { label, kind, value ->
                    viewModel.createCustomShortcut(label, kind, value)
                },
                onCreatePair = { label, packageName, target ->
                    viewModel.createPair(label, packageName, target)
                },
                onSelectedShortcuts = { packageName, all ->
                    viewModel.selectedShortcuts(packageName, all)
                },
                onShortcutSelectionForEditor = { packageName, all ->
                    viewModel.shortcutSelectionForEditor(packageName, all)
                },
                onSaveShortcutSelection = { packageName, ids ->
                    viewModel.saveShortcutSelection(packageName, ids)
                },
                onFinishOnboarding = { picked -> viewModel.finishOnboarding(picked) },
                onSetDefault = ::openHomeSettings,
                onSaveSnapshot = { viewModel.saveSnapshotNow() },
                onShareBugReport = ::shareBugReport,
                onCheckForUpdates = { viewModel.checkForUpdates() },
                onOpenDownload = ::openUrl,
                onMarkVersionSeen = { viewModel.markVersionSeen() },
                onClearUpdate = { viewModel.clearUpdate() },
                onPickSnapshot = { timestamp -> viewModel.restoreSnapshot(timestamp) },
                switcherSignal = switcherSignal.intValue,
                onForgetRecent = { key -> viewModel.forgetRecent(key) },
                onClearRecents = { viewModel.clearRecents() },
                onClearLaunchError = { viewModel.clearLaunchError() },
                onClearCrashNotice = { viewModel.clearCrashNotice() },
            )
        }
    }

    /**
     * Counts uncaught crashes so the next start can come up in safe mode instead of
     * crashing again. The original handler still does its job, so the system keeps
     * reporting the crash the way it always did.
     */
    private fun installCrashHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        if (previous === crashHandler) return
        val handler = Thread.UncaughtExceptionHandler { thread, error ->
            runCatching { CrashTracker(applicationContext).recordCrash(error) }
            if (previous != null) {
                previous.uncaughtException(thread, error)
            } else {
                Process.killProcess(Process.myPid())
            }
        }
        crashHandler = handler
        Thread.setDefaultUncaughtExceptionHandler(handler)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        // The recents button of the phone opens the app switcher of the
        // launcher, the way a launcher is expected to behave.
        if (keyCode == KeyEvent.KEYCODE_APP_SWITCH ||
            keyCode == keyCodeAppSwitchTarget ||
            keyCode == keyCodeWindow
        ) {
            switcherSignal.intValue++
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Tapping Home while the launcher is already the top activity re-delivers the
        // HOME intent; treat it as "go to the resting home screen".
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            resetSignal.intValue++
        }
    }

    override fun onStart() {
        super.onStart()
        if (wasStopped) {
            wasStopped = false
            resetSignal.intValue++
        }
    }

    override fun onDestroy() {
        viewModel.detachActivity()
        super.onDestroy()
    }

    override fun onStop() {
        wasStopped = true
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
        // Surviving a few seconds means the launcher is healthy again, so one of the
        // counted crashes is forgiven.
        lifecycleScope.launch {
            delay(STABLE_START_DELAY_MS)
            viewModel.noteStableStart()
        }
    }

    /** Sends the user to the page where notification access is granted. */
    private fun openNotificationAccess() {
        startActivity(
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    /** Sends the user to the accessibility settings, where the recents service lives. */
    private fun openAccessibilitySettings() {
        startActivity(
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    /** Writes the home screen into the file the user chose. */
    private fun writeLayout(target: Uri) {
        val json = viewModel.exportLayout()
        runCatching {
            contentResolver.openOutputStream(target)?.use { stream ->
                stream.write(json.toByteArray(Charsets.UTF_8))
            }
        }
    }

    /** Reads a home screen back from the file the user chose. */
    private fun readLayout(source: Uri) {
        val json = runCatching {
            contentResolver.openInputStream(source)?.use { stream ->
                stream.readBytes().toString(Charsets.UTF_8)
            }
        }.getOrNull()
        if (json != null) viewModel.importLayout(json)
    }

    /**
     * Writes a report of what the launcher is doing and offers it to the user, so
     * a problem can be looked at without any personal data.
     */
    private fun shareBugReport() {
        val state = viewModel.state.value
        val report = com.glasslauncher.data.BugReport.build(
            appName = getString(R.string.app_name),
            version = viewModel.appVersion(),
            device = android.os.Build.MODEL,
            stats = listOf(
                "Apps" to state.apps.size.toString(),
                "On the home screen" to state.pinned.size.toString(),
                "Folders" to state.folders.size.toString(),
                "Crashes" to state.crashCount.toString(),
                "Safe mode" to state.safeMode.toString(),
                "Last crash" to state.crashReason,
            ),
        )
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name) + " " + viewModel.appVersion())
            putExtra(Intent.EXTRA_TEXT, report)
        }
        runCatching {
            startActivity(Intent.createChooser(send, getString(R.string.settings_bug_report)))
        }
    }

    /** Opens a link, for example the download of a new version. */
    private fun openUrl(url: String) {
        if (url.isEmpty()) return
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    private fun openHomeSettings() {
        startActivity(
            Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    private companion object {
        var crashHandler: Thread.UncaughtExceptionHandler? = null
        const val STABLE_START_DELAY_MS = 3_000L
    }
}
