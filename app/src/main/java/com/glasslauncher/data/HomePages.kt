package com.glasslauncher.data

/**
 * The home screen is one long list of icons that is cut into pages. The rules for
 * cutting, moving and dissolving a page are plain arithmetic, so they can be unit
 * tested on the JVM.
 */
object HomePages {

    /** Cuts the home list into pages of [pageSize] icons. The last page may be shorter. */
    fun <T> pages(items: List<T>, pageSize: Int): List<List<T>> {
        if (pageSize <= 0) return if (items.isEmpty()) emptyList() else listOf(items)
        return items.chunked(pageSize)
    }

    /** How many pages the home screen has. */
    fun pageCount(itemCount: Int, pageSize: Int): Int {
        if (pageSize <= 0) return 0
        return (itemCount + pageSize - 1) / pageSize
    }

    /**
     * Moves a whole page to another place, keeping the icons inside it together.
     */
    fun <T> movePage(items: List<T>, pageSize: Int, from: Int, to: Int): List<T> {
        val pages = pages(items, pageSize)
        if (from !in pages.indices || to !in pages.indices || from == to) return items
        val reordered = pages.toMutableList()
        val page = reordered.removeAt(from)
        reordered.add(to.coerceIn(0, reordered.size), page)
        return reordered.flatten()
    }

    /**
     * Dissolves a page: its icons move to the end of the home screen, so nothing is
     * lost. The page itself is gone once the list is cut into pages again.
     */
    fun <T> dissolvePage(items: List<T>, pageSize: Int, page: Int): List<T> {
        val pages = pages(items, pageSize)
        if (page !in pages.indices) return items
        val remaining = pages.toMutableList().also { it.removeAt(page) }
        return remaining.flatten() + pages[page]
    }
}
