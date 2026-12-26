package com.glasslauncher.data

import android.content.Context

/**
 * Persists the folders. One folder per line: the id, the name and then the keys of
 * the apps inside it.
 */
class FolderStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): List<Folder> = prefs.getString(KEY_FOLDERS, "")
        .orEmpty()
        .split('\n')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { line ->
            val parts = line.split('\t')
            if (parts.size < 2) return@mapNotNull null
            Folder(
                id = parts[0],
                name = parts[1],
                memberKeys = parts.drop(2).filter { it.isNotEmpty() },
            )
        }

    fun save(folders: List<Folder>) {
        // Written straight through: a crash right after a drag must not lose the
        // home layout the user just built.
        prefs.edit().putString(
            KEY_FOLDERS,
            folders.joinToString("\n") { folder ->
                (listOf(folder.id, folder.name) + folder.memberKeys).joinToString("\t")
            },
        ).commit()
    }

    fun clear() {
        prefs.edit().clear().commit()
    }

    private companion object {
        const val PREFS_NAME = "launcher_folders"
        const val KEY_FOLDERS = "folders"
    }
}
