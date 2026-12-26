package com.glasslauncher.data

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The groups of the app library. The rules are plain text matching, so they can be
 * checked without a phone.
 */
class LibraryCategoriesTest {

    private val games = setOf("com.example.game")

    private fun category(pkg: String, label: String = "") =
        LibraryCategories.categoryOf(
            packageName = pkg,
            label = label,
            gamePackages = games,
            socialPackages = emptySet(),
        )

    @Test
    fun socialAppsComeFirst() {
        assertEquals(
            LibraryCategories.SOCIAL,
            LibraryCategories.categoryOf(
                packageName = "com.whatsapp",
                label = "WhatsApp",
                gamePackages = games,
                socialPackages = setOf("com.whatsapp"),
            ),
        )
    }

    @Test
    fun gamesAreTheirOwnGroup() {
        assertEquals(LibraryCategories.GAMES, category("com.example.game"))
    }

    @Test
    fun photoAppsAreGroupedTogether() {
        assertEquals(LibraryCategories.PHOTOS, category("com.google.android.apps.photos"))
        assertEquals(LibraryCategories.PHOTOS, category("com.example.gallery", "Gallery"))
    }

    @Test
    fun phoneAndMessagesAreCommunication() {
        assertEquals(LibraryCategories.COMMUNICATION, category("com.android.dialer"))
        assertEquals(LibraryCategories.COMMUNICATION, category("com.example.messaging"))
    }

    @Test
    fun mediaAppsAreGroupedTogether() {
        assertEquals(LibraryCategories.MEDIA, category("com.spotify.music"))
        assertEquals(LibraryCategories.MEDIA, category("com.example.player"))
    }

    @Test
    fun googleAppsHaveTheirOwnGroup() {
        assertEquals(LibraryCategories.GOOGLE, category("com.google.android.gm"))
        // YouTube is a media app, even though Google made it.
        assertEquals(LibraryCategories.MEDIA, category("com.google.android.youtube"))
    }

    @Test
    fun everythingElseIsOther() {
        assertEquals(LibraryCategories.OTHER, category("com.example.thing"))
    }

    @Test
    fun theOrderOfTheGroupsIsFixed() {
        assertEquals(
            listOf(
                LibraryCategories.SOCIAL,
                LibraryCategories.GAMES,
                LibraryCategories.MEDIA,
                LibraryCategories.PHOTOS,
                LibraryCategories.COMMUNICATION,
                LibraryCategories.GOOGLE,
                LibraryCategories.TOOLS,
                LibraryCategories.OTHER,
            ),
            LibraryCategories.order,
        )
    }
}
