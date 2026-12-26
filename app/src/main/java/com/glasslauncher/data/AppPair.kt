package com.glasslauncher.data

import android.content.Context

/**
 * A second icon for an app. Sometimes one app does more than one thing: WhatsApp has
 * a chat and a call, a browser has your mail and your news. A pair is such a second
 * icon: it sits on the home screen next to the app itself.
 */
data class AppPair(
    val id: String,
    /** The app the icon belongs to. */
    val packageName: String,
    /** The name on the home screen, for example "WhatsApp chat". */
    val label: String,
    /** What the icon opens. */
    val target: Target,
) {
    /** What a second icon can open. */
    sealed interface Target {
        /** The app itself, with another name. */
        data class App(val componentName: String) : Target

        /** One of the quick actions of the app. */
        data class Shortcut(val shortcutId: String) : Target

        /** A website. */
        data class Website(val url: String) : Target
    }
}

/** Keeps the second icons the user made. */
class AppPairStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): List<AppPair> = prefs.getString(KEY, "")
        .orEmpty()
        .split('\n')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { line ->
            val parts = line.split('\t')
            if (parts.size < 5) return@mapNotNull null
            val target = when (parts[3]) {
                "shortcut" -> AppPair.Target.Shortcut(parts[4])
                "website" -> AppPair.Target.Website(parts[4])
                else -> AppPair.Target.App(parts[4])
            }
            AppPair(
                id = parts[0],
                packageName = parts[1],
                label = parts[2],
                target = target,
            )
        }

    fun save(pairs: List<AppPair>) {
        prefs.edit().putString(
            KEY,
            pairs.joinToString("\n") { pair ->
                val type = when (pair.target) {
                    is AppPair.Target.App -> "app"
                    is AppPair.Target.Shortcut -> "shortcut"
                    is AppPair.Target.Website -> "website"
                }
                val value = when (pair.target) {
                    is AppPair.Target.App -> pair.target.componentName
                    is AppPair.Target.Shortcut -> pair.target.shortcutId
                    is AppPair.Target.Website -> pair.target.url
                }
                listOf(pair.id, pair.packageName, pair.label, type, value)
                    .joinToString("\t")
            },
        ).commit()
    }

    fun clear() {
        prefs.edit().remove(KEY).commit()
    }

    private companion object {
        const val PREFS_NAME = "glass_launcher_pairs"
        const val KEY = "app_pairs"
    }
}
