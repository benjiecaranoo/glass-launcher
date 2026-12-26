package com.glasslauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeCategoriesTest {

    private val games = setOf("com.supercell.clashofclans")

    @Test
    fun aGameBelongsToTheGamesGroup() {
        assertEquals(
            HomeCategories.GAMES,
            HomeCategories.categoryOf("com.supercell.clashofclans", games),
        )
    }

    @Test
    fun googleAppsBelongToTheGoogleGroup() {
        assertEquals(
            HomeCategories.GOOGLE,
            HomeCategories.categoryOf("com.google.android.youtube", games),
        )
        assertEquals(
            HomeCategories.GOOGLE,
            HomeCategories.categoryOf("com.google.android.apps.maps", games),
        )
    }

    @Test
    fun photoAppsBelongToThePhotosGroup() {
        assertEquals(
            HomeCategories.PHOTOS,
            HomeCategories.categoryOf("com.miui.gallery", games),
        )
        assertEquals(
            HomeCategories.PHOTOS,
            HomeCategories.categoryOf("com.example.mycamera", games),
        )
    }

    @Test
    fun otherAppsBelongToNoGroup() {
        assertNull(HomeCategories.categoryOf("com.example.notes", games))
        assertNull(HomeCategories.categoryOf("", games))
    }

    @Test
    fun onlyGroupsWithTwoAppsOrMoreAreWorthAFolder() {
        val counts = mapOf(
            HomeCategories.GAMES to 3,
            HomeCategories.GOOGLE to 1,
            HomeCategories.PHOTOS to 2,
        )
        assertEquals(
            listOf(HomeCategories.GAMES, HomeCategories.PHOTOS),
            HomeCategories.worthFoldering(counts),
        )
    }
}
