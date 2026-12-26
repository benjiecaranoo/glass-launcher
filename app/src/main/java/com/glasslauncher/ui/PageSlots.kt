package com.glasslauncher.ui

/**
 * Which slot of a page a finger is pointing at, used when an icon is dropped on
 * another page. Pure arithmetic so it can be unit tested.
 */
object PageSlots {

    fun slotAt(
        originX: Float,
        originY: Float,
        pointerX: Float,
        pointerY: Float,
        cellWidth: Float,
        cellHeight: Float,
        rowSpacing: Float,
        columns: Int,
    ): Int {
        if (cellWidth <= 0f || columns <= 0) return 0
        val column = ((pointerX - originX) / cellWidth)
            .toInt()
            .coerceIn(0, columns - 1)
        val rowHeight = cellHeight + rowSpacing
        val row = if (rowHeight > 0f) {
            ((pointerY - originY) / rowHeight).toInt().coerceAtLeast(0)
        } else {
            0
        }
        return row * columns + column
    }
}
