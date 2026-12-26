package com.glasslauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeFoldersTest {

    private fun folder(id: String, name: String, vararg members: String) =
        Folder(id = id, name = name, memberKeys = members.toList())

    @Test
    fun aNewFolderHoldsTheAppItWasMadeFrom() {
        val folders = HomeFolders.create(emptyList(), "f1", "Work", "app:a")
        assertEquals(1, folders.size)
        assertEquals("Work", folders[0].name)
        assertEquals(listOf("app:a"), folders[0].memberKeys)
    }

    @Test
    fun movingAnAppPutsItInTheFolder() {
        val folders = listOf(folder("f1", "Work"))
        val result = HomeFolders.move(folders, "f1", "app:a")
        assertEquals(listOf("app:a"), result[0].memberKeys)
    }

    @Test
    fun movingAnAppTakesItOutOfItsOldFolder() {
        val folders = listOf(folder("f1", "Work", "app:a"), folder("f2", "Fun"))
        val result = HomeFolders.move(folders, "f2", "app:a")
        assertEquals(emptyList<String>(), result[0].memberKeys)
        assertEquals(listOf("app:a"), result[1].memberKeys)
    }

    @Test
    fun movingAnAppTwiceDoesNotDuplicateIt() {
        val folders = listOf(folder("f1", "Work", "app:a"))
        val result = HomeFolders.move(folders, "f1", "app:a")
        assertEquals(listOf("app:a"), result[0].memberKeys)
    }

    @Test
    fun removingAnAppLeavesTheRestOfTheFolderAlone() {
        val folders = listOf(folder("f1", "Work", "app:a", "app:b"))
        val result = HomeFolders.remove(folders, "f1", "app:a")
        assertEquals(listOf("app:b"), result[0].memberKeys)
    }

    @Test
    fun renamingAFolderLeavesTheOthersAlone() {
        val folders = listOf(folder("f1", "Work"), folder("f2", "Fun"))
        val result = HomeFolders.rename(folders, "f1", "Office")
        assertEquals("Office", result[0].name)
        assertEquals("Fun", result[1].name)
    }

    @Test
    fun deletingAFolderKeepsTheOtherFolders() {
        val folders = listOf(folder("f1", "Work"), folder("f2", "Fun"))
        val result = HomeFolders.delete(folders, "f1")
        assertEquals(1, result.size)
        assertEquals("f2", result[0].id)
    }

    @Test
    fun theFolderTakesThePlaceOfTheAppOnTheGrid() {
        val pins = listOf("app:a", "app:b", "app:c")
        assertEquals(
            listOf("folder:f1", "app:b", "app:c"),
            HomeFolders.placeInPins(pins, "app:a", "folder:f1"),
        )
    }

    @Test
    fun aFolderFromAnAppThatWasNotPinnedIsAddedAtTheEnd() {
        assertEquals(
            listOf("app:b", "folder:f1"),
            HomeFolders.placeInPins(listOf("app:b"), "app:a", "folder:f1"),
        )
    }

    @Test
    fun theAppLeavesTheGridAndTheFolderStays() {
        assertEquals(
            listOf("app:b", "folder:f1"),
            HomeFolders.takeOutOfPins(listOf("app:a", "app:b"), "app:a", "folder:f1"),
        )
    }

    @Test
    fun aFolderThatWasNotOnTheGridIsAddedBack() {
        assertEquals(
            listOf("folder:f1"),
            HomeFolders.takeOutOfPins(emptyList(), "app:a", "folder:f1"),
        )
    }

    @Test
    fun appsGoBackOnTheGridWithoutBeingThereTwice() {
        assertEquals(
            listOf("app:b", "app:a"),
            HomeFolders.putBackInPins(listOf("app:b"), "app:a", "app:b"),
        )
    }

    @Test
    fun aCustomNameWinsOverTheSystemName() {
        assertEquals("Work", HomeFolders.labelFor(mapOf("com.x" to "Work"), "com.x", "Workday"))
    }

    @Test
    fun withoutACustomNameTheSystemNameIsUsed() {
        assertEquals("Workday", HomeFolders.labelFor(emptyMap(), "com.x", "Workday"))
    }

    @Test
    fun aBlankCustomNameFallsBackToTheSystemName() {
        assertEquals("Workday", HomeFolders.labelFor(mapOf("com.x" to "  "), "com.x", "Workday"))
    }

    @Test
    fun namesCanBeSetAndUnsetAgain() {
        val withName = HomeFolders.withLabel(emptyMap(), "com.x", "Work")
        assertEquals("Work", withName["com.x"])
        assertTrue(HomeFolders.withoutLabel(withName, "com.x").isEmpty())
    }
}
