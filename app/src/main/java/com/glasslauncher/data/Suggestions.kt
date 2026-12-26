package com.glasslauncher.data

/**
 * The apps that are worth putting in front of the user at this hour of the day. The
 * rules are plain text, so they can be checked without a phone.
 */
object Suggestions {

    /** The parts of the day the launcher knows. */
    enum class Part { MORNING, AFTERNOON, EVENING, NIGHT }

    /** Which part of the day it is. */
    fun partOf(hour: Int): Part = when {
        hour < 5 -> Part.NIGHT
        hour < 11 -> Part.MORNING
        hour < 17 -> Part.AFTERNOON
        hour < 23 -> Part.EVENING
        else -> Part.NIGHT
    }

    /** The words that describe the apps of each part of the day. */
    private val MORNING = listOf("mail", "gmail", "inbox", "calendar", "weather", "news")
    private val AFTERNOON = listOf("work", "mail", "gmail", "chat", "slack", "teams", "calendar")
    private val EVENING = listOf("message", "whatsapp", "telegram", "music", "spotify", "youtube", "photo")
    private val NIGHT = listOf("clock", "alarm", "music", "podcast", "weather")

    /** The words that fit the given part of the day. */
    fun wordsFor(part: Part): List<String> = when (part) {
        Part.MORNING -> MORNING
        Part.AFTERNOON -> AFTERNOON
        Part.EVENING -> EVENING
        Part.NIGHT -> NIGHT
    }

    /**
     * The apps to suggest at [hour]. The apps are matched on their name, so it works
     * with any launcher language. Apps that are already on the home screen are left
     * out, and the strongest match comes first.
     */
    fun suggest(
        hour: Int,
        apps: List<Pair<String, String>>,
        alreadyOnHome: Set<String>,
        limit: Int = 6,
    ): List<String> {
        val words = wordsFor(partOf(hour))
        val scored = apps.mapNotNull { (key, label) ->
            if (key in alreadyOnHome) return@mapNotNull null
            val name = label.lowercase()
            val hit = words.indexOfFirst { word -> name.contains(word) }
            if (hit < 0) null else key to hit
        }
        return scored
            .sortedWith(compareBy({ it.second }, { it.first }))
            .map { it.first }
            .take(limit)
    }
}
