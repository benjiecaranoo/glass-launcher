package com.glasslauncher.data

import com.glasslauncher.model.MoveDirection

/**
 * The rules that decide what sits on the home screen and in the dock.
 *
 * They are deliberately free of Android types so they can be unit tested on the JVM,
 * without an emulator or a device.
 */
object HomeOrdering {

    /**
     * Social media apps first, then everything else, with the order inside each group
     * untouched, so a manual drag still counts. [missing] holds social apps that are
     * installed but not pinned yet.
     */
    fun <T> socialsFirst(
        items: List<T>,
        missing: List<T> = emptyList(),
        isSocial: (T) -> Boolean,
    ): List<T> {
        val socials = items.filter(isSocial)
        val others = items.filterNot(isSocial)
        return socials + missing + others
    }

    /**
     * Puts [entry] into [slot] of the dock. If the app is already on the dock the two
     * slots swap instead of duplicating it.
     */
    fun <T> dockSwap(
        dock: List<T>,
        slot: Int,
        entry: T,
        same: (T, T) -> Boolean,
    ): List<T> {
        if (slot !in dock.indices) return dock
        val updated = dock.toMutableList()
        val existing = updated.indexOfFirst { same(it, entry) }
        if (existing == slot) return dock
        if (existing >= 0) {
            val displaced = updated[slot]
            updated[slot] = entry
            updated[existing] = displaced
        } else {
            updated[slot] = entry
        }
        return updated
    }

    /**
     * The slot an entry lands on after a move, or -1 when the move is not possible.
     * Sideways moves stay inside the row, so an icon never lands in the next row
     * by accident.
     */
    fun moveTarget(index: Int, count: Int, columns: Int, direction: MoveDirection): Int {
        if (index < 0 || index >= count || columns < 1) return -1
        val delta = when (direction) {
            MoveDirection.UP -> -columns
            MoveDirection.DOWN -> columns
            MoveDirection.LEFT -> -1
            MoveDirection.RIGHT -> 1
        }
        if (direction == MoveDirection.LEFT && index % columns == 0) return -1
        if (direction == MoveDirection.RIGHT && (index + 1) % columns == 0) return -1
        val target = index + delta
        return if (target in 0 until count) target else -1
    }

    /**
     * Moves the entry at [index] one step in [direction] and returns the new list.
     * The list comes back unchanged when the move is not possible.
     */
    fun <T> moveWithin(
        items: List<T>,
        index: Int,
        columns: Int,
        direction: MoveDirection,
    ): List<T> {
        val target = moveTarget(index, items.size, columns, direction)
        if (target < 0 || target == index) return items
        return items.toMutableList().apply { add(target, removeAt(index)) }
    }

    /** How many icons fit on the home screen. */
    fun visiblePinLimit(columns: Int, maxRows: Int): Int =
        (columns * maxRows).coerceAtLeast(0)
}
