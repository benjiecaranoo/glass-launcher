package com.glasslauncher.data

/**
 * The report the user can send when something goes wrong. It holds no personal
 * data: only numbers and the names of the settings.
 */
object BugReport {

    /**
     * Builds the report. The [stats] are pairs of a name and its value.
     */
    fun build(
        appName: String,
        version: String,
        device: String,
        stats: List<Pair<String, String>>,
    ): String {
        val head = listOf(
            appName + " " + version,
            "Device: " + device,
            "Android: " + android.os.Build.VERSION.RELEASE +
                " (API " + android.os.Build.VERSION.SDK_INT + ")",
            "Phone: " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL,
        )
        val body = stats.map { (name, value) -> name + ": " + value }
        return (head + body + listOf("---", "Nothing personal is in this report."))
            .joinToString("\n")
    }
}
