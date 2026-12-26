package com.glasslauncher.data

/**
 * One folder on the home screen: a name and the apps inside it. The folder lives in
 * the home grid under its own key, so it can be dragged and reordered like an app.
 *
 * This file holds no Android types on purpose: the folder rules can then be unit
 * tested on the JVM, without a device.
 */
data class Folder(
    val id: String,
    val name: String,
    val memberKeys: List<String>,
) {
    companion object {
        const val KEY_PREFIX = "folder:"

        fun keyOf(id: String): String = KEY_PREFIX + id

        fun idOf(key: String): String = key.removePrefix(KEY_PREFIX)

        fun isFolderKey(key: String): Boolean = key.startsWith(KEY_PREFIX)
    }
}
