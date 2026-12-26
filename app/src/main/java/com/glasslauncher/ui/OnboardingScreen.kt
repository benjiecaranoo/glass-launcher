package com.glasslauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.glasslauncher.R
import com.glasslauncher.model.AppEntry
import com.glasslauncher.ui.components.AppIconTile

/**
 * The welcome flow of the launcher: what it is, how to make it the launcher of the
 * phone, and which apps should sit on the home screen from the start.
 */
@Composable
fun OnboardingScreen(
    /** The apps that can be picked for the home screen. */
    apps: List<AppEntry>,
    /** Sends the user to the page where the default launcher is set. */
    onSetDefault: () -> Unit,
    /** Called when the flow is done, with the apps that were picked. */
    onFinish: (Set<String>) -> Unit,
) {
    var step by remember { mutableStateOf(0) }
    var picked by remember { mutableStateOf<Set<String>>(emptySet()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(48.dp))
        Text(
            text = stringResource(R.string.onboarding_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(
                if (step == 0) R.string.onboarding_welcome else R.string.onboarding_pick
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))

        if (step == 0) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Button(onClick = onSetDefault) {
                    Text(stringResource(R.string.onboarding_set_default))
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { step = 1 }) {
                    Text(stringResource(R.string.onboarding_next))
                }
            }
        } else {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(apps, key = { it.key }) { entry ->
                        val isPicked = entry.key in picked
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(percent = 24))
                                .background(
                                    if (isPicked) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                    } else {
                                        Color.Transparent
                                    }
                                )
                                .clickable {
                                    picked = if (isPicked) {
                                        picked - entry.key
                                    } else {
                                        picked + entry.key
                                    }
                                },
                        ) {
                            AppIconTile(
                                entry = entry,
                                onClick = {
                                    picked = if (isPicked) {
                                        picked - entry.key
                                    } else {
                                        picked + entry.key
                                    }
                                },
                                iconSize = 52.dp,
                                showLabel = true,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(onClick = { step = 0 }) {
                    Text(stringResource(R.string.back))
                }
                Button(
                    onClick = { onFinish(picked) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.onboarding_done))
                }
            }
        }
    }
}
