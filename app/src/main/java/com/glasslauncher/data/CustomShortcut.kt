package com.glasslauncher.data

import android.content.Context

/**
 * A shortcut the user made themselves: open a website, open a settings page, take a
 * photo or call a number. It lives on the home screen like an app.
 */
data class CustomShortcut(
    val id: String,
    val label: String,
    val kind: Kind,
    val value: String,
) {
    /** What the shortcut can do. */
    enum class Kind {
        /** Opens a website. */
        WEBSITE,

        /** Opens a page of the system settings. */
        SETTINGS,

        /** Opens the camera. */
        CAMERA,

        /** Opens the dialler with a number. */
        CALL,
    }
}

/** Keeps the quick actions the user made. */
class CustomShortcutStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): List<CustomShortcut> = prefs.getString(KEY, "")
        .orEmpty()
        .split('\n')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { line ->
            val parts = line.split('\t')
            if (parts.size < 4) return@mapNotNull null
            val kind = CustomShortcut.Kind.entries.firstOrNull { it.name == parts[2] }
                ?: return@mapNotNull null
            CustomShortcut(
                id = parts[0],
                label = parts[1],
                kind = kind,
                value = parts[3],
            )
        }

    fun save(shortcuts: List<CustomShortcut>) {
        prefs.edit().putString(
            KEY,
            shortcuts.joinToString("\n") { shortcut ->
                listOf(
                    shortcut.id,
                    shortcut.label,
                    shortcut.kind.name,
                    shortcut.value,
                ).joinToString("\t")
            },
        ).commit()
    }

    fun clear() {
        prefs.edit().remove(KEY).commit()
    }

    private companion object {
        const val PREFS_NAME = "glass_launcher_shortcuts"
        const val KEY = "custom_shortcuts"
    }
}
