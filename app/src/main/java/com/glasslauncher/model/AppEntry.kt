package com.glasslauncher.model

import android.content.ComponentName

/**
 * One launchable activity. [key] is stable across restarts, so it doubles as the
 * identity used for pinning, hiding and list keys.
 *
 * A folder on the home screen is represented by the same type with [isFolder] set:
 * it has no component of its own and carries its apps in [folderMembers].
 *
 * An empty cell the user left behind is represented by [isGap], and a quick action
 * pinned to the home screen by [shortcutId].
 */
data class AppEntry(
    val key: String,
    val label: String,
    val packageName: String,
    val componentName: ComponentName,
    /** True for the synthetic entry that stands for a folder. */
    val isFolder: Boolean = false,
    /** The apps inside a folder, resolved when the home screen is built. */
    val folderMembers: List<AppEntry> = emptyList(),
    /** The name the system gave the app, kept so a custom name can be undone. */
    val defaultLabel: String = label,
    /** True for an empty cell on the home screen. */
    val isGap: Boolean = false,
    /** Set when the entry stands for a quick action of an app. */
    val shortcutId: String? = null,
    /** Set when the entry stands for a quick action the user made. */
    val customShortcutId: String? = null,
    /** Set when the entry stands for a second icon of an app. */
    val pairId: String? = null,
) {
    val searchKey: String get() = label.lowercase()

    companion object {
        /** The key of an empty cell. */
        const val GAP_PREFIX = "gap:"

        /** The key of a quick action that was pinned to the home screen. */
        const val SHORTCUT_PREFIX = "shortcut:"

        /** The key of a quick action the user made. */
        const val CUSTOM_PREFIX = "custom:"

        /** The key of a second icon of an app. */
        const val PAIR_PREFIX = "pair:"

        fun isGapKey(key: String): Boolean = key.startsWith(GAP_PREFIX)

        fun isShortcutKey(key: String): Boolean = key.startsWith(SHORTCUT_PREFIX)

        fun isCustomKey(key: String): Boolean = key.startsWith(CUSTOM_PREFIX)

        fun isPairKey(key: String): Boolean = key.startsWith(PAIR_PREFIX)

        fun pairKey(id: String): String = PAIR_PREFIX + id

        fun customKey(id: String): String = CUSTOM_PREFIX + id

        fun gapKey(id: String): String = GAP_PREFIX + id

        fun shortcutKey(packageName: String, shortcutId: String): String =
            SHORTCUT_PREFIX + packageName + ":" + shortcutId
    }
}
