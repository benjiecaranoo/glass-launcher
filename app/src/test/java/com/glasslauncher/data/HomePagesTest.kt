package com.glasslauncher.data

import org.junit.Assert.assertEquals
import org.junit.Test

class HomePagesTest {

    private val apps = listOf("a", "b", "c", "d", "e", "f", "g")

    @Test
    fun theHomeScreenIsCutIntoPages() {
        assertEquals(listOf(listOf("a", "b", "c"), listOf("d", "e", "f"), listOf("g")), HomePages.pages(apps, 3))
    }

    @Test
    fun thePageCountFollowsTheIcons() {
        assertEquals(3, HomePages.pageCount(itemCount = 7, pageSize = 3))
        assertEquals(1, HomePages.pageCount(itemCount = 3, pageSize = 3))
        assertEquals(0, HomePages.pageCount(itemCount = 0, pageSize = 3))
    }

    @Test
    fun aPageMovesWithItsIcons() {
        val result = HomePages.movePage(apps, pageSize = 3, from = 0, to = 2)
        assertEquals(listOf("d", "e", "f", "g", "a", "b", "c"), result)
    }

    @Test
    fun aPageCannotBeMovedOutsideTheHomeScreen() {
        assertEquals(apps, HomePages.movePage(apps, pageSize = 3, from = 5, to = 1))
        assertEquals(apps, HomePages.movePage(apps, pageSize = 3, from = 0, to = 0))
    }

    @Test
    fun dissolvingAPageKeepsEveryIcon() {
        val result = HomePages.dissolvePage(apps, pageSize = 3, page = 0)
        assertEquals(listOf("d", "e", "f", "g", "a", "b", "c"), result)
        assertEquals(apps.size, result.size)
    }

    @Test
    fun dissolvingTheLastPageKeepsTheOrder() {
        val result = HomePages.dissolvePage(apps, pageSize = 3, page = 2)
        assertEquals(apps, result)
    }
}
