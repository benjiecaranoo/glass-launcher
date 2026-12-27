package com.glasslauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.core.app.NotificationManagerCompat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.glasslauncher.BuildConfig
import com.glasslauncher.LauncherUiState
import com.glasslauncher.R
import java.text.DateFormat
import java.util.Date

/**
 * What the launcher knows about itself: how many apps it found, how many crashes it
 * counted and whether it is allowed to read notifications. It is the first thing to
 * ask for when something looks wrong.
 */
@Composable
fun DiagnosticsScreen(
    state: LauncherUiState,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val notificationsGranted = remember(context) {
        runCatching {
            NotificationManagerCompat.getEnabledListenerPackages(context)
                .contains(context.packageName)
        }.getOrDefault(false)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.diagnostics_title),
                style = MaterialTheme.typography.titleLarge,
            )
        }

        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            DiagnosticRow(
                label = stringResource(R.string.diagnostics_version),
                value = BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")",
            )
            DiagnosticRow(
                label = stringResource(R.string.diagnostics_apps),
                value = state.apps.size.toString(),
            )
            DiagnosticRow(
                label = stringResource(R.string.diagnostics_home),
                value = state.pinned.size.toString(),
            )
            DiagnosticRow(
                label = stringResource(R.string.diagnostics_folders),
                value = state.folders.size.toString(),
            )
            DiagnosticRow(
                label = stringResource(R.string.diagnostics_crashes),
                value = state.crashCount.toString(),
            )
            if (state.crashReason.isNotBlank()) {
                DiagnosticRow(
                    label = stringResource(R.string.diagnostics_crash_reason),
                    value = state.crashReason,
                )
            }
            DiagnosticRow(
                label = stringResource(R.string.diagnostics_last_crash),
                value = if (state.lastCrashAt > 0L) {
                    DateFormat.getDateTimeInstance().format(Date(state.lastCrashAt))
                } else {
                    stringResource(R.string.diagnostics_never)
                },
            )
            DiagnosticRow(
                label = stringResource(R.string.diagnostics_notifications),
                value = stringResource(
                    if (notificationsGranted) {
                        R.string.diagnostics_granted
                    } else {
                        R.string.diagnostics_not_granted
                    }
                ),
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
