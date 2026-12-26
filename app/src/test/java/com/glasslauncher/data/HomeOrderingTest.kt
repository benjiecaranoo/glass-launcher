package com.glasslauncher.data

import com.glasslauncher.model.MoveDirection
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeOrderingTest {

    private val socialApps = setOf("Facebook", "Messenger", "TikTok")

    private fun isSocial(name: String) = name in socialApps

    @Test
    fun socialAppsComeFirst() {
        val items = listOf("Gmail", "Facebook", "Camera", "Messenger")
        val result = HomeOrdering.socialsFirst(items, isSocial = ::isSocial)
        assertEquals(listOf("Facebook", "Messenger", "Gmail", "Camera"), result)
    }

    @Test
    fun socialAppsKeepTheirRelativeOrder() {
        val items = listOf("Messenger", "Gmail", "Facebook")
        val result = HomeOrdering.socialsFirst(items, isSocial = ::isSocial)
        assertEquals(listOf("Messenger", "Facebook", "Gmail"), result)
    }

    @Test
    fun missingSocialAppsArePinnedInFrontOfTheRest() {
        val items = listOf("Gmail", "Camera")
        val missing = listOf("TikTok")
        val result = HomeOrdering.socialsFirst(items, missing, ::isSocial)
        assertEquals(listOf("TikTok", "Gmail", "Camera"), result)
    }

    @Test
    fun withoutSocialAppsTheOrderIsUntouched() {
        val items = listOf("Camera", "Gmail", "Browser")
        val result = HomeOrdering.socialsFirst(items, isSocial = ::isSocial)
        assertEquals(items, result)
    }

    @Test
    fun anEmptyHomeStaysEmpty() {
        assertEquals(emptyList<String>(), HomeOrdering.socialsFirst(emptyList<String>(), isSocial = ::isSocial))
    }

    @Test
    fun dockSwapReplacesTheSlot() {
        val dock = listOf("Phone", "Messages", "Camera", "Browser")
        val result = HomeOrdering.dockSwap(dock, 2, "Chrome") { a, b -> a == b }
        assertEquals(listOf("Phone", "Messages", "Chrome", "Browser"), result)
    }

    @Test
    fun dockSwapExchangesWithAnAppAlreadyOnTheDock() {
        val dock = listOf("Phone", "Messages", "Camera", "Browser")
        val result = HomeOrdering.dockSwap(dock, 3, "Camera") { a, b -> a == b }
        assertEquals(listOf("Phone", "Messages", "Browser", "Camera"), result)
    }

    @Test
    fun dockSwapLeavesTheDockAloneForAnUnknownSlot() {
        val dock = listOf("Phone", "Messages")
        val result = HomeOrdering.dockSwap(dock, 5, "Chrome") { a, b -> a == b }
        assertEquals(dock, result)
    }

    @Test
    fun dockSwapDoesNotDuplicateAnAppInItsOwnSlot() {
        val dock = listOf("Phone", "Messages", "Camera")
        val result = HomeOrdering.dockSwap(dock, 1, "Messages") { a, b -> a == b }
        assertEquals(dock, result)
    }

    @Test
    fun moveTargetMovesUpAndDownByARow() {
        assertEquals(2, HomeOrdering.moveTarget(6, count = 12, columns = 4, direction = MoveDirection.UP))
        assertEquals(10, HomeOrdering.moveTarget(6, count = 12, columns = 4, direction = MoveDirection.DOWN))
    }

    @Test
    fun moveTargetStaysInsideTheRow() {
        assertEquals(-1, HomeOrdering.moveTarget(4, count = 12, columns = 4, direction = MoveDirection.LEFT))
        assertEquals(-1, HomeOrdering.moveTarget(3, count = 12, columns = 4, direction = MoveDirection.RIGHT))
        assertEquals(5, HomeOrdering.moveTarget(4, count = 12, columns = 4, direction = MoveDirection.RIGHT))
        assertEquals(2, HomeOrdering.moveTarget(3, count = 12, columns = 4, direction = MoveDirection.LEFT))
    }

    @Test
    fun moveTargetRefusesToLeaveTheGrid() {
        assertEquals(-1, HomeOrdering.moveTarget(0, count = 12, columns = 4, direction = MoveDirection.UP))
        assertEquals(-1, HomeOrdering.moveTarget(11, count = 12, columns = 4, direction = MoveDirection.DOWN))
        assertEquals(-1, HomeOrdering.moveTarget(0, count = 12, columns = 4, direction = MoveDirection.LEFT))
    }

    @Test
    fun visiblePinLimitFollowsTheGrid() {
        assertEquals(20, HomeOrdering.visiblePinLimit(columns = 4, maxRows = 5))
        assertEquals(15, HomeOrdering.visiblePinLimit(columns = 3, maxRows = 5))
        assertEquals(0, HomeOrdering.visiblePinLimit(columns = 0, maxRows = 5))
    }
}
