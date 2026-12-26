package com.glasslauncher.ui

import com.glasslauncher.model.AppEntry

/**
 * Everything the home screen can do with folders and app names. One small holder so
 * the composables do not need a long list of callbacks.
 */
data class FolderActions(
    /** Puts the app into a brand new folder and gives the folder its place on the grid. */
    val createFolder: (name: String, app: AppEntry) -> Unit,
    /** Moves the app into an existing folder. */
    val moveToFolder: (folderId: String, app: AppEntry) -> Unit,
    /** Takes the app out of the folder and puts it back on the home screen. */
    val removeFromFolder: (folderId: String, app: AppEntry) -> Unit,
    val renameFolder: (folderId: String, name: String) -> Unit,
    /** Deletes the folder; its apps go back to the home screen. */
    val deleteFolder: (folderId: String) -> Unit,
    /** Gives the app a name of its own on the home screen. */
    val renameApp: (name: String, app: AppEntry) -> Unit,
    /** Puts the app back to the name the system gave it. */
    val resetAppLabel: (app: AppEntry) -> Unit,
    /** Takes an app (or a whole folder) off the home screen. */
    val removeFromHome: (app: AppEntry) -> Unit,
)
