package com.glasslauncher.data

/**
 * The groups the auto-tidy button knows. The rules are plain text matching, so they
 * can be unit tested without a phone.
 */
object HomeCategories {

    const val GAMES = "Games"
    const val GOOGLE = "Google"
    const val PHOTOS = "Photos"

    /**
     * The group an app belongs to, or null when it does not belong to one of the
     * known groups. [gamePackages] holds the packages Android reports as games.
     */
    fun categoryOf(packageName: String, gamePackages: Set<String>): String? {
        if (packageName.isEmpty()) return null
        val pkg = packageName.lowercase()
        return when {
            packageName in gamePackages -> GAMES
            pkg.startsWith("com.google.") || pkg.contains(".google.") -> GOOGLE
            pkg.contains("photos") || pkg.contains("gallery") ||
                pkg.contains("camera") -> PHOTOS
            else -> null
        }
    }

    /**
     * The groups worth making a folder for: only a group with at least two apps is
     * worth the space it takes on the home screen.
     */
    fun worthFoldering(counts: Map<String, Int>, minimum: Int = 2): List<String> =
        counts.filterValues { it >= minimum }.keys.sorted()
}
