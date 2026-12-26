package com.glasslauncher.data

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshots.SnapshotStateMap

/**
 * The newest notification of every app, so the long-press menu can show what is
 * waiting. It lives in the process and is kept up to date by the notification
 * listener, so nothing is read from the notifications by the launcher itself.
 */
object NotificationPreviews {

    /** The title and the text of the newest notification, per package. */
    val previews: SnapshotStateMap<String, Pair<String, String>> = mutableStateMapOf()

    /** Replaces all the previews with a fresh set. */
    fun replaceAll(newPreviews: Map<String, Pair<String, String>>) {
        previews.keys.toList().forEach { previews.remove(it) }
        newPreviews.forEach { (packageName, preview) -> previews[packageName] = preview }
    }

    fun forPackage(packageName: String): Pair<String, String>? = previews[packageName]
}
