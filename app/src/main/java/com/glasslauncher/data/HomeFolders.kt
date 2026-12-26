package com.glasslauncher.data

/**
 * The rules behind folders and custom app names.
 *
 * They are deliberately free of Android types so they can be unit tested on the JVM,
 * without an emulator or a device.
 */
object HomeFolders {

    /** A new folder with the app inside it. */
    fun create(
        folders: List<Folder>,
        id: String,
        name: String,
        appKey: String,
    ): List<Folder> = folders + Folder(id = id, name = name, memberKeys = listOf(appKey))

    /**
     * Moves the app into the folder. An app that was in another folder leaves that
     * one, so it is never in two folders at the same time.
     */
    fun move(folders: List<Folder>, folderId: String, appKey: String): List<Folder> =
        folders.map { folder ->
            when {
                folder.id == folderId ->
                    if (appKey in folder.memberKeys) folder
                    else folder.copy(memberKeys = folder.memberKeys + appKey)
                appKey in folder.memberKeys ->
                    folder.copy(memberKeys = folder.memberKeys.filter { it != appKey })
                else -> folder
            }
        }

    /** Takes the app out of the folder. */
    fun remove(folders: List<Folder>, folderId: String, appKey: String): List<Folder> =
        folders.map { folder ->
            if (folder.id == folderId) {
                folder.copy(memberKeys = folder.memberKeys.filter { it != appKey })
            } else {
                folder
            }
        }

    fun rename(folders: List<Folder>, folderId: String, name: String): List<Folder> =
        folders.map { folder -> if (folder.id == folderId) folder.copy(name = name) else folder }

    /** Removes the folder itself. Its apps are put back on the home screen. */
    fun delete(folders: List<Folder>, folderId: String): List<Folder> =
        folders.filter { it.id != folderId }

    /**
     * The folder takes the place of the app on the grid. An app that was not on the
     * grid is added at the end.
     */
    fun placeInPins(pinKeys: List<String>, appKey: String, folderKey: String): List<String> {
        val updated = pinKeys.toMutableList()
        val index = updated.indexOf(appKey)
        if (index >= 0) updated[index] = folderKey else updated.add(folderKey)
        return updated
    }

    /** The app leaves the grid, the folder stays on it. */
    fun takeOutOfPins(
        pinKeys: List<String>,
        appKey: String,
        folderKey: String,
    ): List<String> {
        val updated = pinKeys.filter { it != appKey }.toMutableList()
        if (folderKey !in updated) updated.add(folderKey)
        return updated
    }

    /** Puts apps back on the grid, without putting any of them there twice. */
    fun putBackInPins(pinKeys: List<String>, vararg appKeys: String): List<String> {
        val updated = pinKeys.toMutableList()
        appKeys.forEach { key -> if (key !in updated) updated.add(key) }
        return updated
    }

    /** The name the user gave the app, or the one the system gave it. */
    fun labelFor(labels: Map<String, String>, packageName: String, fallback: String): String =
        labels[packageName]?.takeIf { it.isNotBlank() } ?: fallback

    fun withLabel(
        labels: Map<String, String>,
        packageName: String,
        label: String,
    ): Map<String, String> = labels + (packageName to label)

    fun withoutLabel(labels: Map<String, String>, packageName: String): Map<String, String> =
        labels - packageName
}
