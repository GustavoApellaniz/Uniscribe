package com.uniscribe.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.uniscribe.app.R
import com.uniscribe.app.ai.TxtExporter
import com.uniscribe.app.data.HistoryItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(item: HistoryItem?, loading: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val txt = remember(item) {
        item?.let { TxtExporter.format(it.title, it.createdAt, it.summary, it.keyPoints, it.transcript) }.orEmpty()
    }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri: Uri? ->
        if (uri != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(txt.toByteArray(Charsets.UTF_8)) }
            }.isSuccess
            Toast.makeText(
                context,
                if (ok) R.string.exported else R.string.export_failed,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(item?.title?.ifBlank { null } ?: stringResource(R.string.result_title), maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (item != null) {
                        IconButton(onClick = {
                            val send = Intent(Intent.ACTION_SEND)
                                .setType("text/plain")
                                .putExtra(Intent.EXTRA_SUBJECT, item.title)
                                .putExtra(Intent.EXTRA_TEXT, txt)
                            context.startActivity(Intent.createChooser(send, null))
                        }) {
                            Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.action_share))
                        }
                    }
                },
            )
        },
    ) { padding ->
        if (item == null) {
            if (!loading) {
                Text(
                    stringResource(R.string.result_not_found),
                    modifier = Modifier.padding(padding).padding(24.dp),
                )
            }
            return@Scaffold
        }
        Column(Modifier.padding(padding).fillMaxSize()) {
            val titles = listOf(R.string.tab_summary, R.string.tab_key_points, R.string.tab_transcript)
            PrimaryTabRow(selectedTabIndex = tab) {
                titles.forEachIndexed { index, title ->
                    Tab(selected = tab == index, onClick = { tab = index }, text = { Text(stringResource(title)) })
                }
            }
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            ) {
                SelectionContainer {
                    when (tab) {
                        0 -> Text(markdownLite(item.summary), style = MaterialTheme.typography.bodyLarge)
                        1 -> if (item.keyPoints.isEmpty()) {
                            Text(stringResource(R.string.no_key_points))
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                item.keyPoints.forEach {
                                    Text("• $it", style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                        else -> Text(item.transcript, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val text = when (tab) {
                            0 -> item.summary
                            1 -> item.keyPoints.joinToString("\n") { "- $it" }
                            else -> item.transcript
                        }
                        copyToClipboard(context, text)
                        Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
                    },
                ) { Text(stringResource(R.string.action_copy)) }
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = { exportLauncher.launch(TxtExporter.fileName(item.title)) },
                ) { Text(stringResource(R.string.action_export)) }
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    manager.setPrimaryClip(ClipData.newPlainText("UniScribe", text))
}

/** Minimal Markdown rendering: headings and **bold** become bold, list markers become bullets. */
internal fun markdownLite(source: String) = buildAnnotatedString {
    source.lines().forEachIndexed { index, rawLine ->
        if (index > 0) append('\n')
        var line = rawLine
        val heading = line.trimStart().startsWith("#")
        if (heading) line = line.trimStart().trimStart('#').trim()
        val trimmed = line.trimStart()
        if (trimmed.startsWith("- ") || trimmed.startsWith("* ")) {
            line = "• " + trimmed.drop(2)
        }
        val parts = line.split("**")
        parts.forEachIndexed { i, part ->
            val bold = heading || i % 2 == 1
            if (bold) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(part) } else append(part)
        }
    }
}
