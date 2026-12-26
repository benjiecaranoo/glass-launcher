package com.glasslauncher.data

/**
 * The newest release of the launcher on GitHub. The answer of the release feed is
 * plain text, so it is read here instead of with a library that cannot be tested.
 */
data class ReleaseInfo(
    val tag: String,
    val name: String,
    val notes: String,
    val downloadUrl: String,
    val pageUrl: String,
) {
    /** The version of the release, for example "2.12". */
    val version: String get() = tag.removePrefix("v").trim()

    /** True when the release is newer than the version that is running. */
    fun isNewerThan(current: String): Boolean = compareVersions(version, current) > 0

    companion object {
        /**
         * Reads a release out of the answer of the GitHub release feed. Returns null
         * when the text does not hold a release.
         */
        fun parse(text: String): ReleaseInfo? {
            val tag = field(text, "tag_name") ?: return null
            val name = field(text, "name") ?: tag
            val pageUrl = field(text, "html_url") ?: return null
            return ReleaseInfo(
                tag = tag,
                name = name,
                notes = notesOf(text),
                downloadUrl = downloadOf(text),
                pageUrl = pageUrl,
            )
        }

        /**
         * Compares two versions, for example "2.10" and "2.9". The numbers are
         * compared one by one, so 2.10 is newer than 2.9.
         */
        fun compareVersions(left: String, right: String): Int {
            val a = left.trim().removePrefix("v").split('.')
            val b = right.trim().removePrefix("v").split('.')
            val size = maxOf(a.size, b.size)
            for (index in 0 until size) {
                val first = a.getOrNull(index)?.toIntOrNull() ?: 0
                val second = b.getOrNull(index)?.toIntOrNull() ?: 0
                if (first != second) return first.compareTo(second)
            }
            return 0
        }

        /** The value of one field of the answer. */
        private fun field(text: String, name: String): String? {
            val pattern = Regex("\"" + Regex.escape(name) + "\"\\s*:\\s*\"([^\"]*)\"")
            return pattern.find(text)?.groupValues?.get(1)
        }

        /** The body of the release, without the tags of the markdown. */
        private fun notesOf(text: String): String {
            val start = text.indexOf("\"body\"")
            if (start < 0) return ""
            val from = text.indexOf('"', start + 7)
            if (from < 0) return ""
            val end = text.indexOf("\"", from + 1)
            if (end < 0) return ""
            return text.substring(from + 1, end)
                .replace("\\r\\n", " ")
                .replace("\\n", " ")
                .trim()
        }

        /** The link of the APK of the release. */
        private fun downloadOf(text: String): String {
            val pattern = Regex("\"browser_download_url\"\\s*:\\s*\"([^\"]*\\.apk)\"")
            return pattern.find(text)?.groupValues?.get(1) ?: ""
        }
    }
}
