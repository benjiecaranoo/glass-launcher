package com.glasslauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The parts of the launcher that decide what is worth showing: the apps of the
 * hour, the theme of the day and the newest release.
 */
class SmartFeaturesTest {

    @Test
    fun theMorningIsForMailAndTheEveningForMessages() {
        assertEquals(Suggestions.Part.MORNING, Suggestions.partOf(8))
        assertEquals(Suggestions.Part.AFTERNOON, Suggestions.partOf(14))
        assertEquals(Suggestions.Part.EVENING, Suggestions.partOf(20))
        assertEquals(Suggestions.Part.NIGHT, Suggestions.partOf(2))
    }

    @Test
    fun theAppsOfTheHourAreSuggested() {
        val apps = listOf(
            "com.mail" to "Gmail",
            "com.chat" to "Messages",
            "com.notes" to "Notes",
        )
        val morning = Suggestions.suggest(8, apps, emptySet())
        assertTrue(morning.contains("com.mail"))
        val evening = Suggestions.suggest(20, apps, emptySet())
        assertTrue(evening.contains("com.chat"))
    }

    @Test
    fun appsThatAreAlreadyOnTheHomeScreenAreLeftOut() {
        val apps = listOf("com.mail" to "Gmail")
        val found = Suggestions.suggest(8, apps, setOf("com.mail"))
        assertFalse(found.contains("com.mail"))
    }

    @Test
    fun theLightThemeRunsFromSevenInTheMorningUntilSevenInTheEvening() {
        assertFalse(ThemeSchedule.isLightAt(6))
        assertTrue(ThemeSchedule.isLightAt(8))
        assertTrue(ThemeSchedule.isLightAt(18))
        assertFalse(ThemeSchedule.isLightAt(20))
    }

    @Test
    fun aNewerVersionIsFoundInTheReleaseFeed() {
        val answer = """
            {
              "tag_name": "v2.13",
              "name": "Glass Launcher 2.13",
              "body": "Touch and feel, and a safe home screen.",
              "html_url": "https://github.com/benjiecaranoo/glass-launcher/releases/tag/v2.13",
              "assets": [
                {"browser_download_url": "https://github.com/benjiecaranoo/glass-launcher/releases/download/v2.13/glass-launcher-v2.13.apk"}
              ]
            }
        """.trimIndent()
        val release = ReleaseInfo.parse(answer)
        assertNotNull(release)
        assertEquals("2.13", release?.version)
        assertTrue(release!!.isNewerThan("2.12"))
        assertFalse(release.isNewerThan("2.13"))
        assertTrue(release.downloadUrl.endsWith("glass-launcher-v2.13.apk"))
    }

    @Test
    fun anAnswerWithoutAReleaseIsIgnored() {
        assertNull(ReleaseInfo.parse("{}"))
        assertNull(ReleaseInfo.parse("not json"))
    }

    @Test
    fun versionsAreComparedNumberByNumber() {
        assertTrue(ReleaseInfo.compareVersions("2.10", "2.9") > 0)
        assertTrue(ReleaseInfo.compareVersions("2.9", "2.10") < 0)
        assertEquals(0, ReleaseInfo.compareVersions("2.12", "2.12"))
    }

    @Test
    fun theBugReportHoldsNoPersonalData() {
        val report = BugReport.build(
            appName = "Glass Launcher",
            version = "2.13",
            device = "Test phone",
            stats = listOf("Apps" to "42"),
        )
        assertTrue(report.contains("Glass Launcher 2.13"))
        assertTrue(report.contains("Apps: 42"))
        assertTrue(report.contains("Nothing personal"))
    }
}
