package com.glasslauncher.data

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshots.SnapshotStateMap

/**
 * How many notifications each app has waiting. The counts live in the process and
 * are kept up to date by the notification listener, so every tile can show a badge
 * without asking for anything itself.
 */
object BadgeCounts {

    /** The badge count per package. A tile reads only its own key. */
    val counts: SnapshotStateMap<String, Int> = mutableStateMapOf()

    /** Replaces all the counts with a fresh set. */
    fun replaceAll(newCounts: Map<String, Int>) {
        counts.keys.toList().forEach { counts.remove(it) }
        newCounts.forEach { (packageName, count) ->
            if (count > 0) counts[packageName] = count
        }
    }

    fun countFor(packageName: String): Int = counts[packageName] ?: 0
}
