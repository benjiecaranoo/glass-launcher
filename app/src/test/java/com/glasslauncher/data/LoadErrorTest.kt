package com.glasslauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The error text on the recovery screen. */
class LoadErrorTest {

    @Test
    fun describesTheTypeAndTheMessage() {
        val text = LoadError.describe(IllegalStateException("no apps could be read"))
        assertEquals("IllegalStateException: no apps could be read", text)
    }

    @Test
    fun survivesAnErrorWithoutAMessage() {
        val text = LoadError.describe(RuntimeException())
        assertTrue(text.startsWith("RuntimeException:"))
        assertTrue(text.endsWith("no message"))
    }
}
