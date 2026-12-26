package com.glasslauncher.data

import android.content.Context
import com.glasslauncher.ui.theme.IconSize

data class LauncherSettings(
    val gridColumns: Int = 4,
    val iconSize: IconSize = IconSize.MEDIUM,
    val showLabels: Boolean = true,
    val showClock: Boolean = true,
    val lightTheme: Boolean = false,
    /** Social media apps stay pinned and keep the first home page for themselves. */
    val keepSocialsFirst: Boolean = true,
    /** A picture of the user, used as the background of the home screen. */
    val wallpaperPath: String? = null,
    /** Whether the icons of an installed icon pack are used. */
    val useIconPack: Boolean = false,
    /** Turns the wobble, the magnification and the parallax off. */
    val reduceMotion: Boolean = false,
) {
    /** Home pages scroll horizontally, so pins are effectively uncapped. */
    val maxPinned: Int get() = 240

    companion object {
        const val MAX_ROWS = 5
    }
}

/** Persists appearance settings and the set of apps hidden from the drawer. */
class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): LauncherSettings = LauncherSettings(
        gridColumns = prefs.getInt(KEY_COLUMNS, 4).coerceIn(3, 5),
        iconSize = IconSize.fromName(prefs.getString(KEY_ICON_SIZE, null)),
        showLabels = prefs.getBoolean(KEY_LABELS, true),
        showClock = prefs.getBoolean(KEY_CLOCK, true),
        lightTheme = prefs.getBoolean(KEY_LIGHT, false),
        keepSocialsFirst = prefs.getBoolean(KEY_SOCIALS_FIRST, true),
        wallpaperPath = prefs.getString(KEY_WALLPAPER, null)?.takeIf { it.isNotBlank() },
        useIconPack = prefs.getBoolean(KEY_ICON_PACK, false),
        reduceMotion = prefs.getBoolean(KEY_REDUCE_MOTION, false),
    )

    fun save(settings: LauncherSettings) {
        prefs.edit()
            .putInt(KEY_COLUMNS, settings.gridColumns)
            .putString(KEY_ICON_SIZE, settings.iconSize.name)
            .putBoolean(KEY_LABELS, settings.showLabels)
            .putBoolean(KEY_CLOCK, settings.showClock)
            .putBoolean(KEY_LIGHT, settings.lightTheme)
            .putBoolean(KEY_SOCIALS_FIRST, settings.keepSocialsFirst)
            .putString(KEY_WALLPAPER, settings.wallpaperPath)
            .putBoolean(KEY_ICON_PACK, settings.useIconPack)
            .putBoolean(KEY_REDUCE_MOTION, settings.reduceMotion)
            .apply()
    }

    fun loadHidden(): Set<String> =
        prefs.getStringSet(KEY_HIDDEN, emptySet()).orEmpty().toSet()

    /** Wipes the appearance settings and the hidden apps. */
    fun clear() {
        prefs.edit().clear().commit()
    }

    fun saveHidden(keys: Set<String>) {
        prefs.edit().putStringSet(KEY_HIDDEN, keys).commit()
    }

    private companion object {
        const val PREFS_NAME = "clean_launcher_settings"
        const val KEY_COLUMNS = "grid_columns"
        const val KEY_ICON_SIZE = "icon_size"
        const val KEY_LABELS = "show_labels"
        const val KEY_CLOCK = "show_clock"
        const val KEY_LIGHT = "light_theme"
        const val KEY_HIDDEN = "hidden_apps"
        const val KEY_SOCIALS_FIRST = "keep_socials_first"
        const val KEY_WALLPAPER = "wallpaper_path"
        const val KEY_ICON_PACK = "use_icon_pack"
        const val KEY_REDUCE_MOTION = "reduce_motion"
    }
}
