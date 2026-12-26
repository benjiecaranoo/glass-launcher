package com.glasslauncher.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.glasslauncher.model.AppEntry

/**
 * The icon that follows the finger while a tile is being dragged.
 *
 * The dragged tile itself stays in its grid slot (invisible), so the grid keeps a hole
 * where the icon will land, and a copy of the icon floats above everything else.
 */
class DragOverlayState {
    var entry by mutableStateOf<AppEntry?>(null)
    var position by mutableStateOf(Offset.Zero)

    /** True while a grid icon is being dragged, so the pager can follow the finger. */
    var gridDragging by mutableStateOf(false)

    /** Where each page's grid sits, so a drop on another page can be placed. */
    val pageGeometry = mutableMapOf<Int, PageGeometry>()
}

/** Layout of one page's grid: its origin plus the cell size it uses. */
data class PageGeometry(
    val origin: Offset,
    val cellWidth: Float,
    val cellHeight: Float,
    val rowSpacing: Float,
)

/**
 * The floating icon is moved with a graphics-layer translation instead of a layout
 * offset: the transform happens while drawing, so following the finger never re-measures
 * or re-lays-out the home screen. That is what keeps the drag at full frame rate.
 */
@Composable
fun DragOverlay(
    state: DragOverlayState,
    iconSize: Dp,
    modifier: Modifier = Modifier,
) {
    val entry = state.entry ?: return
    val density = LocalDensity.current
    val iconPx = with(density) { iconSize.toPx() }
    var origin by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.positionInRoot() },
    ) {
        Box(
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    translationX = state.position.x - origin.x - iconPx / 2f
                    translationY = state.position.y - origin.y - iconPx / 2f
                    scaleX = 1.15f
                    scaleY = 1.15f
                },
            contentAlignment = Alignment.Center,
        ) {
            AppTileBody(entry = entry, iconSize = iconSize, showLabel = false)
        }
    }
}
