package io.github.markusai.dshremotedesk.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import io.github.markusai.dshremotedesk.R
import io.github.markusai.dshremotedesk.model.ConnectionProfile
import io.github.markusai.dshremotedesk.model.SessionSizePolicy
import io.github.markusai.dshremotedesk.rdpbridge.CertificatePrompt
import io.github.markusai.dshremotedesk.rdpbridge.FreeRdpSessionEngine
import io.github.markusai.dshremotedesk.rdpbridge.RemoteSessionEngine
import io.github.markusai.dshremotedesk.rdpbridge.SessionError
import io.github.markusai.dshremotedesk.rdpbridge.SessionStatus
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.max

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
    val certificatePrompt by engine.certificatePrompt.collectAsState()
    val context = LocalContext.current

    var viewSize by remember { mutableStateOf(0 to 0) }
    var started by remember { mutableStateOf(false) }
    var lastSentSize by remember { mutableStateOf(0 to 0) }
    var remoteView by remember { mutableStateOf<RemoteSurfaceView?>(null) }
    var chromeVisible by remember { mutableStateOf(true) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var lastInteractionMs by remember { mutableStateOf(0L) }

    fun startConnection(width: Int, height: Int) {
        if (started) return
        started = true
        lastSentSize = SessionSizePolicy.sizeFor(profile.resolutionMode, width, height)
        engine.connect(profile, plaintextPassword, width, height)
    }

    LaunchedEffect(viewSize) {
        val (width, height) = viewSize
        if (width > 0 && height > 0) startConnection(width, height)
    }

    LaunchedEffect(Unit) {
        delay(500)
        if (!started) startConnection(0, 0)
    }

    LaunchedEffect(viewSize, state.status) {
        val (width, height) = viewSize
        if (state.status != SessionStatus.CONNECTED || width <= 0 || height <= 0) return@LaunchedEffect
        val target = SessionSizePolicy.sizeFor(profile.resolutionMode, width, height)
        if (target == lastSentSize) return@LaunchedEffect
        val delta = max(abs(target.first - lastSentSize.first), abs(target.second - lastSentSize.second))
        if (lastSentSize != (0 to 0) && delta < 16) return@LaunchedEffect
        delay(350)
        if (target != lastSentSize) {
            engine.resize(target.first, target.second)
            lastSentSize = target
        }
    }

    LaunchedEffect(interactionTick, state.status, chromeVisible) {
        if (state.status == SessionStatus.CONNECTED && chromeVisible) {
            delay(3500)
            chromeVisible = false
        }
    }

    DisposableEffect(state.status) {
        val activity = context as? Activity
        val controller = activity?.let {
            WindowCompat.getInsetsController(it.window, it.window.decorView)
        }
        if (state.status == SessionStatus.CONNECTED) {
            controller?.apply {
                hide(WindowInsetsCompat.Type.systemBars())
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        }
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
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
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            // Preto fixo e documentado: é a cor das faixas ao redor da área remota.
            .background(Color.Black),
    ) {
        AndroidView(
            factory = { viewContext ->
                RemoteSurfaceView(viewContext).also { view ->
                    remoteView = view
                    view.onPointer = engine::sendPointer
                    view.onTextInput = engine::sendText
                    view.onSpecialKey = engine::sendKey
                    view.onSizeMeasured = { width, height -> viewSize = width to height }
                    view.onUserInteraction = {
                        val now = System.currentTimeMillis()
                        chromeVisible = true
                        if (now - lastInteractionMs >= 500) {
                            lastInteractionMs = now
                            interactionTick++
                        }
                    }
                    view.touchMode = profile.touchMode
                    if (engine is FreeRdpSessionEngine) {
                        engine.onFrameUpdated = { dirty ->
                            view.post { view.invalidateFrame(dirty) }
                        }
                    }
                }
            },
            update = { view ->
                view.touchMode = profile.touchMode
                view.setBitmap(bitmap)
            },
            modifier = Modifier.fillMaxSize(),
        )

        val showChrome = chromeVisible &&
            (state.status == SessionStatus.CONNECTING || state.status == SessionStatus.CONNECTED)
        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn() + slideInVertically(initialOffsetY = { -it / 2 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { -it / 2 }),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AssistChip(
                    onClick = {},
                    label = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(
                                        color = when (state.status) {
                                            SessionStatus.CONNECTED -> MaterialTheme.colorScheme.primary
                                            SessionStatus.FAILED -> MaterialTheme.colorScheme.error
                                            else -> MaterialTheme.colorScheme.tertiary
                                        },
                                        shape = CircleShape,
                                    ),
                            )
                            Text(
                                text = statusLabel(state.status),
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
                )
                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = {
                        remoteView?.showKeyboard()
                        interactionTick++
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.show_keyboard))
                }
                Button(
                    onClick = {
                        engine.disconnect()
                        onDisconnect()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.disconnect))
                }
            }
        }

        if (state.status == SessionStatus.FAILED || state.error == SessionError.ENGINE_NOT_READY) {
            Card(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = statusLabel(state.status),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (state.error == SessionError.ENGINE_NOT_READY) {
                        Text(
                            text = stringResource(R.string.session_engine_pending_title),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = stringResource(R.string.session_engine_pending_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Button(
                        onClick = {
                            engine.disconnect()
                            onDisconnect()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(top = 8.dp),
                    ) {
                        Text(stringResource(R.string.disconnect))
                    }
                }
            }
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
        icon = {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
            )
        },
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
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.certificate_body_warning),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(stringResource(R.string.certificate_host, prompt.host, prompt.port))
                    Text(stringResource(R.string.certificate_subject, prompt.subject))
                    Text(stringResource(R.string.certificate_issuer, prompt.issuer))
                    Text(stringResource(R.string.certificate_fingerprint, prompt.fingerprint))
                    prompt.oldFingerprint?.let { old ->
                        Text(stringResource(R.string.certificate_old_fingerprint, old))
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = prompt.fingerprint,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                            ),
                            modifier = Modifier.padding(12.dp),
                        )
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
