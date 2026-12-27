package com.glasslauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glasslauncher.R

/**
 * Shown when the launcher crashed the last time it ran. It says what happened and
 * where, so the problem can be found without a developer sitting next to the phone.
 */
@Composable
fun CrashNoticeScreen(
    reason: String,
    trace: String,
    onContinue: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0B0E13))
            .systemBarsPadding()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.crash_notice_title),
            style = TextStyle(color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.crash_notice_hint),
            style = TextStyle(color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
        )
        if (reason.isNotBlank()) {
            Text(
                text = reason,
                style = TextStyle(
                    color = Color(0xFFFFB4AB),
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        if (trace.isNotBlank()) {
            Text(
                text = trace,
                style = TextStyle(
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                ),
                modifier = Modifier
                    .heightIn(max = 220.dp)
                    .padding(bottom = 12.dp),
            )
        }
        Button(onClick = onContinue) {
            Text(stringResource(R.string.crash_notice_continue))
        }
        TextButton(onClick = onReset) {
            Text(stringResource(R.string.settings_reset_launcher))
        }
    }
}
