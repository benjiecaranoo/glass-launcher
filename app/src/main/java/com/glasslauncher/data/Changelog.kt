package com.glasslauncher.data

/**
 * What changed in each version. It is shown once, after an update.
 */
object Changelog {

    /** The notes of the given version, newest first. */
    fun notesFor(version: String): List<String> = when (version) {
        "2.20" -> listOf(
            "Fixed: the text of the settings was too dark to read on a dark background.",
            "Every screen now takes its text colour from the theme, so no label is left in black.",
        )
        "2.19" -> listOf(
            "Fixed: opening an app could stop the launcher when the list of opened apps was still empty.",
            "That was the reason the launcher kept stopping when you tapped an icon.",
            "The reading of the counters is now covered by tests, so it cannot break again.",
        )
        "2.18" -> listOf(
            "The launcher says what went wrong when it crashed last time, and where.",
            "A tap that opens an app can no longer take the launcher down.",
            "The crash notice comes with a reset, so a phone that keeps failing can be put right.",
        )
        "2.17" -> listOf(
            "Tapping an app that does not open now says so, instead of doing nothing.",
            "Apps are started from the launcher screen itself, so they come to the front.",
            "An icon that points at an activity that is gone now opens the app anyway.",
            "The apps you opened last are in the right order again.",
        )
        "2.16" -> listOf(
            "A broken icon can no longer crash the launcher.",
            "The safe mode screen now says what the last crash was.",
            "If the home screen cannot be drawn, the plain list of apps is shown instead.",
            "The notification service can no longer take the launcher down.",
        )
        "2.15" -> listOf(
            "The app switcher: the apps you opened last, as cards.",
            "Open it with the recents button of the phone, or with the button in the corner.",
            "Swipe a card up to make an app leave the switcher.",
        )
        "2.14" -> listOf(
            "The launcher no longer falls over when one small thing goes wrong.",
            "If the apps cannot be read, the screen now says why instead of just failing.",
            "A second way to read the installed apps, for phones that keep the first one quiet.",
        )
        "2.13" -> listOf(
            "The icons buzz when you pick them up, if you want them to.",
            "Left handed mode: the dock moves to the right edge.",
            "One handed mode: the icons move down into thumb reach.",
            "Apps of the hour and the apps you use most, in a row of their own.",
            "The launcher follows the light and dark of the day.",
            "A backup of the home screen every night, with a button to put it back.",
            "A report of what went wrong, without anything personal in it.",
            "Check for updates in the launcher and read what is new.",
        )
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
    val knownVersions: List<String> = listOf("2.20", "2.19", "2.18")
}
