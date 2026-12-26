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
    }

    /** The apps that were opened last, the newest first. */
    fun load(): List<String> = prefs.getString(KEY, "")
        .orEmpty()
        .split('\n')
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    fun clear() {
        prefs.edit().remove(KEY).commit()
    }

    private companion object {
        const val PREFS_NAME = "glass_launcher_recent"
        const val KEY = "recent_apps"
        const val MAX = 24
    }
}
