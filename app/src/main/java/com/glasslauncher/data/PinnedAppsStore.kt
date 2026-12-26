package com.glasslauncher.data

import android.content.Context

/** Persists the ordered home pins and the user-edited dock. Keys never contain a newline. */
class PinnedAppsStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): List<String> = prefs.getString(KEY_PINS, "")
        .orEmpty()
        .split('\n')
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    fun save(keys: List<String>) {
        prefs.edit().putString(KEY_PINS, keys.joinToString("\n")).commit()
    }

    /** Empty list means "no custom dock": fall back to the auto-resolved one. */
    fun loadDock(): List<String> = prefs.getString(KEY_DOCK, "")
        .orEmpty()
        .split('\n')
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    fun saveDock(keys: List<String>) {
        prefs.edit().putString(KEY_DOCK, keys.joinToString("\n")).commit()
    }

    /** Wipes the home layout back to factory defaults. */
    fun clear() {
        prefs.edit().clear().commit()
    }

    /** True once the first-launch home population has happened. */
    fun isPinsInitialized(): Boolean = prefs.getBoolean(KEY_PINS_INIT, false)

    fun markPinsInitialized() {
        prefs.edit().putBoolean(KEY_PINS_INIT, true).commit()
    }

    private companion object {
        const val PREFS_NAME = "clean_launcher"
        const val KEY_PINS = "home_pins"
        const val KEY_DOCK = "dock_apps"
        const val KEY_PINS_INIT = "pins_initialized"
    }
}
