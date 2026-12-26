package com.glasslauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LayoutBackupTest {

    private val folders = listOf(
        Folder(id = "f1", name = "Work", memberKeys = listOf("app:a", "app:b")),
    )

    @Test
    fun aBackupKeepsTheWholeHomeScreen() {
        val text = LayoutBackup.export(
            pinnedKeys = listOf("app:a", "folder:f1"),
            folders = folders,
            labels = mapOf("com.example.app" to "Work"),
            hiddenKeys = setOf("app:hidden"),
        )
        val backup = LayoutBackup.import(text)
        assertEquals(listOf("app:a", "folder:f1"), backup?.pinnedKeys)
        assertEquals(1, backup?.folders?.size)
        assertEquals("Work", backup?.folders?.first()?.name)
        assertEquals(listOf("app:a", "app:b"), backup?.folders?.first()?.memberKeys)
        assertEquals(mapOf("com.example.app" to "Work"), backup?.labels)
        assertEquals(listOf("app:hidden"), backup?.hiddenKeys)
    }

    @Test
    fun aFileThatIsNotABackupIsRejected() {
        assertNull(LayoutBackup.import("not a backup"))
        assertNull(LayoutBackup.import(""))
    }

    @Test
    fun anEmptyHomeScreenCanBeBackedUp() {
        val text = LayoutBackup.export(emptyList(), emptyList(), emptyMap(), emptySet())
        val backup = LayoutBackup.import(text)
        assertEquals(emptyList<String>(), backup?.pinnedKeys)
        assertEquals(0, backup?.folders?.size)
    }

    @Test
    fun aNameWithATabDoesNotBreakTheFile() {
        val text = LayoutBackup.export(
            pinnedKeys = listOf("app:a"),
            folders = listOf(Folder(id = "f1", name = "Work\tstuff", memberKeys = emptyList())),
            labels = emptyMap(),
            hiddenKeys = emptySet(),
        )
        val backup = LayoutBackup.import(text)
        assertEquals("Work stuff", backup?.folders?.first()?.name)
        assertEquals(listOf("app:a"), backup?.pinnedKeys)
    }
}
