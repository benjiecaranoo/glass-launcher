package com.glasslauncher.data

import android.content.Context

/**
 * Which apps were opened last. The launcher knows every launch itself, so the list
 * is kept here without asking for any permission.
 */
class LaunchStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Remembers that an app was opened, so it comes to the top of the list. */
    fun record(key: String) {
        if (key.isEmpty()) return
        val now = System.currentTimeMillis()
        val old = parseStamps(prefs.getString(KEY, "").orEmpty())
        // The app that was opened comes first, the others keep their order.
        val fresh = LinkedHashMap<String, Long>()
        fresh[key] = now
        old.forEach { (other, stamp) -> if (other != key) fresh[other] = stamp }
        while (fresh.size > MAX) {
            val oldest = fresh.keys.last()
            fresh.remove(oldest)
        }
        prefs.edit().putString(KEY, writeStamps(fresh)).commit()
        val counts = counts().toMutableMap()
        counts[key] = (counts[key] ?: 0) + 1
        prefs.edit().putString(KEY_COUNTS, writeCounts(counts)).commit()
    }

    /** The apps that were opened last, the newest first. */
    fun load(): List<String> = parseStamps(prefs.getString(KEY, "").orEmpty()).keys.toList()

    /**
     * The apps that were opened last, with the time they were opened. The app
     * switcher shows them as cards.
     */
    fun recentApps(limit: Int = MAX): List<RecentApp> =
        parseStamps(prefs.getString(KEY, "").orEmpty())
            .entries.take(limit)
            .map { RecentApp(it.key, it.value) }

    /** Forgets one app, so it leaves the app switcher. */
    fun remove(key: String) {
        val stamps = parseStamps(prefs.getString(KEY, "").orEmpty())
        if (stamps.remove(key) == null) return
        prefs.edit().putString(KEY, writeStamps(stamps)).commit()
    }

    /**
     * Forgets the apps that were opened, but keeps how often they were opened, so
     * the row of the most used apps stays as it is.
     */
    fun clearRecents() {
        prefs.edit().remove(KEY).commit()
    }

    /** How often every app was opened. */
    fun counts(): Map<String, Int> = parseCounts(prefs.getString(KEY_COUNTS, "").orEmpty())

    /** The apps that were opened most, the busiest first. */
    fun mostUsed(limit: Int = 6): List<String> = counts()
        .entries
        .sortedByDescending { it.value }
        .map { it.key }
        .take(limit)

    fun clear() {
        prefs.edit().remove(KEY).remove(KEY_COUNTS).commit()
    }

    companion object {
        private const val PREFS_NAME = "glass_launcher_recent"
        private const val KEY = "recent_apps"
        private const val KEY_COUNTS = "launch_counts"
        private const val TAB = "\t"
        private const val MAX = 24

        /**
         * Reads the counts out of the stored text. A line that is not "key=count" is
         * left out, so a file that is empty or broken can never stop the launcher.
         */
        fun parseCounts(text: String): Map<String, Int> =
            text.split('\n')
                .mapNotNull { line ->
                    val parts = line.trim().split('=')
                    if (parts.size != 2) return@mapNotNull null
                    val count = parts[1].toIntOrNull() ?: return@mapNotNull null
                    parts[0] to count
                }
                .toMap()

        /**
         * Reads the apps that were opened last, with the time they were opened. A
         * line without a time comes from an older version and simply has no time.
         */
        fun parseStamps(text: String): LinkedHashMap<String, Long> {
            val result = LinkedHashMap<String, Long>()
            text.split('\n')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .forEach { line ->
                    val parts = line.split(TAB)
                    val key = parts[0]
                    if (key.isEmpty()) return@forEach
                    result[key] = parts.getOrNull(1)?.toLongOrNull() ?: 0L
                }
            return result
        }

        /** The counts as they are written down. */
        fun writeCounts(counts: Map<String, Int>): String =
            counts.entries.joinToString("\n") { entry -> entry.key + "=" + entry.value }

        /** The list of apps as it is written down. */
        fun writeStamps(stamps: LinkedHashMap<String, Long>): String =
            stamps.entries.joinToString("\n") { entry -> entry.key + TAB + entry.value }
    }
}
