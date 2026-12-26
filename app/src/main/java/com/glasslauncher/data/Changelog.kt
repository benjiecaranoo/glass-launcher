package com.glasslauncher.data

/**
 * What changed in each version. It is shown once, after an update.
 */
object Changelog {

    /** The notes of the given version, newest first. */
    fun notesFor(version: String): List<String> = when (version) {
        "2.12" -> listOf(
            "Fuzzy search: a few letters are enough to find an app.",
            "A letter rail in the app library to jump to an app.",
            "A second icon for an app: the app, a quick action or a website.",
            "Choose which quick actions an app shows.",
            "Darken and blur the wallpaper, other icon shapes and more room between the icons.",
            "A welcome flow for the first start.",
        )
        "2.11" -> listOf(
            "The app library shows the apps of last and the apps of the hour.",
            "Make a quick action of your own: a website, a settings page, the camera or a number.",
            "Swipe up from the bottom to search.",
            "Turn the movement of the icons off.",
        )
        "2.10" -> listOf(
            "Empty cells on the home screen: leave a hole and drop an icon into it.",
            "Pick several icons at once and put them in a folder.",
            "Pin a quick action to the home screen.",
            "Tidy the home screen up into folders.",
            "Your own wallpaper, themed icons and a backup of the home screen.",
        )
        "2.9" -> listOf(
            "Swipe an app in the library for its quick actions.",
            "Take back a change that was not wanted.",
            "More columns for the home screen and a light theme.",
        )
        else -> listOf(
            "The launcher is a little faster and a little nicer.",
        )
    }

    /** The versions that have notes, newest first. */
    val knownVersions: List<String> = listOf("2.12", "2.11", "2.10", "2.9")
}
