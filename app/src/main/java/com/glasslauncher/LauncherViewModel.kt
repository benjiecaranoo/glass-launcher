package com.glasslauncher

import android.app.Application
import android.content.Context
import android.util.Log
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.io.File
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.glasslauncher.data.LoadError
import com.glasslauncher.data.RecentApp
import com.glasslauncher.data.AppRepository
import com.glasslauncher.data.AppShortcut
import com.glasslauncher.data.CrashTracker
import com.glasslauncher.data.Folder
import com.glasslauncher.data.FolderStore
import com.glasslauncher.data.CustomShortcut
import com.glasslauncher.data.HomeCategories
import com.glasslauncher.data.HomeFolders
import com.glasslauncher.data.LibraryCategories
import com.glasslauncher.data.LaunchStore
import com.glasslauncher.data.HomeOrdering
import com.glasslauncher.data.HomePages
import com.glasslauncher.data.LayoutBackup
import com.glasslauncher.data.LayoutSnapshots
import com.glasslauncher.data.ReleaseInfo
import com.glasslauncher.data.Suggestions
import com.glasslauncher.data.CustomShortcutStore
import com.glasslauncher.data.AppPair
import com.glasslauncher.data.AppPairStore
import com.glasslauncher.data.ShortcutSelection
import com.glasslauncher.data.LabelStore
import com.glasslauncher.data.LauncherSettings
import com.glasslauncher.data.PinnedAppsStore
import com.glasslauncher.data.SettingsStore
import com.glasslauncher.data.isSocialApp
import com.glasslauncher.model.AppEntry
import com.glasslauncher.model.MoveDirection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val pinnedStore = PinnedAppsStore(application)
    private val settingsStore = SettingsStore(application)
    private val folderStore = FolderStore(application)
    private val labelStore = LabelStore(application)
    private val crashTracker = CrashTracker(application)
    private val launchStore = LaunchStore(application)
    private val customShortcutStore = CustomShortcutStore(application)
    private val appPairStore = AppPairStore(application)
    private val shortcutSelection = ShortcutSelection(application)
    private val snapshotStore = LayoutSnapshots(application)

    private var preloadJob: Job? = null

    val iconCache get() = repository.iconCache

    private val _state = MutableStateFlow(
        LauncherUiState(
            settings = settingsStore.load(),
            safeMode = crashTracker.shouldStartSafeMode(),
        )
    )
    val state: StateFlow<LauncherUiState> = _state.asStateFlow()

    /** The quick actions the selected app publishes. */
    private val _shortcuts = MutableStateFlow<List<AppShortcut>>(emptyList())
    val shortcuts: StateFlow<List<AppShortcut>> = _shortcuts.asStateFlow()

    /** The quick actions of every app that was opened, by package name. */
    private val _shortcutCache = MutableStateFlow<Map<String, List<AppShortcut>>>(emptyMap())
    val shortcutCache: StateFlow<Map<String, List<AppShortcut>>> = _shortcutCache.asStateFlow()

    /** The action that can be taken back, if there is one. */
    private val _undo = MutableStateFlow<UndoRequest?>(null)
    val undo: StateFlow<UndoRequest?> = _undo.asStateFlow()

    /**
     * A snapshot of the home screen, taken before something was removed or hidden.
     * Putting it back is what the undo button does.
     */
    private data class HomeSnapshot(
        val pinnedKeys: List<String>,
        val folders: List<Folder>,
        val hiddenKeys: Set<String>,
        val labels: Map<String, String>,
    )

    /** One thing that can be taken back. */
    data class UndoRequest(val id: Long, val messageRes: Int)

    private var undoSnapshot: HomeSnapshot? = null

    init {
        refresh()
    }

    /** Called on every resume so installs and uninstalls show up immediately. */
    fun refresh() {
        viewModelScope.launch {
            val rawApps = try {
                repository.loadApps()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                // The app list could not be read at all. Show the recovery screen
                // instead of an empty home screen that looks like a bug, and say what
                // went wrong so the reason can be read from a screenshot.
                Log.e(TAG, "Could not read the installed apps", error)
                _state.update {
                    it.copy(
                        isLoading = false,
                        loadFailed = true,
                        loadError = LoadError.describe(error),
                    )
                }
                return@launch
            }

            // Everything below is best effort. A broken folder, a failed backup or a
            // setting that cannot be read must never keep the home screen away.
            val customLabels = soft("read the custom names", emptyMap<String, String>()) {
                labelStore.load()
            }
            val apps = rawApps.map { entry ->
                val label = HomeFolders.labelFor(customLabels, entry.packageName, entry.label)
                if (label == entry.label) entry else entry.copy(label = label)
            }
            val folders = soft("read the folders", emptyList<Folder>()) { folderStore.load() }
            val inFolders = folders.flatMap { it.memberKeys }.toSet()
            var saved = soft("read the home screen", emptyList<String>()) { pinnedStore.load() }
            if (!pinnedStore.isPinsInitialized() && apps.isNotEmpty()) {
                saved = apps.filter { it.key !in inFolders }.take(INITIAL_PINS).map { it.key }
                soft("save the home screen", Unit) { pinnedStore.save(saved) }
                soft("remember the first start", Unit) { pinnedStore.markPinsInitialized() }
            }
            // The quick actions that were pinned to the home screen are read
            // again, otherwise their icons would disappear on the next start.
            saved.filter { AppEntry.isShortcutKey(it) }
                .map { it.removePrefix(AppEntry.SHORTCUT_PREFIX).substringBefore(':') }
                .distinct()
                .forEach { packageName ->
                    val loaded = soft("read the quick actions of $packageName", emptyList()) {
                        repository.loadShortcuts(packageName)
                    }
                    if (loaded.isNotEmpty()) {
                        _shortcutCache.update { it + (packageName to loaded) }
                    }
                }

            var settings = soft("read the settings", _state.value.settings) { settingsStore.load() }
            // A launcher that was already in use does not need the welcome flow
            // again, so an upgrade never shows it.
            if (!settings.onboardingDone && saved.isNotEmpty()) {
                settings = settings.copy(onboardingDone = true)
                soft("save the settings", Unit) { settingsStore.save(settings) }
            }
            val pinned = soft("build the home screen", emptyList<AppEntry>()) {
                socialsFirst(apps, resolvePins(saved, apps, folders), settings, inFolders)
            }
            if (pinned.map { it.key } != saved) {
                soft("save the home screen", Unit) { pinnedStore.save(pinned.map { it.key }) }
            }
            val hidden = soft("read the hidden apps", emptySet<String>()) {
                settingsStore.loadHidden().filter { key -> apps.any { it.key == key } }.toSet()
            }
            val dockKeys = soft("read the dock", emptyList<String>()) { pinnedStore.loadDock() }
            val dock = soft("build the dock", emptyList<AppEntry>()) {
                resolveDock(apps, pinned, dockKeys, settings)
            }
            val next = LauncherUiState(
                apps = apps,
                pinned = pinned,
                pinnedKeys = pinned.mapTo(mutableSetOf()) { entry -> entry.key },
                hiddenKeys = hidden,
                dock = dock,
                dockKeys = dock.map { entry -> entry.key },
                folders = folders,
                settings = settings,
                isLoading = false,
                safeMode = _state.value.safeMode,
                crashCount = soft("read the crash counter", 0) { crashTracker.crashCount() },
                lastCrashAt = soft("read the last crash", 0L) { crashTracker.lastCrashAt() },
                crashReason = soft("read the crash reason", "") { crashTracker.lastCrashReason() },
                crashTrace = soft("read the crash trace", "") { crashTracker.lastCrashTrace() },
                crashNotice = soft("read the crash notice", false) { crashTracker.hasFreshCrash() },
                recentKeys = soft("read the recent apps", emptyList<String>()) { launchStore.load() },
                recentApps = soft("read the recent apps", emptyList<RecentApp>()) { launchStore.recentApps() },
                libraryCategories = soft("read the categories", emptyMap<String, String>()) {
                    libraryCategories(apps)
                },
                suggestedApps = soft("read the suggestions", emptyList<AppEntry>()) {
                    suggestedApps(apps)
                },
                mostUsedApps = soft("read the most used apps", emptyList<AppEntry>()) {
                    mostUsedApps(apps)
                },
                snapshots = soft("read the snapshots", emptyList<LayoutSnapshots.Snapshot>()) {
                    snapshotStore.load()
                },
                isDefaultLauncher = soft("read the home app", false) {
                    repository.isDefaultLauncher()
                },
                appVersion = appVersion(),
                loadError = "",
            )
            // The home screen is saved once a day, so a bad change can always be
            // taken back without a backup file.
            val newest = soft("read the snapshots", emptyList<LayoutSnapshots.Snapshot>()) {
                snapshotStore.load()
            }.firstOrNull()?.timestamp ?: 0L
            if (System.currentTimeMillis() - newest > SNAPSHOT_INTERVAL_MS) {
                soft("save the snapshot", Unit) {
                    snapshotStore.save(
                        LayoutBackup.export(
                            pinnedKeys = pinned.map { it.key },
                            folders = folders,
                            labels = customLabels,
                            hiddenKeys = hidden,
                        ),
                        System.currentTimeMillis(),
                    )
                }
            }
            // Nothing actually changed, so skip the update: returning home should not
            // rebuild the whole home screen.
            if (next != _state.value) _state.value = next
            prewarmIcons(apps, pinned.take(HOME_VISIBLE) + dock)
        }
    }

    /**
     * Runs a step that is allowed to fail. A failure is written to the log and the
     * fallback is used, so one broken thing cannot take the whole launcher down.
     */
    private suspend fun <T> soft(what: String, fallback: T, block: suspend () -> T): T =
        try {
            block()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            Log.w(TAG, "Could not $what", error)
            fallback
        }

    /**
     * Forgets one app, so it leaves the app switcher.
     */
    fun forgetRecent(key: String) {
        launchStore.remove(key)
        _state.update {
            it.copy(
                recentApps = launchStore.recentApps(),
                recentKeys = launchStore.load(),
            )
        }
    }

    /**
     * Forgets every app that was opened. How often an app was opened is kept, so
     * the row of the most used apps stays as it is.
     */
    fun clearRecents() {
        launchStore.clearRecents()
        _state.update { it.copy(recentApps = emptyList(), recentKeys = emptyList()) }
    }

    /** Retries reading the app list after a failure. */
    fun retryLoad() = refresh()

    /**
     * Turns the saved home keys into the entries the grid draws. A folder is not an
     * app, so it becomes an entry of its own that carries the apps inside it.
     */
    private fun resolvePins(
        savedKeys: List<String>,
        apps: List<AppEntry>,
        folders: List<Folder>,
    ): List<AppEntry> = savedKeys.mapNotNull { key ->
        if (AppEntry.isGapKey(key)) {
            AppEntry(
                key = key,
                label = "",
                packageName = "",
                componentName = ComponentName("gap", key),
                isGap = true,
            )
        } else if (AppEntry.isPairKey(key)) {
            resolvePairEntry(key)
        } else if (AppEntry.isCustomKey(key)) {
            resolveCustomEntry(key)
        } else if (AppEntry.isShortcutKey(key)) {
            resolveShortcutEntry(key)
        } else if (Folder.isFolderKey(key)) {
            val folder = folders.firstOrNull { it.id == Folder.idOf(key) }
            if (folder == null) return@mapNotNull null
            AppEntry(
                key = key,
                label = folder.name,
                packageName = "",
                componentName = ComponentName("folder", folder.id),
                isFolder = true,
                folderMembers = folder.memberKeys.mapNotNull { memberKey ->
                    apps.firstOrNull { it.key == memberKey }
                },
            )
        } else {
            apps.firstOrNull { it.key == key }
        }
    }

    /**
     * Wipes the home layout, the dock, the hidden apps, the folders, the custom names
     * and the settings, and clears the crash counter. The launcher comes back exactly
     * as it was after the first install.
     */
    fun resetLauncher() {
        captureUndo(R.string.undo_reset)
        pinnedStore.clear()
        settingsStore.clear()
        folderStore.clear()
        labelStore.clear()
        crashTracker.clearCrashes()
        _state.value = LauncherUiState(settings = settingsStore.load(), safeMode = false)
        toast(R.string.settings_reset_done)
        refresh()
    }

    /** Leaves safe mode and goes back to the full launcher. */
    fun exitSafeMode() {
        crashTracker.clearCrashes()
        _state.update { it.copy(safeMode = false) }
    }

    /** Called when the launcher managed to stay up for a while. */
    fun noteStableStart() {
        crashTracker.noteSuccessfulStart()
    }

    /** Puts the app into a new folder, which takes the app's place on the grid. */
    fun createFolder(app: AppEntry, name: String) {
        val folderName = cleanName(name).ifBlank { app.label }
        val id = "f" + System.currentTimeMillis()
        folderStore.save(HomeFolders.create(_state.value.folders, id, folderName, app.key))
        val keys = HomeFolders.placeInPins(
            _state.value.pinned.map { it.key },
            app.key,
            Folder.keyOf(id),
        )
        pinnedStore.save(keys)
        toast(R.string.folder_created)
        refresh()
    }

    /** Moves the app into an existing folder. */
    fun moveToFolder(folderId: String, app: AppEntry) {
        captureUndo(R.string.undo_moved_to_folder)
        folderStore.save(HomeFolders.move(_state.value.folders, folderId, app.key))
        val keys = HomeFolders.takeOutOfPins(
            _state.value.pinned.map { it.key },
            app.key,
            Folder.keyOf(folderId),
        )
        pinnedStore.save(keys)
        toast(R.string.folder_moved)
        refresh()
    }

    /** Takes the app out of the folder and puts it back on the home screen. */
    fun removeFromFolder(folderId: String, app: AppEntry) {
        captureUndo(R.string.undo_removed_from_folder)
        folderStore.save(HomeFolders.remove(_state.value.folders, folderId, app.key))
        val keys = HomeFolders.putBackInPins(_state.value.pinned.map { it.key }, app.key)
        pinnedStore.save(keys)
        refresh()
    }

    fun renameFolder(folderId: String, name: String) {
        val clean = cleanName(name)
        if (clean.isBlank()) return
        folderStore.save(HomeFolders.rename(_state.value.folders, folderId, clean))
        refresh()
    }

    /** Deletes the folder; the apps inside it go back to the home screen. */
    fun deleteFolder(folderId: String) {
        val folder = _state.value.folders.firstOrNull { it.id == folderId } ?: return
        captureUndo(R.string.undo_folder_deleted)
        folderStore.save(HomeFolders.delete(_state.value.folders, folderId))
        val keys = HomeFolders.putBackInPins(
            _state.value.pinned.map { it.key }.filter { it != Folder.keyOf(folderId) },
            *folder.memberKeys.toTypedArray(),
        )
        pinnedStore.save(keys)
        toast(R.string.folder_deleted)
        refresh()
    }

    /** Gives the app a name of its own on the home screen. */
    fun renameApp(app: AppEntry, name: String) {
        val clean = cleanName(name)
        if (clean.isBlank()) return
        labelStore.save(HomeFolders.withLabel(labelStore.load(), app.packageName, clean))
        toast(R.string.name_changed)
        refresh()
    }

    /** Puts the app back to the name the system gave it. */
    fun resetAppLabel(app: AppEntry) {
        labelStore.save(HomeFolders.withoutLabel(labelStore.load(), app.packageName))
        refresh()
    }

    /**
     * Takes the app off the home screen. A folder is deleted with it, and its apps
     * go back to the grid.
     */
    fun removeFromHome(entry: AppEntry) {
        if (entry.isFolder) {
            deleteFolder(Folder.idOf(entry.key))
            return
        }
        // A quick action the user made goes away with it.
        if (entry.customShortcutId != null) {
            removeCustomShortcut(entry)
            return
        }
        // A second icon of an app goes away with it too.
        if (entry.pairId != null) {
            removePair(entry)
            return
        }
        captureUndo(R.string.undo_removed_from_home)
        val keys = _state.value.pinned.map { it.key }.filter { it != entry.key }
        pinnedStore.save(keys)
        refresh()
    }

    /**
     * Remembers the home screen as it is now, so a destructive action can be taken
     * back with one tap.
     */
    private fun captureUndo(messageRes: Int) {
        undoSnapshot = HomeSnapshot(
            pinnedKeys = _state.value.pinned.map { it.key },
            folders = _state.value.folders,
            hiddenKeys = _state.value.hiddenKeys,
            labels = labelStore.load(),
        )
        _undo.value = UndoRequest(System.currentTimeMillis(), messageRes)
    }

    /** Puts the home screen back the way it was before the last destructive action. */
    fun undo() {
        val snapshot = undoSnapshot ?: return
        undoSnapshot = null
        _undo.value = null
        pinnedStore.save(snapshot.pinnedKeys)
        folderStore.save(snapshot.folders)
        settingsStore.saveHidden(snapshot.hiddenKeys)
        labelStore.save(snapshot.labels)
        toast(R.string.undo_done)
        refresh()
    }

    /** Forgets the pending undo, for example when the snackbar ran out of time. */
    fun clearUndo() {
        undoSnapshot = null
        _undo.value = null
    }

    /**
     * Moves a whole home page to another place, the way iOS lets you drag a page in
     * edit mode. The icons inside the page keep their order.
     */
    fun reorderPages(from: Int, to: Int, pageSize: Int) {
        val keys = _state.value.pinned.map { it.key }
        val reordered = HomePages.movePage(keys, pageSize, from, to)
        if (reordered == keys) return
        pinnedStore.save(reordered)
        refresh()
    }

    /**
     * Dissolves a home page: its icons move to the end of the home screen, so no icon
     * is lost. The page itself is gone.
     */
    fun dissolvePage(page: Int, pageSize: Int) {
        val keys = _state.value.pinned.map { it.key }
        val changed = HomePages.dissolvePage(keys, pageSize, page)
        if (changed == keys) return
        captureUndo(R.string.undo_page_removed)
        pinnedStore.save(changed)
        refresh()
    }

    /**
     * Moves an app inside a folder, for the screen reader actions. The folder grid
     * is four columns wide.
     */
    fun moveInFolder(folderId: String, key: String, direction: MoveDirection) {
        val folders = _state.value.folders
        val folder = folders.firstOrNull { it.id == folderId } ?: return
        val index = folder.memberKeys.indexOfFirst { it == key }
        if (index < 0) return
        val reordered = HomeOrdering.moveWithin(folder.memberKeys, index, FOLDER_COLUMNS, direction)
        if (reordered == folder.memberKeys) return
        folderStore.save(
            folders.map { if (it.id == folderId) it.copy(memberKeys = reordered) else it }
        )
        refresh()
    }

    /**
     * The apps that fit the hour of the day. Apps that are already on the home
     * screen are left out, so the row always brings something new.
     */
    private fun suggestedApps(apps: List<AppEntry>): List<AppEntry> {
        val hour = java.time.LocalTime.now().hour
        val onHome = _state.value.pinnedKeys + _state.value.dockKeys
        val keys = Suggestions.suggest(
            hour = hour,
            apps = apps.map { it.key to it.label },
            alreadyOnHome = onHome,
        )
        val byKey = apps.associateBy { it.key }
        return keys.mapNotNull { byKey[it] }
    }

    /**
     * The apps that are opened the most.
     */
    private fun mostUsedApps(apps: List<AppEntry>): List<AppEntry> {
        val byKey = apps.associateBy { it.key }
        return launchStore.mostUsed().mapNotNull { byKey[it] }
    }

    /**
     * The home screens that were saved automatically, the newest first.
     */
    fun snapshots(): List<LayoutSnapshots.Snapshot> = snapshotStore.load()

    /**
     * Saves the home screen right now, so it can be brought back later.
     */
    fun saveSnapshotNow() {
        snapshotStore.save(exportLayout(), System.currentTimeMillis())
        _state.update { it.copy(snapshots = snapshotStore.load()) }
        toast(R.string.snapshot_saved)
    }

    /**
     * Puts a saved home screen back.
     */
    fun restoreSnapshot(timestamp: Long) {
        val snapshot = snapshotStore.load().firstOrNull { it.timestamp == timestamp } ?: return
        importLayout(snapshot.layout)
        toast(R.string.snapshot_restored)
    }

    /**
     * The version of the launcher that is running.
     */
    fun appVersion(): String = runCatching {
        getApplication<Application>()
            .packageManager
            .getPackageInfo(getApplication<Application>().packageName, 0)
            .versionName
    }.getOrNull().orEmpty()

    /**
     * Looks for a newer version of the launcher on GitHub.
     */
    suspend fun fetchLatestRelease(): ReleaseInfo? = withContext(Dispatchers.IO) {
        val text = runCatching {
            java.net.URL(RELEASE_FEED).openConnection().apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/vnd.github+json")
            }.getInputStream().bufferedReader().use { it.readText() }
        }.getOrNull() ?: return@withContext null
        ReleaseInfo.parse(text)
    }

    /**
     * Looks for a newer version of the launcher and remembers it when there is one.
     */
    fun checkForUpdates() {
        viewModelScope.launch {
            val release = fetchLatestRelease()
            val current = appVersion()
            _state.update {
                it.copy(
                    appVersion = appVersion(),
                    availableUpdate = if (release != null && release.isNewerThan(current)) {
                        release
                    } else {
                        null
                    }
                )
            }
        }
    }

    /** Forgets the newer version, for example when the user says no. */
    fun clearUpdate() {
        _state.update { it.copy(availableUpdate = null) }
    }

    /**
     * Remembers that the user has seen what is new in this version.
     */
    fun markVersionSeen() {
        val version = appVersion()
        if (version.isEmpty()) return
        if (_state.value.settings.lastSeenVersion == version) return
        updateSettings { it.copy(lastSeenVersion = version) }
    }

    /**
     * The group every app belongs to in the app library.
     */
    private suspend fun libraryCategories(apps: List<AppEntry>): Map<String, String> {
        val games = repository.gamePackages()
        val social = apps.filter { it.isSocialApp() }.map { it.packageName }.toSet()
        return apps.associate { entry ->
            entry.packageName to LibraryCategories.categoryOf(
                packageName = entry.packageName,
                label = entry.label,
                gamePackages = games,
                socialPackages = social,
            )
        }
    }

    /**
     * A quick action the user made, on the home screen.
     */
    private fun resolveCustomEntry(key: String): AppEntry? {
        val id = key.removePrefix(AppEntry.CUSTOM_PREFIX)
        val shortcut = customShortcutStore.load().firstOrNull { it.id == id } ?: return null
        return AppEntry(
            key = key,
            label = shortcut.label,
            packageName = "",
            componentName = ComponentName("custom", id),
            customShortcutId = id,
        )
    }

    /**
     * A quick action that was pinned to the home screen. It wears the name of the
     * shortcut and launches that shortcut, not the app.
     */
    private fun resolveShortcutEntry(key: String): AppEntry? {
        val rest = key.removePrefix(AppEntry.SHORTCUT_PREFIX)
        val separator = rest.indexOf(':')
        if (separator < 0) return null
        val packageName = rest.substring(0, separator)
        val shortcutId = rest.substring(separator + 1)
        val shortcut = _shortcutCache.value[packageName]
            ?.firstOrNull { it.id == shortcutId } ?: return null
        return AppEntry(
            key = key,
            label = shortcut.longLabel.ifBlank { shortcut.label },
            packageName = packageName,
            componentName = ComponentName(packageName, ""),
            shortcutId = shortcutId,
        )
    }

    /**
     * A second icon of an app: the app itself with another name, one of its quick
     * actions, or a website.
     */
    private fun resolvePairEntry(key: String): AppEntry? {
        val id = key.removePrefix(AppEntry.PAIR_PREFIX)
        val pair = appPairStore.load().firstOrNull { it.id == id } ?: return null
        return AppEntry(
            key = key,
            label = pair.label,
            packageName = pair.packageName,
            componentName = ComponentName(pair.packageName, ""),
            pairId = pair.id,
        )
    }

    /**
     * The pair behind a home icon, if the icon is a second icon of an app.
     */
    fun pairFor(entry: AppEntry): AppPair? {
        val id = entry.pairId ?: return null
        return appPairStore.load().firstOrNull { it.id == id }
    }

    /**
     * Makes a second icon of an app and puts it on the home screen.
     */
    fun createPair(
        label: String,
        packageName: String,
        target: AppPair.Target,
    ) {
        val name = cleanName(label)
        if (name.isBlank()) return
        val pair = AppPair(
            id = "p" + System.currentTimeMillis(),
            packageName = packageName,
            label = name,
            target = target,
        )
        appPairStore.save(appPairStore.load() + pair)
        val key = AppEntry.pairKey(pair.id)
        if (!_state.value.pinned.map { it.key }.contains(key)) {
            pinnedStore.save(_state.value.pinned.map { it.key } + key)
        }
        toast(R.string.pair_created)
        refresh()
    }

    /** Takes a second icon off the home screen and forgets it. */
    fun removePair(entry: AppEntry) {
        val id = entry.pairId ?: return
        appPairStore.save(appPairStore.load().filter { it.id != id })
        pinnedStore.save(_state.value.pinned.map { it.key }.filter { it != entry.key })
        refresh()
    }

    /**
     * The quick actions of an app that should be shown: the ones the user picked, or
     * all of them when the user did not choose.
     */
    fun selectedShortcuts(packageName: String, all: List<AppShortcut>): List<AppShortcut> {
        val chosen = shortcutSelection.selection(packageName) ?: return all
        val byId = all.associateBy { it.id }
        return chosen.mapNotNull { byId[it] }
    }

    /**
     * Saves which quick actions of an app are shown in the long-press menu.
     */
    fun saveShortcutSelection(packageName: String, ids: List<String>) {
        shortcutSelection.save(packageName, ids)
        refresh()
    }

    /**
     * The apps and the folders, as they can be searched. A folder also matches when
     * one of the apps inside it matches.
     */
    fun searchEntries(): List<AppEntry> {
        val apps = _state.value.apps
        val folders = _state.value.folders
        val byKey = apps.associateBy { it.key }
        return apps + folders.map { folder ->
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

    /**
     * The quick actions an app has, for the editor: the ones the user picked, or all
     * of them when the user did not choose.
     */
    fun shortcutSelectionForEditor(packageName: String, all: List<AppShortcut>): List<String> =
        shortcutSelection.selection(packageName) ?: all.map { it.id }

    /**
     * The welcome flow is done: the apps the user picked go on the home screen.
     */
    fun finishOnboarding(pickedKeys: Set<String>) {
        val apps = _state.value.apps.filter { it.key in pickedKeys }
        if (apps.isNotEmpty()) {
            pinnedStore.save(apps.map { it.key })
        }
        updateSettings { it.copy(onboardingDone = true) }
        refresh()
    }

    /**
     * A quick action the user made. It lands on the home screen right away.
     */
    fun createCustomShortcut(label: String, kind: CustomShortcut.Kind, value: String) {
        val name = cleanName(label)
        if (name.isBlank()) return
        val shortcut = CustomShortcut(
            id = "c" + System.currentTimeMillis(),
            label = name,
            kind = kind,
            value = cleanName(value),
        )
        customShortcutStore.save(customShortcutStore.load() + shortcut)
        val key = AppEntry.customKey(shortcut.id)
        if (!_state.value.pinned.map { it.key }.contains(key)) {
            pinnedStore.save(_state.value.pinned.map { it.key } + key)
        }
        toast(R.string.shortcut_created)
        refresh()
    }

    /** Takes a quick action the user made off the home screen and forgets it. */
    fun removeCustomShortcut(entry: AppEntry) {
        val id = entry.customShortcutId ?: return
        customShortcutStore.save(customShortcutStore.load().filter { it.id != id })
        pinnedStore.save(_state.value.pinned.map { it.key }.filter { it != entry.key })
        refresh()
    }

    /**
     * Takes an app off the home screen but leaves the empty cell behind, the way iOS
     * does it. Another icon can be dropped into the hole later.
     */
    fun leaveSpace(entry: AppEntry) {
        val keys = _state.value.pinned.map { it.key }.toMutableList()
        val index = keys.indexOf(entry.key)
        if (index < 0) return
        captureUndo(R.string.undo_removed_from_home)
        keys[index] = AppEntry.gapKey("g" + System.currentTimeMillis())
        pinnedStore.save(keys)
        refresh()
    }

    /** Puts a quick action on the home screen as an icon of its own. */
    fun pinShortcut(shortcut: AppShortcut) {
        val key = AppEntry.shortcutKey(shortcut.packageName, shortcut.id)
        val keys = _state.value.pinned.map { it.key }
        if (keys.contains(key)) {
            toast(R.string.already_on_home)
            return
        }
        captureUndo(R.string.undo_pinned_shortcut)
        pinnedStore.save(keys + key)
        toast(R.string.shortcut_pinned)
        refresh()
    }

    /**
     * Puts the apps of the home screen into folders, by group: games, Google apps and
     * photos. Nothing is lost, and the whole tidy up can be taken back.
     */
    fun tidyHome() {
        viewModelScope.launch {
        val pinned = _state.value.pinned
        val games = repository.gamePackages()
        val byCategory = pinned
            .filter { !it.isFolder && !it.isGap }
            .groupBy { HomeCategories.categoryOf(it.packageName, games) }
        val folders = _state.value.folders.toMutableList()
        val keys = pinned.map { it.key }.toMutableList()
        val stamp = System.currentTimeMillis()
        var created = 0
        byCategory.forEach { (category, members) ->
            val name = category ?: return@forEach
            if (members.size < 2) return@forEach
            val memberKeys = members.map { it.key }
            val id = "f" + stamp + "_" + created++
            folders.add(Folder(id = id, name = name, memberKeys = memberKeys))
            val firstIndex = keys.indexOf(memberKeys.first())
            if (firstIndex >= 0) {
                keys.removeAll(memberKeys.toSet())
                keys.add(firstIndex.coerceAtMost(keys.size), Folder.keyOf(id))
            }
        }
        if (created == 0) {
            toast(R.string.tidy_nothing)
            return@launch
        }
        captureUndo(R.string.undo_tidied)
        folderStore.save(folders)
        pinnedStore.save(keys)
        toast(R.string.tidied)
        refresh()
        }
    }

    /** Takes several apps off the home screen at once. */
    fun removeManyFromHome(keys: Set<String>) {
        if (keys.isEmpty()) return
        captureUndo(R.string.undo_removed_from_home)
        pinnedStore.save(_state.value.pinned.map { it.key }.filter { it !in keys })
        refresh()
    }

    /** Puts several apps into a folder at once. */
    fun moveManyToFolder(folderId: String, apps: List<AppEntry>) {
        if (apps.isEmpty()) return
        val folder = _state.value.folders.firstOrNull { it.id == folderId } ?: return
        captureUndo(R.string.undo_moved_to_folder)
        val members = folder.memberKeys + apps.map { it.key }
        folderStore.save(
            _state.value.folders.map {
                if (it.id == folderId) it.copy(memberKeys = members) else it
            }
        )
        val removed = apps.map { it.key }.toSet()
        pinnedStore.save(_state.value.pinned.map { it.key }.filter { it !in removed })
        refresh()
    }

    /** The home screen as a text file, so it can be backed up or moved. */
    fun exportLayout(): String = LayoutBackup.export(
        pinnedKeys = _state.value.pinned.map { it.key },
        folders = _state.value.folders,
        labels = labelStore.load(),
        hiddenKeys = _state.value.hiddenKeys,
    )

    /** Puts a backup file back on the home screen. */
    fun importLayout(json: String) {
        val backup = LayoutBackup.import(json)
        if (backup == null) {
            toast(R.string.backup_failed)
            return
        }
        captureUndo(R.string.undo_imported)
        pinnedStore.save(backup.pinnedKeys)
        folderStore.save(backup.folders)
        labelStore.save(backup.labels)
        settingsStore.saveHidden(backup.hiddenKeys.toSet())
        toast(R.string.backup_restored)
        refresh()
    }

    /** Copies the picked picture into the launcher and uses it as the background. */
    fun setWallpaper(uri: Uri) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val file = File(app.filesDir, "wallpaper.jpg")
            val copied = runCatching {
                app.contentResolver.openInputStream(uri)?.use { input ->
                    file.outputStream().use { output -> input.copyTo(output) }
                }
            }.isSuccess
            if (!copied) {
                toast(R.string.wallpaper_failed)
                return@launch
            }
            updateSettings { it.copy(wallpaperPath = file.absolutePath) }
        }
    }

    /** Goes back to the wallpaper of the phone. */
    fun clearWallpaper() {
        updateSettings { it.copy(wallpaperPath = null) }
    }

    private fun cleanName(name: String): String =
        name.trim().replace('\t', ' ').replace('\n', ' ').replace('\r', ' ')

    /**
     * Decodes every icon in the background with bounded parallelism, so scrolling the
     * drawer never has to decode on demand. Cached icons make later refreshes free.
     */
    private fun prewarmIcons(apps: List<AppEntry>, visible: List<AppEntry>) {
        if (preloadJob?.isActive == true) return
        preloadJob = viewModelScope.launch {
            val dispatcher = Dispatchers.IO.limitedParallelism(ICON_PRELOAD_PARALLELISM)
            // What is on screen right now comes first.
            visible.forEach { entry ->
                launch(dispatcher) { runCatching { repository.loadIcon(entry) } }
            }
            // The rest warms up in the background, so the app library opens instantly
            // without the first frame paying for it.
            delay(1200)
            apps.forEach { entry ->
                launch(dispatcher) { runCatching { repository.loadIcon(entry) } }
            }
        }
    }

    /**
     * A custom dock is honoured first; missing slots are topped up from the auto-resolved
     * app, so the dock always has exactly one entry per grid column.
     */
    private suspend fun resolveDock(
        apps: List<AppEntry>,
        pinned: List<AppEntry>,
        savedKeys: List<String>,
        settings: LauncherSettings,
    ): List<AppEntry> {
        val columns = settings.gridColumns
        val auto = repository.dockApps(apps, pinned, columns)
        if (savedKeys.isEmpty()) return auto

        val byKey = apps.associateBy { it.key }
        val curated = savedKeys.mapNotNull { byKey[it] }.distinct().toMutableList()
        auto.forEach { candidate ->
            if (curated.size < columns && curated.none { it.key == candidate.key }) {
                curated.add(candidate)
            }
        }
        return curated.take(columns)
    }

    /**
     * Social media apps are always pinned and always sit at the front of the home
     * screen, so page one starts with the apps you actually talk to people on. The
     * order inside each group is untouched, so a manual drag still counts. Apps that
     * live in a folder are left alone: they are already on the home screen.
     */
    private fun socialsFirst(
        apps: List<AppEntry>,
        pinned: List<AppEntry>,
        settings: LauncherSettings,
        inFolders: Set<String>,
    ): List<AppEntry> {
        if (!settings.keepSocialsFirst) return pinned
        val pinnedKeys = pinned.mapTo(mutableSetOf()) { it.key }
        val missing = apps.filter {
            it.isSocialApp() && it.key !in pinnedKeys && it.key !in inFolders
        }
        return HomeOrdering.socialsFirst(pinned, missing) { it.isSocialApp() }
    }

    /** Persists a new home-grid order after a drag, or after sorting. */
    fun reorderPins(order: List<AppEntry>) {
        if (order.map { it.key } == _state.value.pinned.map { it.key }) return
        pinnedStore.save(order.map { it.key })
        _state.update {
            it.copy(
                pinned = order,
                pinnedKeys = order.mapTo(mutableSetOf()) { entry -> entry.key },
            )
        }
    }

    fun sortPinsAlphabetically() {
        val current = _state.value
        val sorted = if (current.settings.keepSocialsFirst) {
            // Social apps keep the front of the home screen; the rest is sorted A-Z.
            val (socials, others) = current.pinned.partition { it.isSocialApp() }
            socials + others.sortedBy { it.label.lowercase() }
        } else {
            current.pinned.sortedBy { it.label.lowercase() }
        }
        reorderPins(sorted)
        toast(R.string.sorted_home)
    }

    /**
     * Drops [entry] onto dock slot [slot]. If the app is already on the dock, the two
     * slots swap instead of duplicating it.
     */
    fun setDockSlot(slot: Int, entry: AppEntry) {
        val current = _state.value
        val dock = HomeOrdering.dockSwap(current.dock, slot, entry) { a, b -> a.key == b.key }
        if (dock == current.dock) return
        pinnedStore.saveDock(dock.map { it.key })
        _state.update {
            it.copy(dock = dock, dockKeys = dock.map { app -> app.key })
        }
        toast(R.string.added_dock)
    }

    fun reorderDock(order: List<AppEntry>) {
        if (order.map { it.key } == _state.value.dock.map { it.key }) return
        pinnedStore.saveDock(order.map { it.key })
        _state.update {
            it.copy(dock = order, dockKeys = order.map { app -> app.key })
        }
    }

    fun togglePin(entry: AppEntry) {
        val current = _state.value
        val adding = entry.key !in current.pinnedKeys
        if (adding && current.pinned.size >= current.settings.maxPinned) {
            toast(R.string.home_full)
            return
        }
        val updated = if (adding) current.pinned + entry else current.pinned - entry
        val ordered = socialsFirst(
            current.apps,
            updated,
            current.settings,
            current.folders.flatMap { it.memberKeys }.toSet(),
        )
        pinnedStore.save(ordered.map { it.key })
        _state.update {
            it.copy(
                pinned = ordered,
                pinnedKeys = ordered.mapTo(mutableSetOf()) { pinned -> pinned.key },
            )
        }
        toast(if (adding) R.string.added_home else R.string.removed_home)
    }

    fun toggleHidden(entry: AppEntry) {
        val current = _state.value
        val hiding = entry.key !in current.hiddenKeys
        val updated = if (hiding) current.hiddenKeys + entry.key else current.hiddenKeys - entry.key
        if (hiding) captureUndo(R.string.undo_app_hidden)
        settingsStore.saveHidden(updated)
        _state.update { it.copy(hiddenKeys = updated) }
        toast(if (hiding) R.string.app_hidden else R.string.app_unhidden)
    }

    fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        val updated = transform(_state.value.settings)
        settingsStore.save(updated)
        val current = _state.value
        viewModelScope.launch {
            val dock = resolveDock(current.apps, current.pinned, pinnedStore.loadDock(), updated)
            // Switching the social-first setting re-sorts the home screen right away.
            val ordered = socialsFirst(
                current.apps,
                current.pinned,
                updated,
                current.folders.flatMap { it.memberKeys }.toSet(),
            )
            if (ordered.map { it.key } != current.pinned.map { it.key }) {
                pinnedStore.save(ordered.map { it.key })
            }
            _state.update {
                it.copy(
                    settings = updated,
                    dock = dock,
                    dockKeys = dock.map { app -> app.key },
                    pinned = ordered,
                    pinnedKeys = ordered.mapTo(mutableSetOf()) { entry -> entry.key },
                )
            }
        }
    }

    fun launch(entry: AppEntry) {
        // Nothing that happens while an app is opened may take the launcher down,
        // so the whole way is guarded.
        val reason = try {
            // A second icon opens what it was made for.
            val pair = pairFor(entry)
            if (pair != null) {
                repository.launchPair(pair)
            } else {
                repository.launch(entry)
            }
        } catch (error: Throwable) {
            Log.e(TAG, "Could not open " + entry.label, error)
            LoadError.describe(error)
        }
        // An app that does not open says so, instead of the launcher looking like
        // it did nothing.
        if (reason != null) {
            _state.update { it.copy(launchErrorApp = entry.label, launchError = reason) }
        }
    }

    /** The crash notice has been read, so it does not come back. */
    fun clearCrashNotice() {
        crashTracker.clearCrashNotice()
        _state.update { it.copy(crashNotice = false) }
    }

    /** Forgets the failed start, so the message goes away. */
    fun clearLaunchError() {
        _state.update { it.copy(launchError = "", launchErrorApp = "") }
    }

    /**
     * The screen of the launcher, so an app is started from it and comes to the
     * front the way the user expects.
     */
    fun attachActivity(context: Context) {
        repository.activityContext = context
    }

    /** The screen is gone again. */
    fun detachActivity() {
        repository.activityContext = null
    }

    fun openAppInfo(entry: AppEntry) = repository.openAppInfo(entry)

    fun uninstall(entry: AppEntry) = repository.uninstall(entry)

    suspend fun loadIcon(entry: AppEntry): ImageBitmap? = repository.loadIcon(entry)

    /**
     * Loads the shortcuts the app publishes, so the long-press menu can offer them
     * the way iOS offers quick actions.
     */
    fun loadShortcuts(packageName: String) {
        viewModelScope.launch {
            val loaded = if (packageName.isEmpty()) {
                emptyList()
            } else {
                repository.loadShortcuts(packageName)
            }
            _shortcuts.value = loaded
            if (packageName.isNotEmpty()) {
                _shortcutCache.update { it + (packageName to loaded) }
            }
            _state.update { it.copy(shortcuts = loaded) }
        }
    }

    /** Starts a shortcut of an app. */
    fun launchShortcut(shortcut: AppShortcut) {
        val intent = shortcut.intent ?: return
        runCatching {
            getApplication<Application>()
                .startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    /**
     * Moves an icon on the home screen by a number of slots. This is what the
     * TalkBack actions use, so the grid can be rearranged without a drag.
     */
    fun moveHome(entry: AppEntry, direction: MoveDirection) {
        val snapshot = _state.value
        val current = snapshot.pinned
        val from = current.indexOfFirst { it.key == entry.key }
        if (from < 0 || current.size < 2) return
        val columns = snapshot.settings.gridColumns.coerceAtLeast(1)
        val reordered = HomeOrdering.moveWithin(current, from, columns, direction)
        if (reordered == current) return
        pinnedStore.save(reordered.map { it.key })
        _state.update {
            it.copy(
                pinned = reordered,
                pinnedKeys = reordered.mapTo(mutableSetOf()) { item -> item.key },
            )
        }
    }

    private fun toast(resId: Int) {
        Toast.makeText(getApplication(), resId, Toast.LENGTH_SHORT).show()
    }

    companion object {
        /** The name that shows up in the log when something goes wrong. */
        private const val TAG = "GlassLauncher"

        /** Where the launcher looks for a newer version of itself. */
        private const val RELEASE_FEED =
            "https://raw.githubusercontent.com/benjiecaranoo/glass-launcher/main/latest.json"

        /** The folder grid is four columns wide. */
        private const val FOLDER_COLUMNS = 4
        private const val ICON_PRELOAD_PARALLELISM = 4
        /** A day between two automatic saves of the home screen. */
        private const val SNAPSHOT_INTERVAL_MS = 20L * 60L * 60L * 1000L

        /** How many home icons are decoded up front, because they are on screen. */
        private const val HOME_VISIBLE = 20
        /** How many apps fill the home screen on the very first start. */
        private const val INITIAL_PINS = 60
    }
}
