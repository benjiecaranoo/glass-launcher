package com.glasslauncher.data

import android.content.Context

/**
 * Keeps the badge counts across restarts, so the home screen shows them right away
 * instead of waiting for the notification listener to connect.
 */
class BadgeStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): Map<String, Int> = prefs.getString(KEY_COUNTS, "")
        .orEmpty()
        .split('\n')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { line ->
            val parts = line.split('\t')
            if (parts.size < 2) return@mapNotNull null
            val count = parts[1].toIntOrNull() ?: return@mapNotNull null
            parts[0] to count
        }
        .toMap()

    fun save(counts: Map<String, Int>) {
        prefs.edit().putString(
            KEY_COUNTS,
            counts.entries.joinToString("\n") { (packageName, count) ->
                packageName + "\t" + count
            },
        ).apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val PREFS_NAME = "launcher_badges"
        const val KEY_COUNTS = "counts"
    }
}
