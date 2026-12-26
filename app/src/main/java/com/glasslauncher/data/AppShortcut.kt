package com.glasslauncher.data

import android.content.Intent

/**
 * One shortcut an app offers: "New chat", "Selfie", "Directions". Launchers show
 * them when you long-press an icon, the way iOS shows quick actions.
 */
data class AppShortcut(
    val id: String,
    val label: String,
    val longLabel: String,
    val intent: Intent?,
    /** The app that published the shortcut. */
    val packageName: String = "",
)
