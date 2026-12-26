package com.glasslauncher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glasslauncher.R
import com.glasslauncher.data.RecentAge
import com.glasslauncher.data.RecentAges
import com.glasslauncher.data.RecentApp
import com.glasslauncher.model.AppEntry
import com.glasslauncher.ui.components.iconShapeFor
import com.glasslauncher.ui.components.rememberAppIcon
import com.glasslauncher.ui.theme.LocalPalette
import kotlinx.coroutines.launch

/**
 * The app switcher: the apps that were opened last, as cards. The newest one is
 * the first card, the card can be swiped up to be forgotten, and a tap opens the app.
 */
@Composable
fun AppSwitcher(
    recentApps: List<RecentApp>,
    apps: List<AppEntry>,
    onLaunch: (AppEntry) -> Unit,
    onForget: (String) -> Unit,
    onClearAll: () -> Unit,
    onClose: () -> Unit,
) {
    val palette = LocalPalette.current
    val byKey = remember(apps) { apps.associateBy { it.key } }
    // An app that was uninstalled is not shown, there is nothing to open.
    val cards = remember(recentApps, byKey) {
        recentApps.mapNotNull { recent -> byKey[recent.key]?.let { recent to it } }
    }
    val now = remember(cards) { System.currentTimeMillis() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.74f)),
        contentAlignment = Alignment.Center,
    ) {
        if (cards.isEmpty()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.recent_empty),
                    color = Color.White,
                    fontSize = 16.sp,
                )
                TextButton(onClick = onClose) {
                    Text(stringResource(R.string.recent_close), color = palette.onWallpaperMuted)
                }
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { cards.size })
            val scope = rememberCoroutineScope()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.recent_title),
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    TextButton(onClick = onClearAll) {
                        Text(
                            text = stringResource(R.string.recent_clear),
                            color = palette.onWallpaperMuted,
                        )
                    }
                }
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    pageSpacing = 12.dp,
                ) { page ->
                    val (recent, entry) = cards[page]
                    SwitcherCard(
                        entry = entry,
                        recent = recent,
                        now = now,
                        onLaunch = { onLaunch(entry) },
                        onForget = { onForget(recent.key) },
                    )
                }
                // A small icon for every app, so one tap is enough to switch.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                ) {
                    cards.forEachIndexed { index, (_, entry) ->
                        val icon = rememberAppIcon(entry)
                        val selected = index == pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    Color.White.copy(alpha = if (selected) 0.22f else 0.08f)
                                )
                                .border(
                                    1.dp,
                                    Color.White.copy(alpha = if (selected) 0.30f else 0.14f),
                                    CircleShape,
                                )
                                .clickable { scope.launch { pagerState.animateScrollToPage(index) } },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (icon != null) {
                                Image(
                                    bitmap = icon,
                                    contentDescription = entry.label,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(iconShapeFor()),
                                )
                            } else {
                                Text(
                                    text = entry.label.take(1),
                                    color = Color.White,
                                    fontSize = 14.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * One card of the switcher. It can be swiped up to be forgotten, and a tap opens
 * the app.
 */
@Composable
private fun SwitcherCard(
    entry: AppEntry,
    recent: RecentApp,
    now: Long,
    onLaunch: () -> Unit,
    onForget: () -> Unit,
) {
    var drag by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val threshold = with(density) { 110.dp.toPx() }
    val shape = RoundedCornerShape(30.dp)
    val icon = rememberAppIcon(entry)

    Box(
        modifier = Modifier
            .fillMaxWidth(0.82f)
            .fillMaxHeight(0.52f)
            .graphicsLayer { translationY = drag }
            .pointerInput(entry.key) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (drag < -threshold) onForget() else drag = 0f
                    },
                    onDragCancel = { drag = 0f },
                    onVerticalDrag = { _, amount -> drag += amount },
                )
            }
            .clip(shape)
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
            .clickable { onLaunch() },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp),
        ) {
            if (icon != null) {
                Image(
                    bitmap = icon,
                    contentDescription = entry.label,
                    modifier = Modifier
                        .size(96.dp)
                        .clip(iconShapeFor()),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White.copy(alpha = 0.14f)),
                )
            }
            Text(
                text = entry.label,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp),
            )
            Text(
                text = ageLabel(recent, now),
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

/** The line under the name of the app: when it was opened for the last time. */
@Composable
private fun ageLabel(recent: RecentApp, now: Long): String {
    val age = RecentAges.of(recent.timestamp, now)
    return when (age) {
        RecentAge.JUST_NOW -> stringResource(R.string.recent_just_now)
        RecentAge.MINUTES -> stringResource(
            R.string.recent_minutes,
            RecentAges.amount(age, recent.timestamp, now),
        )
        RecentAge.HOURS -> stringResource(
            R.string.recent_hours,
            RecentAges.amount(age, recent.timestamp, now),
        )
        RecentAge.DAYS -> stringResource(
            R.string.recent_days,
            RecentAges.amount(age, recent.timestamp, now),
        )
        RecentAge.UNKNOWN -> stringResource(R.string.recent_unknown)
    }
}

/**
 * The picture of the button that opens the switcher. It is drawn here, so the
 * launcher does not need a library of extra icons.
 */
@Composable
fun RecentsIcon(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
) {
    Canvas(modifier = modifier.size(22.dp)) {
        val stroke = 1.7.dp.toPx()
        val radius = CornerRadius(stroke)
        drawRoundRect(
            color = tint,
            topLeft = Offset(size.width * 0.10f, size.height * 0.18f),
            size = Size(size.width * 0.80f, size.height * 0.34f),
            cornerRadius = radius,
            style = Stroke(stroke),
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(size.width * 0.10f, size.height * 0.52f),
            size = Size(size.width * 0.80f, size.height * 0.34f),
            cornerRadius = radius,
            style = Stroke(stroke),
        )
    }
}
