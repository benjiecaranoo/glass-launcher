package com.glasslauncher.data

import android.content.Context

/**
 * Stores the names the user gave to apps, so a home screen icon can say "Work" while
 * the app itself still calls itself something else.
 */
class LabelStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): Map<String, String> = prefs.getString(KEY_LABELS, "")
        .orEmpty()
        .split('\n')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { line ->
            val parts = line.split('\t')
            if (parts.size < 2) return@mapNotNull null
            parts[0] to parts[1]
        }
        .toMap()

    fun save(labels: Map<String, String>) {
        prefs.edit().putString(
            KEY_LABELS,
            labels.entries.joinToString("\n") { (pkg, label) ->
                pkg + "\t" + label
            },
        ).apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val PREFS_NAME = "launcher_labels"
        const val KEY_LABELS = "labels"
    }
}
