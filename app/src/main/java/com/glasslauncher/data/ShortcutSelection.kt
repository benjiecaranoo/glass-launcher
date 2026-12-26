package com.glasslauncher.data

import android.content.Context

/**
 * Which quick actions of an app are shown in the long-press menu, and in what order.
 * An app that publishes ten quick actions can be trimmed down to the two that are
 * actually used.
 */
class ShortcutSelection(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /**
     * The ids of the quick actions to show for [packageName], or null when the app
     * should show all of them.
     */
    fun selection(packageName: String): List<String>? {
        val line = prefs.getString(KEY, null)
            ?.split('\n')
            ?.firstOrNull { it.startsWith("$packageName\t") }
            ?: return null
        val ids = line.substringAfter('\t').split(',').map { it.trim() }.filter { it.isNotEmpty() }
        return ids
    }

    /** Saves the quick actions to show for [packageName]. An empty list shows none. */
    fun save(packageName: String, ids: List<String>) {
        val lines = prefs.getString(KEY, "")
            .orEmpty()
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("$packageName\t") }
            .toMutableList()
        lines.add("$packageName\t" + ids.joinToString(","))
        prefs.edit().putString(KEY, lines.joinToString("\n")).commit()
    }

    /** Forgets the choice for [packageName], so all its quick actions are shown again. */
    fun clear(packageName: String) {
        val lines = prefs.getString(KEY, "")
            .orEmpty()
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("$packageName\t") }
        prefs.edit().putString(KEY, lines.joinToString("\n")).commit()
    }

    private companion object {
        const val PREFS_NAME = "glass_launcher_shortcut_selection"
        const val KEY = "selections"
    }
}
