package io.github.markusai.dshremotedesk.ui

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.markusai.dshremotedesk.R
import io.github.markusai.dshremotedesk.model.ConnectionProfile
import io.github.markusai.dshremotedesk.rdpbridge.CertificatePrompt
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
    val bitmap by engine.frameBitmap.collectAsState()
    val frameVersion by engine.frameVersion.collectAsState()
    val certificatePrompt by engine.certificatePrompt.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(profile.id) {
        engine.connect(profile, plaintextPassword)
    }

    DisposableEffect(profile.id, profile.clipboardEnabled) {
        val manager = context.getSystemService(ClipboardManager::class.java)
        val listener = ClipboardManager.OnPrimaryClipChangedListener {
            if (!profile.clipboardEnabled) return@OnPrimaryClipChangedListener
            val clip: ClipData? = manager?.primaryClip
            val text = clip?.takeIf { it.itemCount > 0 }
                ?.getItemAt(0)
                ?.coerceToText(context)
                ?.toString()
            if (!text.isNullOrEmpty()) engine.sendClipboardText(text)
        }
        manager?.addPrimaryClipChangedListener(listener)
        onDispose {
            manager?.removePrimaryClipChangedListener(listener)
            engine.disconnect()
        }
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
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
                factory = { viewContext ->
                    RemoteSurfaceView(viewContext).also { view ->
                        view.onPointer = engine::sendPointer
                        view.onTextInput = engine::sendText
                        view.onSpecialKey = engine::sendKey
                        view.touchMode = profile.touchMode
                    }
                },
                update = { view ->
                    view.touchMode = profile.touchMode
                    view.setBitmap(bitmap)
                    if (frameVersion > 0L) view.onFrameVersionChanged()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 16.dp),
            )
        }
    }

    certificatePrompt?.let { prompt ->
        CertificateDialog(
            prompt = prompt,
            onAccept = { engine.respondToCertificate(true) },
            onReject = { engine.respondToCertificate(false) },
        )
    }
}

@Composable
private fun CertificateDialog(
    prompt: CertificatePrompt,
    onAccept: () -> Unit,
    onReject: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onReject,
        title = {
            Text(
                stringResource(
                    if (prompt.changed) {
                        R.string.certificate_changed_title
                    } else {
                        R.string.certificate_title
                    },
                ),
            )
        },
        text = {
            SelectionContainer {
                Column {
                    Text(stringResource(R.string.certificate_host, prompt.host, prompt.port))
                    Text(stringResource(R.string.certificate_subject, prompt.subject))
                    Text(stringResource(R.string.certificate_issuer, prompt.issuer))
                    Text(stringResource(R.string.certificate_fingerprint, prompt.fingerprint))
                    prompt.oldFingerprint?.let { old ->
                        Text(stringResource(R.string.certificate_old_fingerprint, old))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onAccept, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.certificate_accept))
            }
        },
        dismissButton = {
            TextButton(onClick = onReject, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.certificate_reject))
            }
        },
    )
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
