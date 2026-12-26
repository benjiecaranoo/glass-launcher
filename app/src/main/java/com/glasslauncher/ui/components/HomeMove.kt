package com.glasslauncher.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import com.glasslauncher.R
import com.glasslauncher.data.HomeOrdering
import com.glasslauncher.model.AppEntry
import com.glasslauncher.model.MoveDirection

/**
 * Moves an icon on the home screen. It is null when the launcher does not offer
 * reordering, for example on the dock or in the app drawer.
 */
val LocalMoveHome = staticCompositionLocalOf<((AppEntry, MoveDirection) -> Unit)?> { null }

/**
 * The four move actions for the screen reader. Only the moves that are actually
 * possible are offered, so the reader never announces a move that cannot happen.
 */
@Composable
fun folderMoveActions(
    index: Int,
    count: Int,
    columns: Int = 4,
    onMove: (MoveDirection) -> Unit,
): List<CustomAccessibilityAction> {
    val upLabel = stringResource(R.string.a11y_move_up)
    val downLabel = stringResource(R.string.a11y_move_down)
    val leftLabel = stringResource(R.string.a11y_move_left)
    val rightLabel = stringResource(R.string.a11y_move_right)
    val actions = mutableListOf<CustomAccessibilityAction>()
    fun add(direction: MoveDirection, label: String) {
        if (HomeOrdering.moveTarget(index, count, columns, direction) < 0) return
        actions += CustomAccessibilityAction(label) {
            onMove(direction)
            true
        }
    }
    add(MoveDirection.UP, upLabel)
    add(MoveDirection.DOWN, downLabel)
    add(MoveDirection.LEFT, leftLabel)
    add(MoveDirection.RIGHT, rightLabel)
    return actions
}
