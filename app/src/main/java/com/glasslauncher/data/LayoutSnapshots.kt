package com.glasslauncher.data

import android.content.Context

/**
 * The home screen as it was last night. The launcher keeps a week of them, so a
 * bad change can be taken back without a backup file.
 */
class LayoutSnapshots(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** One saved home screen. */
    data class Snapshot(val timestamp: Long, val layout: String)

    /** The saved home screens, the newest first. */
    fun load(): List<Snapshot> = prefs.getString(KEY, "")
        .orEmpty()
        .split(MARKER)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { block ->
            val newline = block.indexOf('\n')
            if (newline <= 0) return@mapNotNull null
            val stamp = block.substring(0, newline).trim().toLongOrNull()
                ?: return@mapNotNull null
            Snapshot(stamp, block.substring(newline + 1))
        }
        .sortedByDescending { it.timestamp }

    /** Saves the home screen and forgets the ones that are older than [keep]. */
    fun save(layout: String, timestamp: Long, keep: Int = 7) {
        val kept = (load().filter { it.layout != layout } + Snapshot(timestamp, layout))
            .sortedByDescending { it.timestamp }
            .take(keep)
        val text = kept.joinToString(MARKER) { snapshot ->
            snapshot.timestamp.toString() + "\n" + snapshot.layout
        }
        prefs.edit().putString(KEY, text).commit()
    }

    fun clear() {
        prefs.edit().remove(KEY).commit()
    }

    private companion object {
        const val PREFS_NAME = "glass_launcher_snapshots"
        const val KEY = "snapshots"
        const val MARKER = "\n---\n"
    }
}
