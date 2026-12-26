package com.glasslauncher.data

/**
 * When the launcher should be light and when it should be dark. The sun is not
 * calculated, but two hours of the day are close enough for a home screen.
 */
object ThemeSchedule {

    /** The hour the light theme starts. */
    const val DAY_START = 7

    /** The hour the dark theme starts. */
    const val DAY_END = 19

    /** True when the light theme fits the given hour of the day. */
    fun isLightAt(hour: Int): Boolean = hour in DAY_START until DAY_END
}
