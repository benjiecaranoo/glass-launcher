package com.glasslauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The reading of the launch counters. An empty or broken file must never stop the
 * launcher, so it is checked here without a phone.
 */
class LaunchStoreParsingTest {

    @Test
    fun anEmptyCountFileHoldsNoCounts() {
        assertTrue(LaunchStore.parseCounts("").isEmpty())
    }

    @Test
    fun aBrokenLineIsLeftOut() {
        val counts = LaunchStore.parseCounts("com.a=3\nbroken\ncom.b=7")
        assertEquals(2, counts.size)
        assertEquals(3, counts["com.a"])
        assertEquals(7, counts["com.b"])
    }

    @Test
    fun aLineWithoutANumberIsLeftOut() {
        assertTrue(LaunchStore.parseCounts("com.a=notanumber").isEmpty())
    }

    @Test
    fun theCountsAreWrittenAndReadAgain() {
        val text = LaunchStore.writeCounts(mapOf("com.a" to 2, "com.b" to 5))
        val counts = LaunchStore.parseCounts(text)
        assertEquals(2, counts["com.a"])
        assertEquals(5, counts["com.b"])
    }

    @Test
    fun theAppsThatWereOpenedAreReadWithTheirTime() {
        val text = "com.a\t100\ncom.b\t200"
        val stamps = LaunchStore.parseStamps(text)
        assertEquals(listOf("com.a", "com.b"), stamps.keys.toList())
        assertEquals(100L, stamps["com.a"])
        assertEquals(200L, stamps["com.b"])
    }

    @Test
    fun anEmptyFileHoldsNoApps() {
        assertTrue(LaunchStore.parseStamps("").isEmpty())
    }

    @Test
    fun anAppWithoutATimeIsStillThere() {
        val stamps = LaunchStore.parseStamps("com.a")
        assertEquals(1, stamps.size)
        assertEquals(0L, stamps["com.a"])
    }
}
