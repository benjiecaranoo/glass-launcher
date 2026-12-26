package com.glasslauncher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.glasslauncher.R
import com.glasslauncher.data.Folder
import com.glasslauncher.data.HomeOrdering
import com.glasslauncher.model.AppEntry
import com.glasslauncher.model.MoveDirection
import com.glasslauncher.ui.components.AppIconTile
import com.glasslauncher.ui.components.folderMoveActions

/**
 * The folder, opened. It shows the apps inside with a plain grid, so a folder never
 * gets in the way of the home screen it came from.
 */
@Composable
fun FolderScreen(
    folder: Folder,
    apps: List<AppEntry>,
    background: Color,
    contentColor: Color,
    iconSize: Dp,
    showLabels: Boolean,
    onLaunch: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    onRemoveFromFolder: (AppEntry) -> Unit,
    /** Moves an app inside the folder, used by the screen reader actions. */
    onMoveInFolder: (AppEntry, MoveDirection) -> Unit = { _, _ -> },
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    val members = folder.memberKeys.mapNotNull { key -> apps.firstOrNull { it.key == key } }

    // The folder zooms open, the way it does on iOS.
    val scale = remember { Animatable(0.92f) }
    val fade = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { scale.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 380f)) }
        launch { fade.animateTo(1f, tween(150)) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .systemBarsPadding()
            .padding(horizontal = 20.dp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                alpha = fade.value
            },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = contentColor,
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = folder.name,
                style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                color = contentColor,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRename) {
                Text(stringResource(R.string.action_rename_folder), color = contentColor)
            }
            TextButton(onClick = onDelete) {
                Text(stringResource(R.string.action_delete_folder), color = contentColor)
            }
        }

        if (members.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.folder_empty),
                    color = contentColor.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
            ) {
                items(items = members, key = { it.key }) { entry ->
                    val index = members.indexOfFirst { it.key == entry.key }
                    AppIconTile(
                        entry = entry,
                        onClick = { onLaunch(entry) },
                        onLongClick = { onAppLongPress(entry) },
                        iconSize = iconSize,
                        showLabel = showLabels,
                        extraActions = folderMoveActions(
                            index = index,
                            count = members.size,
                            onMove = { onMoveInFolder(entry, it) },
                        ),
                    )
                }
            }
        }
    }
}
