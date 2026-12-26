package com.glasslauncher.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.glasslauncher.R
import com.glasslauncher.ui.RecentsIcon
import com.glasslauncher.ui.theme.LocalPalette
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val dateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())

/**
 * Ticks once per minute rather than once per second, so the header only recomposes
 * when the displayed minute actually changes.
 */
@Composable
fun ClockHeader(
    modifier: Modifier = Modifier,
    onOpenSettings: (() -> Unit)? = null,
    /** Opens the app switcher, the apps that were opened last. */
    onOpenRecents: (() -> Unit)? = null,
) {
    val palette = LocalPalette.current
    val now by produceState(initialValue = LocalDateTime.now()) {
        while (true) {
            val current = LocalDateTime.now()
            value = current
            val millisToNextMinute =
                60_000L - (current.second * 1_000L + current.nano / 1_000_000L)
            delay(millisToNextMinute.coerceAtLeast(500L))
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = now.format(timeFormatter),
                fontSize = 64.sp,
                fontWeight = FontWeight.Light,
                color = palette.onWallpaper,
            )
            Text(
                text = now.format(dateFormatter),
                style = MaterialTheme.typography.titleMedium,
                color = palette.onWallpaperMuted,
            )
        }
        if (onOpenRecents != null) {
            IconButton(onClick = onOpenRecents) {
                RecentsIcon(tint = palette.onWallpaperMuted)
            }
        }
        if (onOpenSettings != null) {
            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = stringResource(R.string.settings_open),
                    tint = palette.onWallpaperMuted,
                )
            }
        }
    }
}
