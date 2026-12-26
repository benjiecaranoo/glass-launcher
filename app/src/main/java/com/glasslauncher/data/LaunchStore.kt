package com.glasslauncher.data

import android.content.Context

/**
 * Which apps were opened last. The launcher knows every launch itself, so the list
 * is kept here without asking for any permission.
 */
class LaunchStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Remembers that an app was opened, so it comes to the top of the list. */
    fun record(key: String) {
        if (key.isEmpty()) return
        val keys = load().toMutableList()
        keys.remove(key)
        keys.add(0, key)
        while (keys.size > MAX) keys.removeAt(keys.size - 1)
        prefs.edit().putString(KEY, keys.joinToString("\n")).commit()
        val counts = counts().toMutableMap()
        counts[key] = (counts[key] ?: 0) + 1
        prefs.edit().putString(KEY_COUNTS, counts.entries.joinToString("\n") { it.key + "=" + it.value }).commit()
    }

    /** The apps that were opened last, the newest first. */
    fun load(): List<String> = prefs.getString(KEY, "")
        .orEmpty()
        .split('\n')
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    /** How often every app was opened. */
    fun counts(): Map<String, Int> = prefs.getString(KEY_COUNTS, "")
        .orEmpty()
        .split('\n')
        .mapNotNull { line ->
            val parts = line.trim().split('=')
            if (parts.size != 2) null
            val count = parts[1].toIntOrNull() ?: return@mapNotNull null
            parts[0] to count
        }
        .toMap()

    /** The apps that were opened most, the busiest first. */
    fun mostUsed(limit: Int = 6): List<String> = counts()
        .entries
        .sortedByDescending { it.value }
        .map { it.key }
        .take(limit)

    fun clear() {
        prefs.edit().remove(KEY).remove(KEY_COUNTS).commit()
    }

    private companion object {
        const val PREFS_NAME = "glass_launcher_recent"
        const val KEY = "recent_apps"
        const val KEY_COUNTS = "launch_counts"
        const val MAX = 24
    }
}
