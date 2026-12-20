package io.github.markusai.dshremotedesk.ui

import android.view.SurfaceView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.markusai.dshremotedesk.R
import io.github.markusai.dshremotedesk.model.ConnectionProfile
import io.github.markusai.dshremotedesk.rdpbridge.RemoteSessionEngine
import io.github.markusai.dshremotedesk.rdpbridge.SessionError
import io.github.markusai.dshremotedesk.rdpbridge.SessionStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionScreen(
    profile: ConnectionProfile,
    plaintextPassword: String,
    engine: RemoteSessionEngine,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by engine.state.collectAsState()

    LaunchedEffect(profile.id) {
        engine.connect(profile, plaintextPassword)
    }
    DisposableEffect(Unit) {
        onDispose { engine.disconnect() }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(profile.displayName) },
                actions = {
                    TextButton(
                        onClick = {
                            engine.disconnect()
                            onDisconnect()
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.disconnect))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
        ) {
            Text(
                text = statusLabel(state.status),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "${profile.host}:${profile.port}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.error == SessionError.ENGINE_NOT_READY) {
                Text(
                    text = stringResource(R.string.session_engine_pending_title),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 16.dp),
                )
                Text(
                    text = stringResource(R.string.session_engine_pending_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AndroidView(
                factory = { context -> SurfaceView(context) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 16.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )
        }
    }
}

@Composable
private fun statusLabel(status: SessionStatus): String = stringResource(
    when (status) {
        SessionStatus.ENGINE_NOT_READY -> R.string.status_engine_not_ready
        SessionStatus.CONNECTING -> R.string.status_connecting
        SessionStatus.CONNECTED -> R.string.status_connected
        SessionStatus.DISCONNECTED -> R.string.status_disconnected
        SessionStatus.FAILED -> R.string.status_failed
    },
)
