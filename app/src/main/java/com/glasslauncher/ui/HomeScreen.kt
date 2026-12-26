package com.glasslauncher.ui

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import android.graphics.BitmapFactory
import com.glasslauncher.R
import com.glasslauncher.data.AppShortcut
import com.glasslauncher.data.Folder
import com.glasslauncher.data.FuzzyMatch
import com.glasslauncher.data.LibraryCategories
import com.glasslauncher.model.AppEntry
import com.glasslauncher.ui.PageSlots
import com.glasslauncher.ui.components.AppIconTile
import com.glasslauncher.ui.components.ClockHeader
import com.glasslauncher.ui.components.DragOverlayState
import com.glasslauncher.ui.components.PageGeometry
import com.glasslauncher.ui.components.DraggableAppTile
import com.glasslauncher.ui.theme.LocalPalette
import kotlin.math.PI
import kotlin.math.absoluteValue
import kotlin.math.roundToInt
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Live reshuffles are throttled so a fast drag never rebuilds the grid every frame. */
private const val REFLOW_INTERVAL_MS = 90L
/** How close to the screen edge a dragged icon has to be to flip the page. */
private val EDGE_ZONE_DP = 52.dp
/** How long the icon has to rest at the edge before the page turns. */
private const val EDGE_FLIP_DELAY_MS = 320L
private const val MAX_ROWS = 5
/** Room for the status bar and the top padding of a page. */
private val TOP_INSET = 28.dp
private val ROW_SPACING = 14.dp
private val DOCK_DROP_EXTRA = 40.dp
private val CHROME_HEIGHT = 196.dp
/** The bottom bar without the search pill, for short screens. */
private val COMPACT_CHROME_HEIGHT = 144.dp

/**
 * How many rows of icons fit on one page. The grid follows the height of the screen,
 * so a landscape phone (or a large font) gets shorter pages instead of a clipped grid.
 */
private fun rowsThatFit(screenHeight: Dp, iconSize: Dp, chromeHeight: Dp): Int {
    val cellHeight = iconSize + 32.dp
    val available = screenHeight - chromeHeight - TOP_INSET - 12.dp
    val rows = ((available + ROW_SPACING) / (cellHeight + ROW_SPACING)).toInt()
    return rows.coerceIn(1, MAX_ROWS)
}

@Composable
fun IosHome(
    state: com.glasslauncher.LauncherUiState,
    onLaunch: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    onReorder: (List<AppEntry>) -> Unit,
    onSetDockSlot: (Int, AppEntry) -> Unit,
    onReorderDock: (List<AppEntry>) -> Unit,
    onDropIntoFolder: (String, AppEntry) -> Unit,
    editing: Boolean,
    onEditModeChange: (Boolean) -> Unit,
    onRemoveFromHome: (AppEntry) -> Unit,
    dragOverlay: DragOverlayState,
    onOpenSettings: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    /** Opens the search overlay. */
    onOpenSearch: () -> Unit,
    /** Opens the app switcher, the apps that were opened last. */
    onOpenRecents: () -> Unit = {},
    /** Moves a whole home page to another place. */
    onMovePage: (Int, Int, Int) -> Unit = { _, _, _ -> },
    /** Dissolves a home page; its icons move to the end of the home screen. */
    onDeletePage: (Int, Int) -> Unit = { _, _ -> },
    /** Reads the quick actions of an app. */
    onLoadShortcuts: (String) -> Unit = {},
    /** Starts a quick action of an app. */
    onLaunchShortcut: (AppShortcut) -> Unit = {},
    /** Hides an app from the app library. */
    onToggleHidden: (AppEntry) -> Unit = {},
    /** The quick actions of every app that was opened already. */
    shortcutCache: Map<String, List<AppShortcut>> = emptyMap(),
    /** Takes an app off the home screen but leaves the empty cell behind. */
    onLeaveSpace: (AppEntry) -> Unit = {},
    /** Takes several apps off the home screen at once. */
    onRemoveMany: (Set<String>) -> Unit = {},
    /** Puts several apps into a folder at once. */
    onMoveManyToFolder: (String, List<AppEntry>) -> Unit = { _, _ -> },
    /** The dock stands on the right, for left-handed use. */
    dockOnRight: Boolean = false,
    /** The icons move down, so they can be reached with one thumb. */
    oneHanded: Boolean = false,
    /** The icons buzz when they are picked up. */
    haptics: Boolean = true,
    /** The apps that fit the hour of the day. */
    suggestedApps: List<AppEntry> = emptyList(),
    /** The apps that are opened the most. */
    mostUsedApps: List<AppEntry> = emptyList(),
    /** The heading of the row of suggestions. */
    suggestionTitle: String = "",
    /** The heading of the row of most used apps. */
    mostUsedTitle: String = "",
) {
    val palette = LocalPalette.current
    val pinned = state.pinned
    val config = LocalConfiguration.current
    val iconSizeDp = state.settings.iconSize.sizeDp.dp
    // The grid follows the height of the screen: a landscape phone or a large font
    // gets shorter pages instead of a clipped grid.
    // A short screen (landscape) drops the search pill from the bottom bar, which
    // leaves room for a second row of icons.
    val compact = config.screenHeightDp < 500
    val chromeHeight = if (compact) COMPACT_CHROME_HEIGHT else CHROME_HEIGHT
    val rowsPerPage = remember(config.screenHeightDp, iconSizeDp, compact) {
        rowsThatFit(config.screenHeightDp.dp, iconSizeDp, chromeHeight)
    }
    // The number of columns is a setting, so the grid, the pages and the drop
    // targets all follow it.
    val columns = state.settings.gridColumns
    val reduceMotion = state.settings.reduceMotion
    val pageSize = columns * rowsPerPage
    val homePages = ((pinned.size + pageSize - 1) / pageSize).coerceAtLeast(1)
    val totalPages = homePages + 1 // last page is the App Library
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { totalPages })
    val scope = rememberCoroutineScope()
    val appLibraryPage = totalPages - 1

    // Rotating the phone changes the number of pages, so the pager is moved back to
    // a page that still exists.
    LaunchedEffect(totalPages) {
        if (pagerState.currentPage > totalPages - 1) {
            pagerState.scrollToPage(totalPages - 1)
        }
    }

    var dockBounds by remember { mutableStateOf(Rect.Zero) }
    var dockHoverSlot by remember { mutableStateOf<Int?>(null) }
    // Edit mode: several icons can be picked at the same time.
    var selectedKeys by remember { mutableStateOf(emptySet<String>()) }
    var showFolderPicker by remember { mutableStateOf(false) }
    val selectedEntries = pinned.filter { it.key in selectedKeys }
    var screenWidthPx by remember { mutableFloatStateOf(0f) }
    val edgeZonePx = with(LocalDensity.current) { EDGE_ZONE_DP.toPx() }

    // Holding a dragged icon against the screen edge walks through the home pages,
    // so an icon can be carried to the next page while the finger stays down.
    LaunchedEffect(dragOverlay.gridDragging) {
        if (!dragOverlay.gridDragging) return@LaunchedEffect
        while (true) {
            delay(EDGE_FLIP_DELAY_MS)
            val x = dragOverlay.position.x
            val target = when {
                screenWidthPx <= 0f -> null
                x >= screenWidthPx - edgeZonePx -> {
                    val next = pagerState.currentPage + 1
                    if (next <= homePages - 1) next else null
                }
                x <= edgeZonePx -> {
                    val previous = pagerState.currentPage - 1
                    if (previous >= 0) previous else null
                }
                else -> null
            }
            if (target != null) {
                scope.launch { pagerState.animateScrollToPage(target) }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { screenWidthPx = it.size.width.toFloat() }
            .pointerInput(Unit) {
                // Swiping up from the bottom edge opens the search, the way the
                // assistant gesture works on other phones.
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val screenHeight = size.height.toFloat()
                    var travelled = 0f
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.isConsumed) break
                        travelled += change.positionChange().y
                        if (!change.pressed) break
                    }
                    if (travelled < -70f && down.position.y > screenHeight * 0.82f) {
                        onOpenSearch()
                    }
                }
            },
    ) {
        // The light theme lays a veil over the wallpaper, so dark text stays readable.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.scrim)
        )

        // The picture the user picked as the background.
        val wallpaperPath = state.settings.wallpaperPath
        if (wallpaperPath != null) {
            val maxPx = with(LocalDensity.current) {
                LocalConfiguration.current.screenWidthDp.dp.roundToPx()
            }
            var wallpaperImage by remember(wallpaperPath) { mutableStateOf<ImageBitmap?>(null) }
            LaunchedEffect(wallpaperPath) {
                wallpaperImage = withContext(Dispatchers.IO) {
                    decodeWallpaper(wallpaperPath, maxPx)
                }
            }
            wallpaperImage?.let { picture ->
                Image(
                    bitmap = picture,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(if (state.settings.wallpaperBlur) 14.dp else 0.dp),
                    contentScale = ContentScale.Crop,
                )
                // A veil over the picture, so the labels stay readable. How dark it is
                // is up to the user.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = state.settings.wallpaperDim))
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                // The dock on the right takes its own room.
                .padding(end = if (dockOnRight) 86.dp else 0.dp),
            // Only the neighbouring pages stay composed normally. While an icon is in
            // the air its own page has to survive, so the pager keeps a few more alive.
            beyondViewportPageCount = if (dragOverlay.gridDragging) 3 else 1,
        ) { page ->
            // iOS pages: the page that is coming in sits a little smaller.
            val pageDistance = (pagerState.currentPage - page + pagerState.currentPageOffsetFraction)
                .absoluteValue
            val pageScale = if (reduceMotion) {
                1f
            } else {
                1f - 0.06f * pageDistance.coerceIn(0f, 1f)
            }
            if (page < homePages) {
                HomePage(
                    pinned = pinned,
                    dragOverlay = dragOverlay,
                    pageIndex = page,
                    pageSize = pageSize,
                    columns = columns,
                    chromeHeight = chromeHeight,
                    currentPage = { pagerState.currentPage },
                    onCrossPageDrop = { entry, targetPage, slotInPage ->
                        val slot = (targetPage * pageSize + slotInPage.coerceIn(0, pageSize - 1))
                            .coerceIn(0, (pinned.size - 1).coerceAtLeast(0))
                        val target = pinned.getOrNull(slot)
                        if (target != null && target.isFolder && !entry.isFolder) {
                            // Dropped on a folder on another page: the app moves inside it.
                            onDropIntoFolder(target.key, entry)
                        } else {
                            val full = pinned.toMutableList()
                            full.removeAll { it.key == entry.key }
                            val index = slot.coerceIn(0, full.size)
                            full.add(index, entry)
                            onReorder(full)
                        }
                    },
                    homePages = homePages,
                    iconSize = state.settings.iconSize.sizeDp.dp,
                    showLabels = state.settings.showLabels,
                    dockBounds = dockBounds,
                    onDockHover = { dockHoverSlot = it },
                    onLaunch = onLaunch,
                    onAppLongPress = onAppLongPress,
                    onReorder = onReorder,
                    onDropOnDock = onSetDockSlot,
                    onDropIntoFolder = onDropIntoFolder,
                    editing = editing,
                    onEditModeChange = onEditModeChange,
                    onRemoveFromHome = onRemoveFromHome,
                    onLeaveSpace = onLeaveSpace,
                    reduceMotion = reduceMotion,
                    showClock = state.settings.showClockHome,
                    spacing = state.settings.gridSpacing.dp,
                    oneHanded = oneHanded,
                    haptics = haptics,
                    selectedKeys = selectedKeys,
                    onToggleSelect = { entry ->
                        selectedKeys = if (entry.key in selectedKeys) {
                            selectedKeys - entry.key
                        } else {
                            selectedKeys + entry.key
                        }
                    },
                    onOpenHomeSettings = onOpenHomeSettings,
                    isLoading = state.isLoading,
                    showDefaultButton = !state.isDefaultLauncher,
                    modifier = Modifier.graphicsLayer {
                        scaleX = pageScale
                        scaleY = pageScale
                    },
                )
            } else {
                AppLibraryPage(
                    apps = state.apps.filterNot { it.key in state.hiddenKeys },
                    columns = columns,
                    iconSize = state.settings.iconSize.sizeDp.dp,
                    showLabels = state.settings.showLabels,
                    pinnedKeys = state.pinnedKeys,
                    hiddenKeys = state.hiddenKeys,
                    shortcuts = shortcutCache,
                    recentKeys = state.recentKeys,
                    categories = state.libraryCategories,
                    suggestedApps = suggestedApps,
                    mostUsedApps = mostUsedApps,
                    suggestionTitle = suggestionTitle,
                    mostUsedTitle = mostUsedTitle,
                    onLaunch = onLaunch,
                    onAppLongPress = onAppLongPress,
                    onLoadShortcuts = onLoadShortcuts,
                    onLaunchShortcut = onLaunchShortcut,
                    onToggleHidden = onToggleHidden,
                    onRemoveFromHome = onRemoveFromHome,
                )
            }
        }

        // The dock on the right of the screen, for left-handed use.
        if (dockOnRight && pagerState.currentPage != appLibraryPage) {
            DockColumn(
                apps = state.dock,
                iconSize = state.settings.iconSize.sizeDp.dp,
                onBounds = { dockBounds = it },
                onLaunch = onLaunch,
                onAppLongPress = onAppLongPress,
                haptics = haptics,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }

        // Edge hint: shows which way the drag will carry the icon. It is drawn in the
        // draw phase, so following the finger never recomposes the home screen.
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    if (!dragOverlay.gridDragging) return@drawBehind
                    val width = size.width
                    if (width <= 0f) return@drawBehind
                    val x = dragOverlay.position.x
                    val bar = 8.dp.toPx()
                    if (x >= width - edgeZonePx) {
                        drawRect(
                            color = Color.White.copy(alpha = 0.16f),
                            topLeft = Offset(width - bar, 0f),
                            size = Size(bar, size.height),
                        )
                    } else if (x <= edgeZonePx) {
                        drawRect(
                            color = Color.White.copy(alpha = 0.16f),
                            topLeft = Offset.Zero,
                            size = Size(bar, size.height),
                        )
                    }
                },
        )

        // The button that opens the app switcher, top-left.
        IconButton(
            onClick = onOpenRecents,
            modifier = Modifier
                .align(Alignment.TopStart)
                .systemBarsPadding()
                .padding(4.dp),
        ) {
            RecentsIcon(tint = palette.onWallpaperMuted)
        }

        // Settings gear, top-right (over the status bar inset).
        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .systemBarsPadding()
                .padding(4.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = stringResource(R.string.settings_open),
                tint = palette.onWallpaperMuted,
            )
        }

        // Bottom chrome: page dots, Search pill, glass dock.
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .systemBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PageDots(
                count = totalPages,
                current = pagerState.currentPage,
                editing = editing,
                onSelect = { page -> scope.launch { pagerState.animateScrollToPage(page) } },
                onMovePage = { from, to -> onMovePage(from, to, pageSize) },
                onDeletePage = { page -> if (page < homePages) onDeletePage(page, pageSize) },
                onFlick = { step ->
                    scope.launch {
                        pagerState.animateScrollToPage(
                            (pagerState.currentPage + step).coerceIn(0, totalPages - 1)
                        )
                    }
                },
            )
            Spacer(Modifier.height(10.dp))
            if (editing && selectedKeys.isNotEmpty()) {
                SelectionBar(
                    count = selectedKeys.size,
                    onMoveToFolder = { showFolderPicker = true },
                    onRemove = {
                        onRemoveMany(selectedKeys)
                        selectedKeys = emptySet()
                    },
                    onDone = { selectedKeys = emptySet() },
                )
                Spacer(Modifier.height(10.dp))
            }
            if (pagerState.currentPage != appLibraryPage && !compact) {
                SearchPill(onClick = onOpenSearch)
                Spacer(Modifier.height(12.dp))
            }
            // iOS takes the dock away when the app library is open.
            if (pagerState.currentPage != appLibraryPage) {
                GlassDock(
                    apps = state.dock,
                    dragOverlay = dragOverlay,
                    iconSize = state.settings.iconSize.sizeDp.dp,
                    reduceMotion = reduceMotion,
                    dockMagnification = state.settings.dockMagnification,
                    highlightSlot = dockHoverSlot,
                    onBounds = { dockBounds = it },
                    onLaunch = onLaunch,
                    onAppLongPress = onAppLongPress,
                    onReorderDock = onReorderDock,
                )
            }
        }
    }

    if (showFolderPicker) {
        FolderPickerDialog(
            folders = state.folders,
            onDismiss = { showFolderPicker = false },
            onPick = { folderId ->
                onMoveManyToFolder(folderId, selectedEntries)
                selectedKeys = emptySet()
                showFolderPicker = false
            },
        )
    }
}

/**
 * The bar that appears when several icons are picked in edit mode.
 */
@Composable
private fun SelectionBar(
    count: Int,
    onMoveToFolder: () -> Unit,
    onRemove: () -> Unit,
    onDone: () -> Unit,
) {
    val palette = LocalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(palette.glass)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = count.toString(),
            color = palette.onWallpaper,
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.weight(1f))
        TextButton(onClick = onMoveToFolder) {
            Text(
                text = stringResource(R.string.action_move_to_folder_choice),
                color = palette.onWallpaper,
            )
        }
        TextButton(onClick = onRemove) {
            Text(
                text = stringResource(R.string.action_remove_selected),
                color = palette.onWallpaper,
            )
        }
        TextButton(onClick = onDone) {
            Text(
                text = stringResource(R.string.action_done),
                color = palette.onWallpaper,
            )
        }
    }
}

/** Asks which folder the picked icons should go into. */
@Composable
private fun FolderPickerDialog(
    folders: List<Folder>,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.action_move_to_folder_choice)) },
        text = {
            Column {
                if (folders.isEmpty()) {
                    Text(stringResource(R.string.folder_empty))
                }
                folders.forEach { folder ->
                    TextButton(
                        onClick = { onPick(folder.id) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(folder.name, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.back)) }
        },
    )
}

/** Reads the picture the user picked as the background, small enough to be quick. */
private fun decodeWallpaper(path: String, maxPx: Int): ImageBitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0) return@runCatching null
    var sample = 1
    while (bounds.outWidth / sample > maxPx || bounds.outHeight / sample > maxPx) {
        sample *= 2
    }
    val bitmap = BitmapFactory.decodeFile(
        path,
        BitmapFactory.Options().apply { inSampleSize = sample },
    ) ?: return@runCatching null
    bitmap.asImageBitmap()
}.getOrNull()

@Composable
private fun HomePage(
    pinned: List<AppEntry>,
    dragOverlay: DragOverlayState,
    pageIndex: Int,
    pageSize: Int,
    columns: Int,
    chromeHeight: Dp,
    currentPage: () -> Int,
    onCrossPageDrop: (AppEntry, Int, Int) -> Unit,
    homePages: Int,
    iconSize: Dp,
    showLabels: Boolean,
    dockBounds: Rect,
    onDockHover: (Int?) -> Unit,
    onLaunch: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    onReorder: (List<AppEntry>) -> Unit,
    onDropOnDock: (Int, AppEntry) -> Unit,
    onDropIntoFolder: (String, AppEntry) -> Unit,
    editing: Boolean,
    onEditModeChange: (Boolean) -> Unit,
    onRemoveFromHome: (AppEntry) -> Unit,
    onLeaveSpace: (AppEntry) -> Unit,
    reduceMotion: Boolean,
    selectedKeys: Set<String>,
    onToggleSelect: (AppEntry) -> Unit,
    onOpenHomeSettings: () -> Unit,
    isLoading: Boolean,
    showDefaultButton: Boolean,
    /** A big clock above the icons. */
    showClock: Boolean = false,
    /** The room between the icons. */
    spacing: Dp = 0.dp,
    /** The icons move down, so they can be reached with one thumb. */
    oneHanded: Boolean = false,
    /** The icons buzz when they are picked up. */
    haptics: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val start = pageIndex * pageSize
    val slice = pinned.subList(start, minOf(start + pageSize, pinned.size))

    Column(
        modifier = modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(
                top = if (oneHanded) 132.dp else 12.dp,
                bottom = chromeHeight,
            )
            .padding(horizontal = 14.dp),
    ) {
        if (showClock) {
            ClockHeader(modifier = Modifier.padding(bottom = 8.dp))
        }
        if (slice.isEmpty()) {
            EmptyPage(
                isLoading = isLoading,
                showDefaultButton = showDefaultButton,
                onOpenHomeSettings = onOpenHomeSettings,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            PageGrid(
                pinned = pinned,
                slice = slice,
                dragOverlay = dragOverlay,
                pageIndex = pageIndex,
                pageSize = pageSize,
                columns = columns,
                currentPage = currentPage,
                onCrossPageDrop = onCrossPageDrop,
                iconSize = iconSize,
                showLabels = showLabels,
                dockBounds = dockBounds,
                onDockHover = onDockHover,
                onLaunch = onLaunch,
                onAppLongPress = onAppLongPress,
                onReorder = onReorder,
                onDropOnDock = onDropOnDock,
                onDropIntoFolder = onDropIntoFolder,
                editing = editing,
                onEditModeChange = onEditModeChange,
                onRemoveFromHome = onRemoveFromHome,
                onLeaveSpace = onLeaveSpace,
                selectedKeys = selectedKeys,
                onToggleSelect = onToggleSelect,
                reduceMotion = reduceMotion,
                spacing = spacing,
                haptics = haptics,
            )
        }
    }
}

/**
 * 4-column page grid with live drag reorder and dock drop, same gesture model as
 * Clean Launcher: tap launches, long-press-release opens the sheet, long-press-drag moves.
 */
@Composable
private fun PageGrid(
    pinned: List<AppEntry>,
    slice: List<AppEntry>,
    dragOverlay: DragOverlayState,
    pageIndex: Int,
    pageSize: Int,
    columns: Int,
    currentPage: () -> Int,
    onCrossPageDrop: (AppEntry, Int, Int) -> Unit,
    iconSize: Dp,
    showLabels: Boolean,
    dockBounds: Rect,
    onDockHover: (Int?) -> Unit,
    onLaunch: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    onReorder: (List<AppEntry>) -> Unit,
    onDropOnDock: (Int, AppEntry) -> Unit,
    onDropIntoFolder: (String, AppEntry) -> Unit,
    editing: Boolean,
    onEditModeChange: (Boolean) -> Unit,
    onRemoveFromHome: (AppEntry) -> Unit,
    onLeaveSpace: (AppEntry) -> Unit,
    selectedKeys: Set<String>,
    onToggleSelect: (AppEntry) -> Unit,
    reduceMotion: Boolean,
    /** The room between the icons. */
    spacing: Dp = 0.dp,
    /** The icons buzz when they are picked up. */
    haptics: Boolean = true,
) {
    val palette = LocalPalette.current
    val hapticsFeedback = LocalHapticFeedback.current
    val density = LocalDensity.current
    val rowSpacingPx = with(density) { (ROW_SPACING + spacing).toPx() }
    val dockExtraPx = with(density) { DOCK_DROP_EXTRA.toPx() }
    val iconSizePx = with(density) { iconSize.toPx() }

    var order by remember(slice) { mutableStateOf(slice) }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var cellSize by remember { mutableStateOf(IntSize.Zero) }
    var hoverSlot by remember { mutableStateOf<Int?>(null) }
    var hoverFolderKey by remember { mutableStateOf<String?>(null) }
    var lastReflow by remember { mutableLongStateOf(0L) }
    // Where the folders sit on the screen, so a drag can find the one under the finger.
    val folderBounds = remember { mutableMapOf<String, Rect>() }

    // The iOS jiggle: one animation drives every icon, each with its own phase.
    val jiggle = rememberInfiniteTransition(label = "jiggle")
    val jigglePhase by jiggle.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "jigglePhase",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned {
                dragOverlay.pageGeometry[pageIndex] = PageGeometry(
                    origin = it.positionInRoot(),
                    cellWidth = cellSize.width.toFloat(),
                    cellHeight = cellSize.height.toFloat(),
                    rowSpacing = rowSpacingPx,
                )
            },
        verticalArrangement = Arrangement.spacedBy(ROW_SPACING + spacing),
    ) {
        order.chunked(columns).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                row.forEach { entry ->
                    key(entry.key) {
                    val isDragging = entry.key == draggingKey
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = spacing / 2)
                            .onGloballyPositioned {
                                if (cellSize == IntSize.Zero) cellSize = it.size
                                if (entry.isFolder) folderBounds[entry.key] = it.boundsInRoot()
                            }
                            .zIndex(if (isDragging) 1f else 0f),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        if (entry.key in selectedKeys) {
                            // The icon is picked, so it gets a light behind it.
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(percent = 24))
                                    .background(palette.pill)
                            )
                        }
                        if (entry.isGap) {
                            // An empty cell the user left behind.
                        } else {
                        if (entry.key == hoverFolderKey) {
                            // The folder under the finger lights up, so it is clear
                            // where the icon will land.
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(percent = 24))
                                    .background(palette.pill)
                            )
                        }
                        val phase = (entry.key.hashCode().let { if (it < 0) -it else it } % 100) / 100f
                        val angle = if (editing && !reduceMotion) {
                            sin((jigglePhase + phase) * 2f * PI.toFloat()) * 1.8f
                        } else {
                            0f
                        }
                        DraggableAppTile(
                            entry = entry,
                            iconSize = iconSize,
                            showLabel = showLabels,
                            allowMove = true,
                            onClick = {
                                if (editing) onToggleSelect(entry) else onLaunch(entry)
                            },
                            onLongPress = {
                                if (haptics) {
                                    hapticsFeedback.performHapticFeedback(
                                        HapticFeedbackType.LongPress
                                    )
                                }
                                onAppLongPress(entry)
                            },
                            onDragStart = { origin ->
                                draggingKey = entry.key
                                dragOffset = Offset.Zero
                                hoverSlot = null
                                lastReflow = 0L
                                onDockHover(null)
                                if (haptics) {
                                    hapticsFeedback.performHapticFeedback(
                                        HapticFeedbackType.TextHandleMove
                                    )
                                }
                                dragOverlay.entry = entry
                                dragOverlay.gridDragging = true
                                dragOverlay.position =
                                    origin + Offset(iconSizePx / 2f, iconSizePx / 2f)
                            },
                            onDrag = { delta, rootPosition ->
                                if (draggingKey != entry.key) return@DraggableAppTile
                                dragOverlay.position = rootPosition

                                // Plain comparisons instead of allocating a Rect on every
                                // pointer event.
                                val overDock = dockBounds.width > 0f &&
                                    rootPosition.x >= dockBounds.left &&
                                    rootPosition.x <= dockBounds.right &&
                                    rootPosition.y >= dockBounds.top - dockExtraPx &&
                                    rootPosition.y <= dockBounds.bottom

                                if (overDock) {
                                    val slot = ((rootPosition.x - dockBounds.left) /
                                        (dockBounds.width / columns))
                                        .toInt()
                                        .coerceIn(0, columns - 1)
                                    hoverSlot = slot
                                    onDockHover(slot)
                                    dragOffset += delta
                                    return@DraggableAppTile
                                }
                                if (hoverSlot != null) {
                                    hoverSlot = null
                                    onDockHover(null)
                                }

                                // A folder under the finger takes the app: the grid stops
                                // rearranging while the folder is highlighted instead.
                                val overFolder = if (entry.isFolder) {
                                    null
                                } else {
                                    folderBounds.entries.firstOrNull { (key, bounds) ->
                                        key != entry.key && bounds.contains(rootPosition)
                                    }?.key
                                }
                                if (overFolder != null) {
                                    if (hoverFolderKey != overFolder) hoverFolderKey = overFolder
                                    dragOffset += delta
                                    return@DraggableAppTile
                                }
                                if (hoverFolderKey != null) hoverFolderKey = null

                                val cellWidth = cellSize.width.toFloat()
                                val rowHeight = cellSize.height + rowSpacingPx
                                var offset = dragOffset + delta
                                val from = order.indexOfFirst { it.key == draggingKey }
                                if (from >= 0 && cellWidth > 0f && rowHeight > 0f) {
                                    val fromColumn = from % columns
                                    val fromRow = from / columns
                                    val fingerX = fromColumn * cellWidth + cellWidth / 2f + offset.x
                                    val fingerY = fromRow * rowHeight + rowHeight / 2f + offset.y
                                    val hoverColumn =
                                        (fingerX / cellWidth).toInt().coerceIn(0, columns - 1)
                                    val hoverRow = (fingerY / rowHeight).toInt().coerceAtLeast(0)
                                    val target = (hoverRow * columns + hoverColumn)
                                        .coerceIn(0, order.lastIndex)
                                    val now = SystemClock.uptimeMillis()
                                    if (target != from && now - lastReflow >= REFLOW_INTERVAL_MS) {
                                        lastReflow = now
                                        val columnShift = (target % columns) - fromColumn
                                        val rowShift = (target / columns) - fromRow
                                        order = order.toMutableList().apply {
                                            // Dropping an icon on an empty cell swaps
                                            // them, so the hole moves to where the icon
                                            // came from, the way it works on iOS.
                                            if (this[target].isGap) {
                                                val hole = this[target]
                                                this[target] = this[from]
                                                this[from] = hole
                                            } else {
                                                add(target, removeAt(from))
                                            }
                                        }
                                        offset -= Offset(
                                            columnShift * cellWidth,
                                            rowShift * rowHeight,
                                        )
                                    }
                                }
                                dragOffset = offset
                            },
                            onDragEnd = { moved ->
                                val key = draggingKey
                                val dropSlot = hoverSlot
                                val folderKey = hoverFolderKey
                                dragOverlay.entry = null
                                dragOverlay.gridDragging = false
                                draggingKey = null
                                dragOffset = Offset.Zero
                                hoverSlot = null
                                hoverFolderKey = null
                                onDockHover(null)
                                when {
                                    folderKey != null && key != null -> {
                                        val entry = order.firstOrNull { it.key == key }
                                        // Dropped on a folder: the app moves inside it.
                                        order = slice
                                        if (entry != null && !entry.isFolder) {
                                            onDropIntoFolder(folderKey, entry)
                                        }
                                    }
                                    dropSlot != null && key != null -> {
                                        val entry = order.firstOrNull { it.key == key }
                                        order = slice
                                        if (entry != null) onDropOnDock(dropSlot, entry)
                                    }
                                    !moved -> {
                                        if (key != null) order.firstOrNull { it.key == key }
                                            ?.let(onAppLongPress)
                                    }
                                    else -> {
                                        val targetPage = currentPage()
                                        if (targetPage != pageIndex) {
                                            // Released on another home page: put the icon there,
                                            // in the slot the finger was pointing at.
                                            val entry = order.firstOrNull { it.key == key }
                                            val geometry = dragOverlay.pageGeometry[targetPage]
                                            order = slice
                                            if (entry != null && geometry != null) {
                                                val slot = slotInPage(geometry, dragOverlay.position, columns)
                                                onCrossPageDrop(entry, targetPage, slot)
                                            }
                                        } else if (order.map { it.key } != slice.map { it.key }) {
                                            // Map the page-local order back onto the full pinned list.
                                            val full = pinned.toMutableList()
                                            val start = pageIndex * pageSize
                                            order.forEachIndexed { index, app ->
                                                if (start + index < full.size) full[start + index] = app
                                            }
                                            onReorder(full)
                                        }
                                    }
                                }
                            },
                            onDragAborted = {
                                dragOverlay.entry = null
                                dragOverlay.gridDragging = false
                                draggingKey = null
                                dragOffset = Offset.Zero
                                hoverSlot = null
                                hoverFolderKey = null
                                onDockHover(null)
                            },
                            modifier = (if (isDragging) {
                                // The icon is drawn by the floating overlay; this slot
                                // stays empty so the grid shows where it will land.
                                Modifier.alpha(0f)
                            } else {
                                Modifier
                            }).graphicsLayer {
                                // The icon wobbles around its top edge, the way iOS
                                // shakes the icons in edit mode.
                                rotationZ = angle
                                transformOrigin = TransformOrigin(0.5f, 0f)
                            },
                        )
                        if (editing) {
                            // The little minus button that takes the app off the home
                            // screen and leaves the empty cell behind, like iOS.
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .offset(x = 2.dp, y = (-6).dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF3C3C43))
                                    .clickable { onLeaveSpace(entry) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "−",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                        }
                        }
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Which slot of a page the finger is over, used when an icon is dropped on it. */
private fun slotInPage(geometry: PageGeometry, pointer: Offset, columns: Int): Int =
    PageSlots.slotAt(
        originX = geometry.origin.x,
        originY = geometry.origin.y,
        pointerX = pointer.x,
        pointerY = pointer.y,
        cellWidth = geometry.cellWidth,
        cellHeight = geometry.cellHeight,
        rowSpacing = geometry.rowSpacing,
        columns = columns,
    )

@Composable
private fun EmptyPage(
    isLoading: Boolean,
    showDefaultButton: Boolean,
    onOpenHomeSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (!isLoading) {
            Text(
                text = stringResource(R.string.empty_home),
                style = TextStyle(
                    color = LocalPalette.current.onWallpaper.copy(alpha = 0.8f),
                    fontSize = 14.sp,
                ),
                textAlign = TextAlign.Center,
            )
        }
        if (showDefaultButton) {
            Text(
                text = stringResource(R.string.set_default),
                style = TextStyle(color = Color(0xFF0A84FF), fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                modifier = Modifier
                    .padding(top = 12.dp)
                    .clickable(onClick = onOpenHomeSettings),
            )
        }
    }
}

@Composable
private fun AppLibraryPage(
    apps: List<AppEntry>,
    columns: Int,
    iconSize: Dp,
    showLabels: Boolean,
    pinnedKeys: Set<String>,
    hiddenKeys: Set<String>,
    shortcuts: Map<String, List<AppShortcut>>,
    recentKeys: List<String>,
    categories: Map<String, String>,
    /** The apps that fit the hour of the day. */
    suggestedApps: List<AppEntry> = emptyList(),
    /** The apps that are opened the most. */
    mostUsedApps: List<AppEntry> = emptyList(),
    /** The heading of the row of suggestions. */
    suggestionTitle: String = "",
    /** The heading of the row of most used apps. */
    mostUsedTitle: String = "",
    onLaunch: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    onLoadShortcuts: (String) -> Unit,
    onLaunchShortcut: (AppShortcut) -> Unit,
    onToggleHidden: (AppEntry) -> Unit,
    onRemoveFromHome: (AppEntry) -> Unit,
) {
    val palette = LocalPalette.current
    val recent = remember(apps, recentKeys) {
        recentKeys.mapNotNull { key -> apps.firstOrNull { it.key == key } }
    }
    var query by rememberSaveable { mutableStateOf("") }
    val sections = remember(apps, categories, query) {
        val needle = query.trim().lowercase()
        val visible = if (needle.isEmpty()) apps else apps.filter { it.searchKey.contains(needle) }
        LibraryCategories.order.mapNotNull { category ->
            val members = visible.filter { categories[it.packageName] == category }
            if (members.isEmpty()) null else category to members
        }
    }
    val removeHomeLabel = stringResource(R.string.action_remove_home)
    val hideLabel = stringResource(R.string.action_hide)
    val moreLabel = stringResource(R.string.action_more)
    // A few letters are enough: "gm" finds Gmail.
    val filtered = remember(apps, query) {
        if (query.isBlank()) {
            apps
        } else {
            FuzzyMatch.search(query, apps) { it.label }
        }
    }
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    // The letters of the rail, and the row each of them jumps to.
    val letterRows = remember(sections, recent) {
        val map = LinkedHashMap<String, Int>()
        var index = 1 // the title of the library comes first
        if (recent.isNotEmpty()) index += 1
        sections.forEach { (_, members) ->
            index += 1 // the heading of the group
            members.forEach { entry ->
                val letter = entry.label.trim().firstOrNull { it.isLetter() }
                    ?.uppercase()
                    ?.toString()
                    ?: "#"
                if (!map.containsKey(letter)) map[letter] = index
                index += 1
            }
        }
        map
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(top = 16.dp),
    ) {
        TextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(14.dp)),
            placeholder = { Text(stringResource(R.string.search_apps)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = palette.pill,
                unfocusedContainerColor = palette.pill,
                disabledContainerColor = palette.pill,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                cursorColor = palette.onWallpaper,
                focusedTextColor = palette.onWallpaper,
                unfocusedTextColor = palette.onWallpaper,
                focusedPlaceholderColor = palette.onWallpaperMuted,
                unfocusedPlaceholderColor = palette.onWallpaperMuted,
                focusedLeadingIconColor = palette.onWallpaperMuted,
                unfocusedLeadingIconColor = palette.onWallpaperMuted,
            ),
        )
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            state = gridState,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = CHROME_HEIGHT, top = 4.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                // The title scrolls away with the grid, the way it does on iOS.
                Text(
                    text = stringResource(R.string.app_library),
                    style = TextStyle(
                        color = palette.onWallpaper,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
            }
            if (suggestedApps.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SuggestionRow(
                        entries = suggestedApps,
                        title = suggestionTitle,
                        onLaunch = onLaunch,
                        onLongPress = onAppLongPress,
                        iconSize = iconSize,
                    )
                }
            }
            if (mostUsedApps.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SuggestionRow(
                        entries = mostUsedApps,
                        title = mostUsedTitle,
                        onLaunch = onLaunch,
                        onLongPress = onAppLongPress,
                        iconSize = iconSize,
                    )
                }
            }
            if (recent.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        Text(
                            text = stringResource(R.string.library_recents),
                            style = TextStyle(
                                color = palette.onWallpaper,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.padding(horizontal = 20.dp),
                        ) {
                            recent.take(10).forEach { entry ->
                                AppIconTile(
                                    entry = entry,
                                    onClick = { onLaunch(entry) },
                                    onLongClick = { onAppLongPress(entry) },
                                    iconSize = iconSize,
                                    showLabel = false,
                                )
                            }
                        }
                    }
                }
            }
            sections.forEach { (category, members) ->
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = category,
                        style = TextStyle(
                            color = palette.onWallpaper,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                    )
                }
                items(items = members, key = { it.key }, contentType = { "app" }) { entry ->
                LibraryTile(
                    entry = entry,
                    iconSize = iconSize,
                    showLabels = showLabels,
                    upActions = shortcuts[entry.packageName].orEmpty().map { shortcut ->
                        LibraryAction(shortcut.longLabel.ifBlank { shortcut.label }) {
                            onLaunchShortcut(shortcut)
                        }
                    },
                    downActions = listOfNotNull(
                        if (entry.key in pinnedKeys) {
                            LibraryAction(removeHomeLabel) { onRemoveFromHome(entry) }
                        } else {
                            null
                        },
                        if (entry.key !in hiddenKeys) {
                            LibraryAction(hideLabel) { onToggleHidden(entry) }
                        } else {
                            null
                        },
                    ),
                    moreLabel = moreLabel,
                    onRequestShortcuts = { onLoadShortcuts(entry.packageName) },
                    onMore = { onAppLongPress(entry) },
                    onLaunch = { onLaunch(entry) },
                    onLongPress = { onAppLongPress(entry) },
                )
                }
            }
        }
    }

        // The rail of letters on the right: tap one to jump to the first app that
        // starts with it.
        if (letterRows.size > 1) {
            ScrubberRail(
                letters = letterRows.keys.toList(),
                onPick = { letter ->
                    letterRows[letter]?.let { index ->
                        scope.launch { gridState.scrollToItem(index) }
                    }
                },
                tint = palette.onWallpaperMuted,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 2.dp),
            )
        }
    }
}

/** One button that slides out of an app in the app library. */
private data class LibraryAction(val label: String, val onClick: () -> Unit)

/**
 * An app in the app library. Swiping it up shows its quick actions, swiping it down
 * shows what can be done to the app itself, the way iOS does it.
 */
@Composable
private fun LibraryTile(
    entry: AppEntry,
    iconSize: Dp,
    showLabels: Boolean,
    upActions: List<LibraryAction>,
    downActions: List<LibraryAction>,
    moreLabel: String,
    onRequestShortcuts: () -> Unit,
    onMore: () -> Unit,
    onLaunch: () -> Unit,
    onLongPress: () -> Unit,
) {
    val palette = LocalPalette.current
    // 1 = the quick actions are open, -1 = the app actions are open.
    var open by remember(entry.key) { mutableStateOf(0) }
    var drag by remember(entry.key) { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val threshold = with(density) { 26.dp.toPx() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(entry.key) {
                detectVerticalDragGestures(
                    onDragStart = { drag = 0f },
                    onVerticalDrag = { change, amount ->
                        drag += amount
                        change.consume()
                    },
                    onDragEnd = {
                        val moved = drag
                        drag = 0f
                        open = when {
                            moved <= -threshold -> 1
                            moved >= threshold -> -1
                            else -> 0
                        }
                        if (open == 1) onRequestShortcuts()
                    },
                    onDragCancel = { drag = 0f },
                )
            },
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    // The icon steps aside a little so the buttons have room.
                    translationY = if (open == 0) 0f else -6.dp.toPx()
                }
        ) {
            AppIconTile(
                entry = entry,
                onClick = onLaunch,
                onLongClick = onLongPress,
                iconSize = iconSize,
                showLabel = showLabels,
            )
        }

        val actions = when (open) {
            1 -> upActions + LibraryAction(moreLabel, onMore)
            -1 -> downActions
            else -> emptyList()
        }
        AnimatedVisibility(visible = actions.isNotEmpty()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 4.dp),
            ) {
                actions.forEach { action ->
                    Text(
                        text = action.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onWallpaper,
                        maxLines = 1,
                        modifier = Modifier
                            .padding(bottom = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.pill)
                            .clickable {
                                open = 0
                                action.onClick()
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

/**
 * The page dots. A tap goes to that page, a vertical flick jumps a page, and in edit
 * mode the dots can be dragged to reorder the pages or long-pressed to dissolve one.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PageDots(
    count: Int,
    current: Int,
    editing: Boolean = false,
    onSelect: ((Int) -> Unit)? = null,
    onMovePage: ((Int, Int) -> Unit)? = null,
    onDeletePage: ((Int) -> Unit)? = null,
    onFlick: ((Int) -> Unit)? = null,
) {
    val palette = LocalPalette.current
    val density = LocalDensity.current
    val dotSize = if (editing) 18.dp else 7.dp
    val gap = if (editing) 14.dp else 6.dp
    val pitch = with(density) { (dotSize + gap).toPx() }
    var rowStartX by remember { mutableFloatStateOf(0f) }
    var draggedFrom by remember { mutableStateOf<Int?>(null) }
    var verticalDrag by remember { mutableFloatStateOf(0f) }

    fun indexAt(x: Float): Int {
        if (pitch <= 0f) return 0
        return ((x - rowStartX) / pitch).roundToInt().coerceIn(0, count - 1)
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(gap),
        modifier = Modifier
            .onGloballyPositioned { rowStartX = it.positionInRoot().x }
            .pointerInput(editing, count) {
                if (!editing) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset -> draggedFrom = indexAt(offset.x) },
                    onDragEnd = { draggedFrom = null },
                    onDragCancel = { draggedFrom = null },
                    onHorizontalDrag = { change, _ ->
                        val from = draggedFrom ?: return@detectHorizontalDragGestures
                        val to = indexAt(change.position.x)
                        if (to != from) {
                            onMovePage?.invoke(from, to)
                            draggedFrom = to
                        }
                    },
                )
            }
            .pointerInput(count, current) {
                detectVerticalDragGestures(
                    onVerticalDrag = { _, amount ->
                        verticalDrag += amount
                        val threshold = 28.dp.toPx()
                        if (verticalDrag <= -threshold) {
                            verticalDrag = 0f
                            onFlick?.invoke(1)
                        } else if (verticalDrag >= threshold) {
                            verticalDrag = 0f
                            onFlick?.invoke(-1)
                        }
                    },
                )
            },
    ) {
        repeat(count) { index ->
            val active = index == current
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(
                        if (active) palette.onWallpaper.copy(alpha = 0.95f)
                        else palette.onWallpaper.copy(alpha = 0.38f)
                    )
                    .then(
                        if (editing) {
                            Modifier.combinedClickable(
                                onClick = { onSelect?.invoke(index) },
                                onLongClick = { onDeletePage?.invoke(index) },
                            )
                        } else {
                            Modifier
                        }
                    )
            )
        }
    }
}

@Composable
private fun SearchPill(onClick: () -> Unit) {
    val palette = LocalPalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .background(palette.pill)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = stringResource(R.string.open_search),
            tint = palette.onWallpaperMuted,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.search_apps),
            style = TextStyle(color = palette.onWallpaperMuted, fontSize = 14.sp),
        )
    }
}

/** iOS-style dock: a translucent glass shelf with four icons and no labels. */
/**
 * The dock on the right of the screen, for left-handed use. The apps stand in a
 * column instead of a row.
 */
@Composable
private fun DockColumn(
    apps: List<AppEntry>,
    iconSize: Dp,
    onBounds: (Rect) -> Unit,
    onLaunch: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    haptics: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val hapticsFeedback = LocalHapticFeedback.current
    Column(
        modifier = modifier
            .width(86.dp)
            .systemBarsPadding()
            .padding(vertical = 12.dp, horizontal = 4.dp)
            .onGloballyPositioned { onBounds(it.boundsInRoot()) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        apps.forEach { entry ->
            AppIconTile(
                entry = entry,
                onClick = { onLaunch(entry) },
                onLongClick = {
                    if (haptics) {
                        hapticsFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    onAppLongPress(entry)
                },
                iconSize = iconSize,
                showLabel = false,
            )
        }
    }
}

@Composable
private fun GlassDock(
    apps: List<AppEntry>,
    dragOverlay: DragOverlayState,
    iconSize: Dp,
    reduceMotion: Boolean = false,
    /** Whether the icon under the finger grows. */
    dockMagnification: Boolean = true,
    highlightSlot: Int?,
    onBounds: (Rect) -> Unit,
    onLaunch: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    onReorderDock: (List<AppEntry>) -> Unit,
) {
    val palette = LocalPalette.current
    var order by remember(apps) { mutableStateOf(apps) }
    var dragKey by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var rowWidth by remember { mutableFloatStateOf(0f) }
    var lastReflow by remember { mutableLongStateOf(0L) }
    // Where the finger is in the dock, so the icon under it can grow.
    var pointerX by remember { mutableFloatStateOf(0f) }
    var touching by remember { mutableStateOf(false) }

    val count = order.size
    val cellWidth = if (count > 0) rowWidth / count else 0f
    val density = LocalDensity.current
    val iconSizePx = with(density) { iconSize.toPx() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(34.dp))
            .background(palette.glass)
            .border(1.dp, palette.glassBorder, RoundedCornerShape(34.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .onGloballyPositioned {
                rowWidth = it.size.width.toFloat()
                onBounds(it.boundsInRoot())
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        pointerX = down.position.x
                        touching = true
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            pointerX = change.position.x
                            if (!change.pressed) break
                        }
                        touching = false
                    }
                },
        ) {
            order.forEachIndexed { slot, entry ->
                val isDragging = entry.key == dragKey
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    if (highlightSlot == slot) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .padding(2.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color.White.copy(alpha = 0.22f))
                        )
                    }
                    DraggableAppTile(
                        entry = entry,
                        iconSize = iconSize,
                        showLabel = false,
                        onClick = { onLaunch(entry) },
                        onLongPress = { onAppLongPress(entry) },
                        onDragStart = { origin ->
                            dragKey = entry.key
                            dragOffset = Offset.Zero
                            lastReflow = 0L
                            dragOverlay.entry = entry
                            dragOverlay.position =
                                origin + Offset(iconSizePx / 2f, iconSizePx / 2f)
                        },
                        onDrag = { delta, rootPosition ->
                            if (dragKey != entry.key || cellWidth <= 0f) return@DraggableAppTile
                            dragOverlay.position = rootPosition
                            var offset = dragOffset + delta
                            val from = order.indexOfFirst { it.key == dragKey }
                            if (from >= 0) {
                                val center = from * cellWidth + cellWidth / 2f + offset.x
                                val target = (center / cellWidth).toInt().coerceIn(0, order.lastIndex)
                                val now = SystemClock.uptimeMillis()
                                if (target != from && now - lastReflow >= REFLOW_INTERVAL_MS) {
                                    lastReflow = now
                                    order = order.toMutableList().apply { add(target, removeAt(from)) }
                                    offset -= Offset((target - from) * cellWidth, 0f)
                                }
                            }
                            dragOffset = offset
                        },
                        onDragEnd = { moved ->
                            val key = dragKey
                            dragOverlay.entry = null
                            dragKey = null
                            dragOffset = Offset.Zero
                            if (!moved) {
                                if (key != null) order.firstOrNull { it.key == key }
                                    ?.let(onAppLongPress)
                            } else {
                                onReorderDock(order)
                            }
                        },
                        onDragAborted = { dragOverlay.entry = null },
                        modifier = (if (isDragging) {
                            Modifier.alpha(0f)
                        } else {
                            Modifier
                        }).graphicsLayer {
                            // iOS 16 dock: the icon under the finger grows and lifts.
                            if (cellWidth > 0f && !reduceMotion && dockMagnification) {
                                val center = slot * cellWidth + cellWidth / 2f
                                val distance = abs(center - pointerX)
                                val proximity = if (touching) {
                                    (1f - (distance / (cellWidth * 1.7f)).coerceIn(0f, 1f))
                                } else {
                                    0f
                                }
                                scaleX = 1f + 0.32f * proximity
                                scaleY = 1f + 0.32f * proximity
                                translationY = -8.dp.toPx() * proximity
                            }
                        },
                    )
                }
            }
        }
    }
}
