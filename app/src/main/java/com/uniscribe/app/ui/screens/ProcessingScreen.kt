package com.uniscribe.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.uniscribe.app.R
import com.uniscribe.app.ui.SessionState
import com.uniscribe.app.ui.errorMessageRes

@Composable
fun ProcessingScreen(
    state: SessionState,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDiscard: () -> Unit,
) {
    Scaffold { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (state is SessionState.Failed) {
                Text(
                    stringResource(R.string.error_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(errorMessageRes(state.kind)),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.height(24.dp))
                if (state.canRetry) {
                    Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = onDiscard) { Text(stringResource(R.string.error_discard)) }
                } else {
                    Button(onClick = onDiscard) { Text(stringResource(R.string.ok)) }
                }
            } else {
                CircularProgressIndicator()
                Spacer(Modifier.height(24.dp))
                Text(stringResource(R.string.processing_title), style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.processing_body),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(24.dp))
                OutlinedButton(onClick = onCancel) { Text(stringResource(R.string.processing_cancel)) }
            }
        }
    }
}
