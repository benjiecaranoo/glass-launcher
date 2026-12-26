package com.glasslauncher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PageSlotsTest {

    @Test
    fun theSlotIsTheRowTimesTheColumnsPlusTheColumn() {
        val slot = PageSlots.slotAt(
            originX = 0f,
            originY = 0f,
            pointerX = 150f,
            pointerY = 250f,
            cellWidth = 100f,
            cellHeight = 90f,
            rowSpacing = 10f,
            columns = 4,
        )
        assertEquals(9, slot)
    }

    @Test
    fun theColumnNeverLeavesTheGrid() {
        val slot = PageSlots.slotAt(
            originX = 0f,
            originY = 0f,
            pointerX = 900f,
            pointerY = 0f,
            cellWidth = 100f,
            cellHeight = 90f,
            rowSpacing = 10f,
            columns = 4,
        )
        assertEquals(3, slot)
    }

    @Test
    fun theRowIsNeverNegative() {
        val slot = PageSlots.slotAt(
            originX = 0f,
            originY = 200f,
            pointerX = 0f,
            pointerY = 0f,
            cellWidth = 100f,
            cellHeight = 90f,
            rowSpacing = 10f,
            columns = 4,
        )
        assertEquals(0, slot)
    }

    @Test
    fun anUnknownCellSizeFallsBackToTheFirstSlot() {
        val slot = PageSlots.slotAt(
            originX = 0f,
            originY = 0f,
            pointerX = 120f,
            pointerY = 120f,
            cellWidth = 0f,
            cellHeight = 0f,
            rowSpacing = 0f,
            columns = 4,
        )
        assertEquals(0, slot)
    }
}
