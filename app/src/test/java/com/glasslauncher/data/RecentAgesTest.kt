package com.glasslauncher.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** The "when was this opened" labels of the app switcher. */
class RecentAgesTest {

    private val now = 1_700_000_000_000L

    @Test
    fun aFreshOpeningIsJustNow() {
        assertEquals(RecentAge.JUST_NOW, RecentAges.of(now, now))
        assertEquals(RecentAge.JUST_NOW, RecentAges.of(now - 30_000L, now))
    }

    @Test
    fun minutesHoursAndDaysAreCounted() {
        assertEquals(RecentAge.MINUTES, RecentAges.of(now - 5 * 60_000L, now))
        assertEquals(RecentAge.HOURS, RecentAges.of(now - 3 * 3_600_000L, now))
        assertEquals(RecentAge.DAYS, RecentAges.of(now - 2 * 86_400_000L, now))
        assertEquals(5, RecentAges.amount(RecentAge.MINUTES, now - 5 * 60_000L, now))
        assertEquals(3, RecentAges.amount(RecentAge.HOURS, now - 3 * 3_600_000L, now))
        assertEquals(2, RecentAges.amount(RecentAge.DAYS, now - 2 * 86_400_000L, now))
    }

    @Test
    fun anAppWithoutATimeIsUnknown() {
        assertEquals(RecentAge.UNKNOWN, RecentAges.of(0L, now))
    }
}
