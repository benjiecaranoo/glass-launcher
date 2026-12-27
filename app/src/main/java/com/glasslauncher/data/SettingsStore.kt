package com.glasslauncher.data

import android.content.Context
import com.glasslauncher.ui.theme.IconShape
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
    /** How dark the picture behind the icons is, from 0 to 0.8. */
    val wallpaperDim: Float = 0.15f,
    /** Whether the picture behind the icons is blurred. */
    val wallpaperBlur: Boolean = false,
    /** The shape of the icons. */
    val iconShape: IconShape = IconShape.SQUIRCLE,
    /** The room between the icons, in pixels. */
    val gridSpacing: Int = 0,
    /** Whether the icon under the finger grows in the dock. */
    val dockMagnification: Boolean = true,
    /** Whether the welcome flow has been done. */
    val onboardingDone: Boolean = false,
    /** Whether a big clock sits on the home screen. */
    val showClockHome: Boolean = false,
    /** Whether the icons buzz when they are picked up. */
    val haptics: Boolean = true,
    /** Whether the dock sits on the right, for left-handed use. */
    val dockOnRight: Boolean = false,
    /** Whether the icons move down, so they can be reached with one thumb. */
    val oneHanded: Boolean = false,
    /** Whether the launcher follows the light and dark of the day. */
    val autoTheme: Boolean = false,
    /** Whether the row of suggested apps is shown. */
    val smartRow: Boolean = true,
    /** The version that was running the last time the launcher was open. */
    val lastSeenVersion: String = "",
    /** The plain list of apps instead of the full home screen. */
    val simpleHome: Boolean = false,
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
        wallpaperDim = prefs.getFloat(KEY_WALLPAPER_DIM, 0.15f).coerceIn(0f, 0.8f),
        wallpaperBlur = prefs.getBoolean(KEY_WALLPAPER_BLUR, false),
        iconShape = IconShape.fromName(prefs.getString(KEY_ICON_SHAPE, null)),
        gridSpacing = prefs.getInt(KEY_GRID_SPACING, 0).coerceIn(0, 16),
        dockMagnification = prefs.getBoolean(KEY_DOCK_MAGNIFICATION, true),
        onboardingDone = prefs.getBoolean(KEY_ONBOARDING_DONE, false),
        showClockHome = prefs.getBoolean(KEY_CLOCK_HOME, false),
        haptics = prefs.getBoolean(KEY_HAPTICS, true),
        dockOnRight = prefs.getBoolean(KEY_DOCK_RIGHT, false),
        oneHanded = prefs.getBoolean(KEY_ONE_HANDED, false),
        autoTheme = prefs.getBoolean(KEY_AUTO_THEME, false),
        smartRow = prefs.getBoolean(KEY_SMART_ROW, true),
        lastSeenVersion = prefs.getString(KEY_LAST_VERSION, "").orEmpty(),
        simpleHome = prefs.getBoolean(KEY_SIMPLE_HOME, false),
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
            .putFloat(KEY_WALLPAPER_DIM, settings.wallpaperDim)
            .putBoolean(KEY_WALLPAPER_BLUR, settings.wallpaperBlur)
            .putString(KEY_ICON_SHAPE, settings.iconShape.name)
            .putInt(KEY_GRID_SPACING, settings.gridSpacing)
            .putBoolean(KEY_DOCK_MAGNIFICATION, settings.dockMagnification)
            .putBoolean(KEY_ONBOARDING_DONE, settings.onboardingDone)
            .putBoolean(KEY_CLOCK_HOME, settings.showClockHome)
            .putBoolean(KEY_HAPTICS, settings.haptics)
            .putBoolean(KEY_DOCK_RIGHT, settings.dockOnRight)
            .putBoolean(KEY_ONE_HANDED, settings.oneHanded)
            .putBoolean(KEY_AUTO_THEME, settings.autoTheme)
            .putBoolean(KEY_SMART_ROW, settings.smartRow)
            .putString(KEY_LAST_VERSION, settings.lastSeenVersion)
            .putBoolean(KEY_SIMPLE_HOME, settings.simpleHome)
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
        const val KEY_WALLPAPER_DIM = "wallpaper_dim"
        const val KEY_WALLPAPER_BLUR = "wallpaper_blur"
        const val KEY_ICON_SHAPE = "icon_shape"
        const val KEY_GRID_SPACING = "grid_spacing"
        const val KEY_DOCK_MAGNIFICATION = "dock_magnification"
        const val KEY_ONBOARDING_DONE = "onboarding_done"
        const val KEY_CLOCK_HOME = "clock_home"
        const val KEY_HAPTICS = "haptics"
        const val KEY_DOCK_RIGHT = "dock_on_right"
        const val KEY_ONE_HANDED = "one_handed"
        const val KEY_AUTO_THEME = "auto_theme"
        const val KEY_SMART_ROW = "smart_row"
        const val KEY_LAST_VERSION = "last_seen_version"
        const val KEY_SIMPLE_HOME = "simple_home"
    }
}
