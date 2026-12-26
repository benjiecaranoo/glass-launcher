package com.glasslauncher.data

/**
 * Finds an app by a few letters, the way a launcher should: "gm" finds "Gmail" and
 * "wh" finds "WhatsApp". The rules are plain text, so they can be unit tested.
 */
object FuzzyMatch {

    /**
     * The score of [text] for [query], or null when the query does not fit the text.
     * A higher score is a better match.
     */
    fun score(query: String, text: String): Int? {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) return 0
        val haystack = text.lowercase()
        if (haystack.isEmpty()) return null

        // A plain hit is always the best one.
        val direct = haystack.indexOf(needle)
        if (direct >= 0) {
            // The start of the name is worth more than the end of it.
            val wordStart = direct == 0 || !haystack[direct - 1].isLetterOrDigit()
            return 1000 - direct + if (wordStart) 200 else 0
        }

        // Otherwise the letters have to follow each other, in order.
        var score = 0
        var index = 0
        var previous = -1
        for (letter in needle) {
            val found = haystack.indexOf(letter, index)
            if (found < 0) return null
            val wordStart = found == 0 || !haystack[found - 1].isLetterOrDigit()
            score += 10
            if (wordStart) score += 25
            if (previous == found - 1) score += 15
            previous = found
            index = found + 1
        }
        return score
    }

    /**
     * The items that match [query], the best one first. The order of the items that
     * score the same is kept, so the list does not jump around while typing.
     */
    fun <T> search(query: String, items: List<T>, text: (T) -> String): List<T> {
        val needle = query.trim()
        if (needle.isEmpty()) return items
        return items
            .mapNotNull { item -> score(needle, text(item))?.let { item to it } }
            .sortedByDescending { it.second }
            .map { it.first }
    }
}
