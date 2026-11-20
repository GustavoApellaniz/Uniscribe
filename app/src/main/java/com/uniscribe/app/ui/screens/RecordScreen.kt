package com.uniscribe.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.uniscribe.app.R
import com.uniscribe.app.config.AppSettings
import com.uniscribe.app.ui.PRIVACY_POLICY_URL
import com.uniscribe.app.ui.SessionState
import com.uniscribe.app.ui.errorMessageRes
import com.uniscribe.app.ui.formatElapsed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordScreen(
    state: SessionState,
    settings: AppSettings,
    disclosureAccepted: Boolean,
    onDisclosureAccepted: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onDismissError: () -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    val context = LocalContext.current
    var showDisclosure by rememberSaveable { mutableStateOf(false) }
    var showPrivacyInfo by rememberSaveable { mutableStateOf(false) }
    var permissionDenied by rememberSaveable { mutableStateOf(false) }
    var notificationAsked by rememberSaveable { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        // Recording works without the notification being visible; start either way.
        onStart()
    }

    fun startWithNotificationPermission() {
        val needsNotification = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !notificationAsked &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (needsNotification) {
            notificationAsked = true
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onStart()
        }
    }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionDenied = !granted
        if (granted) startWithNotificationPermission()
    }

    fun requestMicAndStart() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            permissionDenied = false
            startWithNotificationPermission()
        } else {
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun onRecordClicked() {
        if (disclosureAccepted) requestMicAndStart() else showDisclosure = true
    }

    if (showDisclosure) {
        DisclosureDialog(
            onAccept = {
                showDisclosure = false
                onDisclosureAccepted()
                requestMicAndStart()
            },
            onDecline = { showDisclosure = false },
        )
    }
    if (showPrivacyInfo) {
        PrivacyInfoDialog(onDismiss = { showPrivacyInfo = false })
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = { showPrivacyInfo = true }) {
                        Icon(Icons.Filled.Info, contentDescription = stringResource(R.string.about_privacy))
                    }
                },
            )
        },
        bottomBar = bottomBar,
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            val recording = state as? SessionState.Recording
            Text(
                text = stringResource(R.string.record_title),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (recording == null) {
                    stringResource(R.string.record_hint)
                } else {
                    stringResource(R.string.record_max_duration, (recording.maxMs / 60_000).toInt())
                },
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(32.dp))
            Text(
                text = formatElapsed(recording?.elapsedMs ?: 0),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Light,
            )
            Spacer(Modifier.height(32.dp))
            RecordButton(recording = recording != null, onClick = {
                if (recording != null) onStop() else onRecordClicked()
            })
            Spacer(Modifier.height(16.dp))
            Text(
                text = if (recording != null) {
                    stringResource(R.string.record_stop)
                } else {
                    stringResource(R.string.record_start)
                },
                style = MaterialTheme.typography.labelLarge,
            )
            if (recording == null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.record_max_duration, settings.maxRecordingMinutes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (permissionDenied) {
                Spacer(Modifier.height(24.dp))
                PermissionCard(
                    onGrant = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                    onSettings = {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                .setData(Uri.fromParts("package", context.packageName, null)),
                        )
                    },
                )
            }
            if (state is SessionState.Failed && state.kind == null) {
                Spacer(Modifier.height(24.dp))
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            stringResource(errorMessageRes(null)),
                            color = MaterialTheme.colorScheme.error,
                        )
                        TextButton(onClick = onDismissError) { Text(stringResource(R.string.ok)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordButton(recording: Boolean, onClick: () -> Unit) {
    val container = if (recording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .size(144.dp)
            .background(container, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (recording) {
            Box(
                Modifier
                    .size(48.dp)
                    .background(Color.White, RoundedCornerShape(8.dp)),
            )
        } else {
            Icon(
                painter = painterResource(R.drawable.ic_stat_mic),
                contentDescription = stringResource(R.string.record_start),
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(64.dp),
            )
        }
    }
}

@Composable
private fun PermissionCard(onGrant: () -> Unit, onSettings: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.permission_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.permission_body), style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onGrant, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.permission_grant))
            }
            OutlinedButton(onClick = onSettings, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.permission_settings))
            }
        }
    }
}

@Composable
private fun DisclosureDialog(onAccept: () -> Unit, onDecline: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDecline,
        title = { Text(stringResource(R.string.disclosure_title)) },
        text = { Text(stringResource(R.string.disclosure_body)) },
        confirmButton = { TextButton(onClick = onAccept) { Text(stringResource(R.string.disclosure_accept)) } },
        dismissButton = { TextButton(onClick = onDecline) { Text(stringResource(R.string.disclosure_decline)) } },
    )
}

/** Re-readable disclosure plus a link to the privacy policy. */
@Composable
private fun PrivacyInfoDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.about_privacy)) },
        text = { Text(stringResource(R.string.disclosure_body)) },
        confirmButton = {
            TextButton(onClick = {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL)))
                }
            }) { Text(stringResource(R.string.privacy_policy_link)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}
