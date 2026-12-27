package com.glasslauncher

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.glasslauncher.data.BadgeCounts
import com.glasslauncher.data.BadgeStore
import com.glasslauncher.data.NotificationPreviews

/**
 * Counts the notifications of every app, so the home screen can put a badge on the
 * icons of the apps that have something waiting.
 *
 * The service only runs once the user has given the launcher notification access;
 * the settings screen sends them straight to that page.
 */
class BadgeService : NotificationListenerService() {

    private val active = mutableMapOf<String, String>()
    private val counts = mutableMapOf<String, Int>()
    private val previews = mutableMapOf<String, Pair<String, String>>()
    private lateinit var store: BadgeStore

    override fun onCreate() {
        super.onCreate()
        store = BadgeStore(applicationContext)
        counts.putAll(store.load())
        publish()
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        // Start from what is on screen right now, so the badges are right even when
        // the launcher was just started.
        active.clear()
        counts.clear()
        runCatching { activeNotifications }.getOrNull().orEmpty().forEach { notification ->
            if (countsOnce(notification)) {
                active[notification.key] = notification.packageName
                increment(notification.packageName)
            }
        }
        publish()
    }

    override fun onNotificationPosted(notification: StatusBarNotification) {
        // A strange notification must never take the launcher down.
        runCatching { handlePosted(notification) }
    }

    private fun handlePosted(notification: StatusBarNotification) {
        if (!countsOnce(notification)) return
        val previous = active.put(notification.key, notification.packageName)
        if (previous != notification.packageName) {
            if (previous != null) decrement(previous)
            increment(notification.packageName)
        }
        previewOf(notification)?.let { previews[notification.packageName] = it }
        publish()
    }

    override fun onNotificationRemoved(notification: StatusBarNotification) {
        runCatching { handleRemoved(notification) }
    }

    private fun handleRemoved(notification: StatusBarNotification) {
        if (active.remove(notification.key) != null) {
            decrement(notification.packageName)
            refreshPreview(notification.packageName)
            publish()
        }
    }

    /**
     * The title and the text of a notification, when it has any. A notification can
     * hide both, and then nothing is shown.
     */
    private fun previewOf(notification: StatusBarNotification): Pair<String, String>? {
        val extras = notification.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (title.isEmpty() && text.isEmpty()) return null
        return title to text
    }

    /** Looks for the newest notification of an app again, after one went away. */
    private fun refreshPreview(packageName: String) {
        val remaining = runCatching { activeNotifications }.getOrNull().orEmpty()
            .filter { it.packageName == packageName }
        val preview = remaining.mapNotNull { previewOf(it) }.lastOrNull()
        if (preview != null) {
            previews[packageName] = preview
        } else {
            previews.remove(packageName)
        }
    }

    private fun increment(packageName: String) {
        counts[packageName] = (counts[packageName] ?: 0) + 1
    }

    private fun decrement(packageName: String) {
        val count = (counts[packageName] ?: 0) - 1
        if (count <= 0) counts.remove(packageName) else counts[packageName] = count
    }

    private fun publish() {
        BadgeCounts.replaceAll(counts)
        NotificationPreviews.replaceAll(previews)
        store.save(counts)
    }

    /**
     * A group of notifications is one badge, not five: the children of a summary are
     * counted together with it.
     */
    private fun countsOnce(notification: StatusBarNotification): Boolean {
        val flags = notification.notification.flags
        val isSummary = flags and Notification.FLAG_GROUP_SUMMARY != 0
        val isChild = notification.notification.group != null && !isSummary
        return !isChild
    }
}
