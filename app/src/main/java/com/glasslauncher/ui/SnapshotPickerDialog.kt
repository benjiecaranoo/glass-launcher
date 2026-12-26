package com.glasslauncher.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.glasslauncher.R
import com.glasslauncher.data.LayoutSnapshots
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Lets the user pick one of the home screens that were saved automatically.
 */
@Composable
fun SnapshotPickerDialog(
    snapshots: List<LayoutSnapshots.Snapshot>,
    onDismiss: () -> Unit,
    onPick: (Long) -> Unit,
) {
    val formatter = SimpleDateFormat("d MMM, HH:mm", Locale.getDefault())
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_restore_layout)) },
        text = {
            if (snapshots.isEmpty()) {
                Text(stringResource(R.string.snapshot_none))
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    snapshots.forEach { snapshot ->
                        TextButton(
                            onClick = { onPick(snapshot.timestamp) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(formatter.format(Date(snapshot.timestamp)))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.back)) }
        },
    )
}
