package com.glasslauncher.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glasslauncher.model.AppEntry
import com.glasslauncher.ui.theme.IconShape
import com.glasslauncher.ui.theme.LocalIconShape

/** Injected by [com.glasslauncher.ui.LauncherApp] so tiles can load icons lazily. */
val LocalIconLoader = staticCompositionLocalOf<suspend (AppEntry) -> ImageBitmap?> { { _ -> null } }

/** Pre-decoded icons. Reading a key here subscribes the tile to that key only. */
val LocalIconCache = staticCompositionLocalOf<SnapshotStateMap<String, ImageBitmap>> {
    mutableStateMapOf()
}

/** Notification counts per package, for the little red badge on an icon. */
val LocalBadgeCounts = staticCompositionLocalOf<SnapshotStateMap<String, Int>> {
    mutableStateMapOf()
}

@Composable
fun rememberAppIcon(entry: AppEntry): ImageBitmap? {
    LocalIconCache.current[entry.key]?.let { return it }
    val loader = LocalIconLoader.current
    return produceState<ImageBitmap?>(initialValue = null, key1 = entry.key) {
        // A broken icon is not a reason to crash the launcher.
        try {
            value = loader(entry)
        } catch (cancellation: kotlinx.coroutines.CancellationException) {
            throw cancellation
        } catch (error: Throwable) {
            value = null
        }
    }.value
}

/** iOS corner geometry: roughly a third of the icon width. */
val SquircleShape = RoundedCornerShape(percent = 24)

/** The shape an icon is drawn with. The user can pick one in the settings. */
@Composable
fun iconShapeFor(shape: IconShape = LocalIconShape.current): Shape = when (shape) {
    IconShape.SQUIRCLE -> RoundedCornerShape(percent = 24)
    IconShape.CIRCLE -> CircleShape
    IconShape.ROUNDED -> RoundedCornerShape(16.dp)
}

/** iOS label style: white, medium weight, soft shadow so it survives any wallpaper. */
val iosLabelStyle = TextStyle(
    fontSize = 12.sp,
    fontWeight = FontWeight.Medium,
    color = Color.White,
    shadow = Shadow(
        color = Color(0x99000000),
        offset = Offset(0f, 1.5f),
        blurRadius = 5f,
    ),
)

@Composable
fun AppTileBody(
    entry: AppEntry,
    modifier: Modifier = Modifier,
    iconSize: Dp = 60.dp,
    showLabel: Boolean = true,
    placeholderColor: Color = Color.White.copy(alpha = 0.18f),
    pinned: Boolean = false,
) {
    val icon = rememberAppIcon(entry)
    val iconShape = iconShapeFor()
    Column(
        modifier = modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.size(iconSize), contentAlignment = Alignment.Center) {
            if (entry.isFolder) {
                FolderIcon(entry = entry, size = iconSize, shape = iconShape)
            } else if (icon != null) {
                Image(
                    bitmap = icon,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().clip(iconShape),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(iconShape)
                        .background(placeholderColor)
                )
            }

            val badge = LocalBadgeCounts.current[entry.packageName] ?: 0
            if (badge > 0) {
                NotificationBadge(
                    count = badge,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 6.dp, y = (-6).dp),
                )
            }
        }
        if (showLabel) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = entry.label,
                style = iosLabelStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            if (pinned) {
                Spacer(Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.8f))
                )
            }
        }
    }
}

/**
 * The icon of a folder: the apps inside it, up to nine of them in a 3 x 3 grid, the
 * way iOS draws a folder.
 */
@Composable
private fun FolderIcon(entry: AppEntry, size: Dp, shape: Shape) {
    val members = entry.folderMembers.take(9)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.20f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(size * 0.10f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            for (row in 0 until 3) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    for (column in 0 until 3) {
                        val member = members.getOrNull(row * 3 + column)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (member != null) {
                                val memberIcon = rememberAppIcon(member)
                                if (memberIcon != null) {
                                    Image(
                                        bitmap = memberIcon,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(percent = 30)),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(percent = 30))
                                            .background(Color.White.copy(alpha = 0.25f)),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * The little red count on the icon, the way iOS shows unread notifications.
 */
@Composable
private fun NotificationBadge(count: Int, modifier: Modifier = Modifier) {
    val text = if (count > 99) "99+" else count.toString()
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
            .clip(CircleShape)
            .background(Color(0xFFE53935))
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconTile(
    entry: AppEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    iconSize: Dp = 60.dp,
    showLabel: Boolean = true,
    placeholderColor: Color = Color.White.copy(alpha = 0.18f),
    pinned: Boolean = false,
    /** Extra actions for the screen reader, for example moving an icon. */
    extraActions: List<CustomAccessibilityAction> = emptyList(),
) {
    AppTileBody(
        entry = entry,
        modifier = modifier
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .semantics(mergeDescendants = true) { customActions = extraActions },
        iconSize = iconSize,
        showLabel = showLabel,
        placeholderColor = placeholderColor,
        pinned = pinned,
    )
}
