package com.glasslauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The search of the launcher: a few letters have to be enough to find an app.
 */
class FuzzyMatchTest {

    @Test
    fun aWholeNameAlwaysMatches() {
        assertNotNull(FuzzyMatch.score("gmail", "Gmail"))
    }

    @Test
    fun aFewLettersMatchTheName() {
        assertNotNull(FuzzyMatch.score("gm", "Gmail"))
        assertNotNull(FuzzyMatch.score("wh", "WhatsApp"))
        assertNotNull(FuzzyMatch.score("yt", "YouTube"))
    }

    @Test
    fun lettersThatAreNotThereDoNotMatch() {
        assertNull(FuzzyMatch.score("zzz", "Gmail"))
    }

    @Test
    fun theLettersHaveToFollowEachOther() {
        // "iam" is not in "Gmail": the a comes before the i.
        assertNull(FuzzyMatch.score("iam", "Gmail"))
    }

    @Test
    fun theStartOfTheNameIsBetterThanTheEnd() {
        val start = FuzzyMatch.score("gm", "Gmail") ?: 0
        val end = FuzzyMatch.score("gm", "Google Maps") ?: 0
        assertTrue(start > end)
    }

    @Test
    fun anEmptyQueryMatchesEverything() {
        assertEquals(0, FuzzyMatch.score("", "Gmail"))
    }

    @Test
    fun theBestMatchComesFirst() {
        val apps = listOf("Google Maps", "Gmail", "Games")
        val found = FuzzyMatch.search("gm", apps) { it }
        assertEquals("Gmail", found.first())
    }

    @Test
    fun aSearchWithoutAWordKeepsEverything() {
        val apps = listOf("Gmail", "Maps")
        assertEquals(apps, FuzzyMatch.search("", apps) { it })
    }
}
