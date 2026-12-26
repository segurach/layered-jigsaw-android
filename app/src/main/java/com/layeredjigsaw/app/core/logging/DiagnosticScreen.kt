package com.layeredjigsaw.app.core.logging

import android.content.ClipData
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.layeredjigsaw.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val ConsoleBackground = Color(0xFF1E1D1A)
private val ConsoleTextColor = Color(0xFFE8E2D5)

@Composable
fun DiagnosticScreen(logFileStore: LogFileStore, onBack: () -> Unit, modifier: Modifier = Modifier) {
    var logLines by remember { mutableStateOf<List<String>>(emptyList()) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboard.current
    val context = LocalContext.current
    val copiedMessage = stringResource(id = R.string.diagnostic_copied_feedback)

    LaunchedEffect(logFileStore) {
        logLines = withContext(Dispatchers.IO) { logFileStore.readAllLines() }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            DiagnosticHeader(
                onBack = onBack,
                onCopy = {
                    val content = logLines.joinToString(separator = "\n")
                    scope.launch {
                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("logs", content)))
                        snackbarHostState.showSnackbar(copiedMessage)
                    }
                },
                onShare = {
                    DiagnosticShareHelper.shareLogFile(context, logFileStore.activeLogFile())
                },
                onClear = {
                    scope.launch {
                        withContext(Dispatchers.IO) { logFileStore.clear() }
                        logLines = emptyList()
                    }
                }
            )
            Spacer(modifier = Modifier.height(12.dp))
            DiagnosticConsoleBox(
                lines = logLines,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DiagnosticHeader(onBack: () -> Unit, onCopy: () -> Unit, onShare: () -> Unit, onClear: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(id = R.string.diagnostic_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            TextButton(onClick = onBack) {
                Text(text = stringResource(id = R.string.action_close))
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = onCopy) {
                Text(text = stringResource(id = R.string.diagnostic_copy))
            }
            OutlinedButton(onClick = onShare) {
                Text(text = stringResource(id = R.string.diagnostic_share))
            }
            OutlinedButton(
                onClick = onClear,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text(text = stringResource(id = R.string.diagnostic_clear))
            }
        }
    }
}

@Composable
private fun DiagnosticConsoleBox(lines: List<String>, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(color = ConsoleBackground, shape = MaterialTheme.shapes.medium)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = MaterialTheme.shapes.medium
            )
            .padding(12.dp)
    ) {
        if (lines.isEmpty()) {
            Text(
                text = stringResource(id = R.string.diagnostic_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = ConsoleTextColor.copy(alpha = 0.7f),
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                itemsIndexed(lines) { _, line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = ConsoleTextColor
                    )
                }
            }
        }
    }
}
