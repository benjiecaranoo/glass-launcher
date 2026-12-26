package com.glasslauncher.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.glasslauncher.model.AppEntry
import com.glasslauncher.ui.components.AppIconTile

/**
 * A row of apps the launcher thinks are worth showing right now: the apps of the
 * hour, or the ones that are opened most.
 */
@Composable
fun SuggestionRow(
    /** The apps in the row. */
    entries: List<AppEntry>,
    /** The heading of the row. */
    title: String,
    onLaunch: (AppEntry) -> Unit,
    onLongPress: (AppEntry) -> Unit = {},
    /** The size of the icons. */
    iconSize: Dp = 52.dp,
    modifier: Modifier = Modifier,
) {
    if (entries.isEmpty()) return
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 4.dp),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            entries.take(10).forEach { entry ->
                AppIconTile(
                    entry = entry,
                    onClick = { onLaunch(entry) },
                    onLongClick = { onLongPress(entry) },
                    iconSize = iconSize,
                    showLabel = false,
                )
            }
        }
    }
}
