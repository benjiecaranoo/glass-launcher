package com.glasslauncher.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick as semanticsOnClick
import androidx.compose.ui.semantics.onLongClick as semanticsOnLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.glasslauncher.R
import com.glasslauncher.model.AppEntry
import com.glasslauncher.model.MoveDirection
import kotlinx.coroutines.withTimeoutOrNull

/**
 * A tap that opens an app. Nothing that happens here may take the launcher down,
 * so a failure is caught here and the launcher stays alive.
 */
private fun safeClick(onClick: () -> Unit) {
    try {
        onClick()
    } catch (error: Throwable) {
        android.util.Log.e("Launcher", "The tap could not be handled", error)
    }
}

/** Plain holder for the tile position, so it never touches the snapshot system. */
private class TileOrigin {
    var value: Offset = Offset.Zero
}

/**
 * Tap → [onClick]; long-press-release → [onLongPress]; long-press-drag → [onDrag] with
 * the delta plus the finger position in root coordinates, then [onDragEnd].
 *
 * The pre-long-press wait is a hand-rolled loop on purpose: a parent scroll/pager can
 * consume the gesture, and that must be treated as "cancelled", never as a long press.
 */
@Composable
fun DraggableAppTile(
    entry: AppEntry,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onDragStart: (rootPosition: Offset) -> Unit,
    onDrag: (delta: Offset, rootPosition: Offset) -> Unit,
    onDragEnd: (moved: Boolean) -> Unit,
    /** Called when the gesture is torn down before [onDragEnd] could run. */
    onDragAborted: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    iconSize: Dp = 60.dp,
    showLabel: Boolean = true,
    placeholderColor: Color = Color.White.copy(alpha = 0.18f),
    /** True on the home grid, where an icon can be moved with the screen reader. */
    allowMove: Boolean = false,
) {
    val haptics = LocalHapticFeedback.current
    // A plain holder, not a snapshot state: the origin is only read by the gesture, and
    // writing it on every layout pass would churn the snapshot system while scrolling.
    val tileOrigin = remember { TileOrigin() }
    // TalkBack cannot see a raw pointer gesture, so the tile carries its own click
    // and long-click actions. Without them the home screen would be unusable with
    // a screen reader.
    val openLabel = stringResource(R.string.a11y_open)
    val moveLabel = stringResource(R.string.a11y_move)
    // TalkBack cannot drag an icon, so the tile offers the four moves as extra
    // actions on the home grid.
    val moveHome = LocalMoveHome.current
    val upLabel = stringResource(R.string.a11y_move_up)
    val downLabel = stringResource(R.string.a11y_move_down)
    val leftLabel = stringResource(R.string.a11y_move_left)
    val rightLabel = stringResource(R.string.a11y_move_right)
    val moveActions = if (moveHome == null || !allowMove) {
        emptyList()
    } else {
        listOf(
            CustomAccessibilityAction(upLabel) {
                moveHome(entry, MoveDirection.UP)
                true
            },
            CustomAccessibilityAction(downLabel) {
                moveHome(entry, MoveDirection.DOWN)
                true
            },
            CustomAccessibilityAction(leftLabel) {
                moveHome(entry, MoveDirection.LEFT)
                true
            },
            CustomAccessibilityAction(rightLabel) {
                moveHome(entry, MoveDirection.RIGHT)
                true
            },
        )
    }

    AppTileBody(
        entry = entry,
        modifier = modifier
            .clearAndSetSemantics {
                contentDescription = entry.label
                role = Role.Button
                semanticsOnClick(label = openLabel) {
                    safeClick(onClick)
                    true
                }
                semanticsOnLongClick(label = moveLabel) {
                    onLongPress()
                    true
                }
                customActions = moveActions
            }
            .onGloballyPositioned {
                val position = it.positionInRoot()
                if (position != tileOrigin.value) tileOrigin.value = position
            }
            .pointerInput(entry.key) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var pickedUp = false
                    var finished = false
                    try {
                    // 0 = unresolved, 1 = lifted (a tap), 2 = cancelled (scroll / consumed)
                    var outcome = 0
                    val finishedBeforeTimeout = withTimeoutOrNull(
                        viewConfiguration.longPressTimeoutMillis
                    ) {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.isConsumed) {
                                outcome = 2
                                break
                            }
                            // Movement past touch slop means a scroll or fling, never a tap.
                            val moved = (change.position - down.position).getDistance()
                            if (moved > viewConfiguration.touchSlop) {
                                outcome = 2
                                break
                            }
                            if (!change.pressed) {
                                outcome = 1
                                break
                            }
                            // The pager (a parent) consumes in its own Main pass, which runs
                            // after ours; the Final pass is where that consumption is visible.
                            val finalEvent = awaitPointerEvent(PointerEventPass.Final)
                            val finalChange = finalEvent.changes.firstOrNull { it.id == down.id }
                            if (finalChange?.isConsumed == true) {
                                outcome = 2
                                break
                            }
                        }
                        true
                    }

                    if (finishedBeforeTimeout != null) {
                        // Released or taken over before the long press: tap, or do nothing.
                        if (outcome == 1) safeClick(onClick)
                        return@awaitEachGesture
                    }

                    // Long press reached: the tile is now picked up.
                    pickedUp = true
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onDragStart(tileOrigin.value)

                    var moved = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val delta = change.positionChange()
                        if (delta != Offset.Zero) {
                            change.consume()
                            moved = true
                            onDrag(delta, tileOrigin.value + change.position)
                        }
                    }
                    finished = true
                    onDragEnd(moved)
                    } finally {
                        // The gesture can be torn down while the icon is still in the air,
                        // for example when the page it came from is recycled. The floating
                        // icon has to be put away even then.
                        if (pickedUp && !finished) onDragAborted?.invoke()
                    }
                }
            },
        iconSize = iconSize,
        showLabel = showLabel,
        placeholderColor = placeholderColor,
    )
}
