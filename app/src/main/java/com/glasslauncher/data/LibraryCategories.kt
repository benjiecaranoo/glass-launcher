package com.glasslauncher.data

/**
 * The groups the app library shows. The rules are plain text matching, so they can
 * be unit tested without a phone.
 */
object LibraryCategories {

    const val SOCIAL = "Social"
    const val GAMES = "Games"
    const val MEDIA = "Media"
    const val PHOTOS = "Photos"
    const val COMMUNICATION = "Communication"
    const val GOOGLE = "Google"
    const val TOOLS = "Tools"
    const val OTHER = "Other"

    /** The order the groups are shown in. */
    val order: List<String> = listOf(
        SOCIAL, GAMES, MEDIA, PHOTOS, COMMUNICATION, GOOGLE, TOOLS, OTHER,
    )

    /**
     * The group an app belongs to. [gamePackages] holds the packages Android reports
     * as games and [socialPackages] the ones the user already keeps in front.
     */
    fun categoryOf(
        packageName: String,
        label: String,
        gamePackages: Set<String>,
        socialPackages: Set<String>,
    ): String {
        if (packageName in socialPackages) return SOCIAL
        if (packageName in gamePackages) return GAMES
        val pkg = packageName.lowercase()
        val name = label.lowercase()
        return when {
            pkg.contains("photos") || pkg.contains("gallery") ||
                pkg.contains("camera") || name.contains("photo") ||
                name.contains("gallery") -> PHOTOS
            pkg.contains("whatsapp") || pkg.contains("telegram") ||
                pkg.contains("messenger") || pkg.contains("viber") ||
                pkg.contains("sms") || pkg.contains("messaging") ||
                pkg.contains("phone") || pkg.contains("dialer") ||
                name.contains("phone") || name.contains("messages") -> COMMUNICATION
            pkg.contains("music") || pkg.contains("video") ||
                pkg.contains("player") || pkg.contains("youtube") ||
                pkg.contains("spotify") || pkg.contains("netflix") ||
                pkg.contains("podcast") -> MEDIA
            pkg.startsWith("com.google.") || pkg.contains(".google.") -> GOOGLE
            pkg.contains("calculator") || pkg.contains("clock") ||
                pkg.contains("files") || pkg.contains("settings") ||
                pkg.contains("calculator") || pkg.contains("weather") ||
                name.contains("calculator") || name.contains("clock") -> TOOLS
            else -> OTHER
        }
    }
}
