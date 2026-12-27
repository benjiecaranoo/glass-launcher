package com.glasslauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glasslauncher.R
import com.glasslauncher.model.AppEntry

/**
 * The fallback home screen: a plain list of apps with nothing fancy on top of it.
 * It is what the launcher shows after repeated crashes, so a broken build can never
 * leave the phone without a usable home screen.
 */
@Composable
fun SafeModeHome(
    apps: List<AppEntry>,
    onLaunch: (AppEntry) -> Unit,
    onExitSafeMode: () -> Unit,
    onReset: () -> Unit,
    /** The reason of the last crash, so the user can report it. */
    lastCrash: String = "",
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0B0E13))
            .systemBarsPadding(),
    ) {
        Text(
            text = stringResource(com.glasslauncher.R.string.safe_mode_title),
            style = TextStyle(color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(start = 16.dp, top = 24.dp, end = 16.dp, bottom = 4.dp),
        )
        Text(
            text = stringResource(com.glasslauncher.R.string.safe_mode_hint),
            style = TextStyle(color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        )
        if (lastCrash.isNotBlank()) {
            Text(
                text = stringResource(com.glasslauncher.R.string.safe_mode_last_crash, lastCrash),
                style = TextStyle(color = Color(0xFFFF9B9B), fontSize = 12.sp),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TextButton(onClick = onExitSafeMode) {
                Text(stringResource(com.glasslauncher.R.string.safe_mode_exit))
            }
            TextButton(onClick = onReset) {
                Text(stringResource(com.glasslauncher.R.string.settings_reset_launcher))
            }
        }
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(items = apps, key = { it.key }) { entry ->
                Text(
                    text = entry.label,
                    style = TextStyle(color = Color.White, fontSize = 16.sp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLaunch(entry) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                )
            }
        }
    }
}
