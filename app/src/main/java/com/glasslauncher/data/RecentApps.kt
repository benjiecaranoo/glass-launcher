package com.glasslauncher.data

/** An app that was opened, and when it was opened. */
data class RecentApp(val key: String, val timestamp: Long)

/** How long ago an app was opened. */
enum class RecentAge { JUST_NOW, MINUTES, HOURS, DAYS, UNKNOWN }

/**
 * Turns the time an app was opened into a short label. The rules are plain text,
 * so they can be checked without a phone.
 */
object RecentAges {

    /** Which label fits the time [timestamp], compared to [now]. */
    fun of(timestamp: Long, now: Long): RecentAge {
        if (timestamp <= 0L) return RecentAge.UNKNOWN
        val diff = now - timestamp
        if (diff < 0L) return RecentAge.JUST_NOW
        val minutes = diff / 60_000L
        if (minutes < 1L) return RecentAge.JUST_NOW
        if (minutes < 60L) return RecentAge.MINUTES
        val hours = minutes / 60L
        if (hours < 24L) return RecentAge.HOURS
        return RecentAge.DAYS
    }

    /** The number the label shows: minutes, hours or days. */
    fun amount(age: RecentAge, timestamp: Long, now: Long): Int = when (age) {
        RecentAge.MINUTES -> ((now - timestamp) / 60_000L).toInt()
        RecentAge.HOURS -> ((now - timestamp) / 3_600_000L).toInt()
        RecentAge.DAYS -> ((now - timestamp) / 86_400_000L).toInt()
        else -> 0
    }
}
