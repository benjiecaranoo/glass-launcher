package com.glasslauncher

import com.glasslauncher.data.AppShortcut
import com.glasslauncher.data.RecentApp
import com.glasslauncher.data.Folder
import com.glasslauncher.data.LauncherSettings
import com.glasslauncher.data.LayoutSnapshots
import com.glasslauncher.data.ReleaseInfo
import com.glasslauncher.model.AppEntry

data class LauncherUiState(
    val apps: List<AppEntry> = emptyList(),
    val pinned: List<AppEntry> = emptyList(),
    val pinnedKeys: Set<String> = emptySet(),
    val hiddenKeys: Set<String> = emptySet(),
    val dock: List<AppEntry> = emptyList(),
    val dockKeys: List<String> = emptyList(),
    /** The folders on the home screen. */
    val folders: List<Folder> = emptyList(),
    val settings: LauncherSettings = LauncherSettings(),
    val isLoading: Boolean = true,
    /** True after repeated crashes: the launcher starts in its stripped down mode. */
    val safeMode: Boolean = false,
    /** True when the installed apps could not be read at all. */
    val loadFailed: Boolean = false,
    /** What went wrong when the app list could not be read. */
    val loadError: String = "",
    /** The reason of the last crash, so the launcher can say what happened. */
    val crashReason: String = "",
    /** The place of the last crash. */
    val crashTrace: String = "",
    /** True when the launcher crashed since the last time the user read about it. */
    val crashNotice: Boolean = false,
    /** The app that could not be opened. */
    val launchErrorApp: String = "",
    /** The reason the app could not be opened. */
    val launchError: String = "",
    /** How many crashes have been counted, and when the last one happened. */
    val crashCount: Int = 0,
    val lastCrashAt: Long = 0L,
    val isDefaultLauncher: Boolean = true,
    /** The quick actions of the app whose long-press menu is open. */
    val shortcuts: List<AppShortcut> = emptyList(),
    /** The apps that were opened last, the newest first. */
    val recentKeys: List<String> = emptyList(),
    /** The apps that were opened last, with the time they were opened. */
    val recentApps: List<RecentApp> = emptyList(),
    /** The group every app belongs to in the app library. */
    val libraryCategories: Map<String, String> = emptyMap(),
    /** The apps that fit the hour of the day. */
    val suggestedApps: List<AppEntry> = emptyList(),
    /** The apps that are opened the most. */
    val mostUsedApps: List<AppEntry> = emptyList(),
    /** The home screens that were saved automatically. */
    val snapshots: List<LayoutSnapshots.Snapshot> = emptyList(),
    /** A newer version of the launcher, when one was found. */
    val availableUpdate: ReleaseInfo? = null,
    /** The version of the launcher that is running. */
    val appVersion: String = "",
)
