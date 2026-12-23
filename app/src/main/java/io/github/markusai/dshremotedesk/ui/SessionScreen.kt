package io.github.markusai.dshremotedesk.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.IntOffset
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
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionScreen(
    profile: ConnectionProfile,
    plaintextPassword: String,
    engine: RemoteSessionEngine,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
    keepScreenOn: Boolean = true,
    autoKeyboard: Boolean = false,
) {
    val state by engine.state.collectAsState()
    val bitmap by engine.frameBitmap.collectAsState()
    val certificatePrompt by engine.certificatePrompt.collectAsState()
    val context = LocalContext.current

    var viewSize by remember { mutableStateOf(0 to 0) }
    var started by remember { mutableStateOf(false) }
    var lastSentSize by remember { mutableStateOf(0 to 0) }
    var remoteView by remember { mutableStateOf<RemoteSurfaceView?>(null) }
    var menuExpanded by remember { mutableStateOf(true) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var lastInteractionMs by remember { mutableStateOf(0L) }
    var stickyModifiers by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var keyBarVisible by rememberSaveable { mutableStateOf(false) }
    var menuX by remember { mutableIntStateOf(0) }
    var menuY by remember { mutableIntStateOf(0) }
    var menuW by remember { mutableIntStateOf(0) }
    var menuH by remember { mutableIntStateOf(0) }
    var containerW by remember { mutableIntStateOf(0) }
    var containerH by remember { mutableIntStateOf(0) }
    var menuPositioned by remember { mutableStateOf(false) }
    var menuDragging by remember { mutableStateOf(false) }
    var pillW by remember { mutableIntStateOf(0) }
    var pillH by remember { mutableIntStateOf(0) }
    val animatedMenuOffset by animateIntOffsetAsState(
        targetValue = IntOffset(menuX, menuY),
        animationSpec = tween(220),
        label = "menuSlide",
    )
    val density = LocalDensity.current
    val menuMarginPx = with(density) { 12.dp.toPx() }
    val menuBallPx = with(density) { 48.dp.toPx() }
    val gripPx = menuBallPx / 2f
    val menuTopInsetPx = with(density) {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding().toPx()
    }
    val menuBottomInsetPx = with(density) {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().toPx()
    }

    fun collapseMenu() {
        if (!menuExpanded) return
        val centerX = menuX + gripPx
        val centerY = menuY + menuH / 2f
        val maxBallX = (containerW - menuBallPx).toInt().coerceAtLeast(0)
        val minBallY = menuTopInsetPx.toInt()
        val maxBallY = (containerH - menuBallPx - menuBottomInsetPx).toInt().coerceAtLeast(minBallY)
        menuX = (centerX - gripPx).roundToInt().coerceIn(0, maxBallX)
        menuY = (centerY - menuBallPx / 2f).roundToInt().coerceIn(minBallY, maxBallY)
        menuExpanded = false
    }

    fun expandMenu() {
        if (menuExpanded) return
        val centerX = menuX + menuBallPx / 2f
        val centerY = menuY + menuBallPx / 2f
        val targetW = if (pillW > 0) pillW else menuW
        val targetH = if (pillH > 0) pillH else menuH
        val maxPillX = (containerW - targetW).coerceAtLeast(0)
        val maxPillY = (containerH - targetH).coerceAtLeast(0)
        menuX = (centerX - gripPx).roundToInt().coerceIn(0, maxPillX)
        menuY = (centerY - targetH / 2f).roundToInt().coerceIn(0, maxPillY)
        menuExpanded = true
    }

    fun snapBallToEdge() {
        val (snappedX, snappedY) = PointerMath.snapBallToLongEdge(
            ballX = menuX.toFloat(),
            ballY = menuY.toFloat(),
            ballSize = menuBallPx,
            containerWidth = containerW.toFloat(),
            containerHeight = containerH.toFloat(),
            topInset = menuTopInsetPx,
            bottomInset = menuBottomInsetPx,
        )
        menuX = snappedX.roundToInt()
        menuY = snappedY.roundToInt()
    }

    fun releaseStickyModifiers() {
        stickyModifiers.forEach { engine.sendKey(it, false) }
        stickyModifiers = emptySet()
    }

    fun withStickyModifiers(block: () -> Unit) {
        val active = stickyModifiers
        if (active.isEmpty()) {
            block()
            return
        }
        try {
            block()
        } finally {
            active.forEach { engine.sendKey(it, false) }
            stickyModifiers = emptySet()
        }
    }

    fun pressVirtualKey(vk: Int) {
        withStickyModifiers {
            engine.sendKey(vk, true)
            engine.sendKey(vk, false)
        }
        interactionTick++
    }

    fun toggleModifier(vk: Int) {
        if (vk in stickyModifiers) {
            engine.sendKey(vk, false)
            stickyModifiers = stickyModifiers - vk
        } else {
            engine.sendKey(vk, true)
            stickyModifiers = stickyModifiers + vk
        }
        interactionTick++
    }

    fun startConnection(width: Int, height: Int) {
        if (started) return
        val began = engine.connect(profile, plaintextPassword, width, height)
        started = began
        if (began) {
            lastSentSize = SessionSizePolicy.sizeFor(profile.resolutionMode, width, height)
        }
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

    LaunchedEffect(interactionTick, state.status, menuExpanded, menuDragging) {
        if (state.status == SessionStatus.CONNECTED && menuExpanded && !menuDragging) {
            delay(3000)
            collapseMenu()
        }
    }

    DisposableEffect(keepScreenOn, state.status) {
        val activity = context as? Activity
        val shouldKeep = keepScreenOn &&
            (state.status == SessionStatus.CONNECTING || state.status == SessionStatus.CONNECTED)
        if (shouldKeep) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (keepScreenOn) {
                activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    LaunchedEffect(state.status) {
        if (state.status == SessionStatus.CONNECTED && autoKeyboard) {
            remoteView?.showKeyboard()
        }
        if (state.status == SessionStatus.FAILED || state.status == SessionStatus.DISCONNECTED) {
            releaseStickyModifiers()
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

    LaunchedEffect(containerW, containerH, menuW, menuH) {
        if (containerW <= 0 || containerH <= 0 || menuW <= 0 || menuH <= 0) return@LaunchedEffect
        val maxX = (containerW - menuW).coerceAtLeast(0)
        val maxY = (containerH - menuH).coerceAtLeast(0)
        if (!menuPositioned) {
            val minY = (menuTopInsetPx + menuMarginPx).toInt()
            menuX = (containerW - menuW - menuMarginPx).toInt().coerceIn(0, maxX)
            menuY = minY.coerceAtMost(maxY)
            menuPositioned = true
        } else {
            menuX = menuX.coerceIn(0, maxX)
            menuY = menuY.coerceIn(0, maxY)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                containerW = size.width
                containerH = size.height
            }
            // Preto fixo e documentado: é a cor das faixas ao redor da área remota.
            .background(Color.Black),
    ) {
        AndroidView(
            factory = { viewContext ->
                RemoteSurfaceView(viewContext).also { view ->
                    remoteView = view
                    view.onPointer = engine::sendPointer
                    view.onTextInput = { text -> withStickyModifiers { engine.sendText(text) } }
                    view.onSpecialKey = { vk, down ->
                        val modifierKeys = setOf(0xA0, 0xA1, 0xA2, 0xA3, 0xA4, 0xA5, 0x5B, 0x5C)
                        if (vk in modifierKeys) {
                            engine.sendKey(vk, down)
                        } else if (down) {
                            pressVirtualKey(vk)
                        }
                    }
                    view.cursorProvider = {
                        (engine as? FreeRdpSessionEngine)?.cursorSnapshot()
                    }
                    view.onSizeMeasured = { width, height -> viewSize = width to height }
                    view.onUserInteraction = {
                        val now = System.currentTimeMillis()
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
                        engine.onCursorUpdated = {
                            view.post { view.invalidate() }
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

        val showMenu = state.status == SessionStatus.CONNECTING ||
            state.status == SessionStatus.CONNECTED
        AnimatedVisibility(
            visible = showMenu,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset { if (menuDragging) IntOffset(menuX, menuY) else animatedMenuOffset },
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f),
                modifier = Modifier
                    .animateContentSize(tween(200))
                    .onSizeChanged { size ->
                        menuW = size.width
                        menuH = size.height
                        if (menuExpanded) {
                            pillW = size.width
                            pillH = size.height
                        }
                    }
                    .pointerInput(containerW, containerH, menuExpanded) {
                        detectTapGestures(
                            onTap = {
                                if (!menuExpanded) expandMenu()
                            },
                        )
                    }
                    .pointerInput(containerW, containerH) {
                        var gripDrag = false
                        detectDragGestures(
                            onDragStart = { offset ->
                                gripDrag = offset.x <= menuBallPx
                                if (gripDrag) {
                                    if (menuExpanded) collapseMenu()
                                    menuDragging = true
                                }
                            },
                            onDragEnd = {
                                if (gripDrag) {
                                    snapBallToEdge()
                                    menuDragging = false
                                    interactionTick++
                                }
                                gripDrag = false
                            },
                            onDragCancel = {
                                if (gripDrag) {
                                    menuDragging = false
                                    interactionTick++
                                }
                                gripDrag = false
                            },
                            onDrag = { change, dragAmount ->
                                if (gripDrag) {
                                    change.consume()
                                    val maxBallX = (containerW - menuBallPx).toInt().coerceAtLeast(0)
                                    val minBallY = menuTopInsetPx.toInt()
                                    val maxBallY = (containerH - menuBallPx - menuBottomInsetPx)
                                        .toInt().coerceAtLeast(minBallY)
                                    menuX = (menuX + dragAmount.x.roundToInt()).coerceIn(0, maxBallX)
                                    menuY = (menuY + dragAmount.y.roundToInt()).coerceIn(minBallY, maxBallY)
                                }
                            },
                        )
                    },
            ) {
                AnimatedContent(
                    targetState = menuExpanded,
                    transitionSpec = {
                        (fadeIn(tween(160)) + scaleIn(tween(160), initialScale = 0.85f)) togetherWith
                            (fadeOut(tween(160)) + scaleOut(tween(160), targetScale = 0.85f))
                    },
                    label = "menuForm",
                ) { expanded ->
                    if (expanded) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Menu,
                                    contentDescription = stringResource(R.string.drag_menu_handle),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .padding(start = 2.dp)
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
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(20.dp)
                                    .background(
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                                    ),
                            )
                            SessionIconButton(
                                icon = KeyboardIcon,
                                contentDescription = stringResource(R.string.show_keyboard),
                                onClick = {
                                    remoteView?.showKeyboard()
                                    interactionTick++
                                },
                            )
                            SessionIconButton(
                                icon = Icons.Filled.KeyboardArrowUp,
                                contentDescription = stringResource(R.string.keybar_label),
                                onClick = {
                                    keyBarVisible = !keyBarVisible
                                    interactionTick++
                                },
                            )
                            SessionIconButton(
                                icon = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.disconnect),
                                onClick = {
                                    releaseStickyModifiers()
                                    engine.disconnect()
                                    onDisconnect()
                                },
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = stringResource(R.string.drag_menu_handle),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        if (keyBarVisible && (state.status == SessionStatus.CONNECTED || state.status == SessionStatus.CONNECTING)) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding(),
            ) {
                val modifierKeys = listOf("Ctrl" to 0xA2, "Alt" to 0xA4, "Win" to 0x5B)
                val actionKeys = listOf(
                    "Esc" to 0x1B,
                    "Tab" to 0x09,
                    "Del" to 0x2E,
                    "Home" to 0x24,
                    "End" to 0x23,
                    "PgUp" to 0x21,
                    "PgDn" to 0x22,
                    "↑" to 0x26,
                    "↓" to 0x28,
                    "←" to 0x25,
                    "→" to 0x27,
                ) + (1..12).map { number -> "F$number" to (0x70 + number - 1) }
                LazyRow(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(modifierKeys, key = { "mod-${it.first}" }) { (label, vk) ->
                        FilterChip(
                            selected = vk in stickyModifiers,
                            onClick = { toggleModifier(vk) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                    items(actionKeys, key = { "key-${it.first}" }) { (label, vk) ->
                        Button(
                            onClick = { pressVirtualKey(vk) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(label)
                        }
                    }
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
                    errorLabel(state.error)?.let { detail ->
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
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
                    if (state.error != SessionError.ENGINE_NOT_READY) {
                        Button(
                            onClick = {
                                releaseStickyModifiers()
                                started = false
                                lastSentSize = 0 to 0
                                menuExpanded = true
                                startConnection(viewSize.first, viewSize.second)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .padding(top = 8.dp),
                        ) {
                            Text(stringResource(R.string.reconnect_button))
                        }
                    }
                    Button(
                        onClick = {
                            releaseStickyModifiers()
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

/**
 * Botao de icone da sessao: circulo translucido de 40dp dentro de uma area
 * de toque de 48dp, para continuar alcancavel sem cobrir a area remota.
 */
@Composable
private fun SessionIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f),
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/**
 * Teclado em vetor proprio: o pacote material-icons-core nao traz o icone
 * de teclado, e o pacote extended inflaria o APK. Retangulo com teclas
 * vazadas no preenchimento par-impar.
 */
private val KeyboardIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "RemoteKeyboard",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        fun rect(x: Float, y: Float, w: Float, h: Float): List<PathNode> = listOf(
            PathNode.MoveTo(x, y),
            PathNode.LineTo(x + w, y),
            PathNode.LineTo(x + w, y + h),
            PathNode.LineTo(x, y + h),
            PathNode.Close,
        )
        val pathData = rect(2f, 6f, 20f, 12f) +
            listOf(4f, 7.5f, 11f, 14.5f, 18f).flatMap { rect(it, 9f, 2f, 2f) } +
            rect(6f, 14.5f, 12f, 2f)
        addPath(
            pathData = pathData,
            fill = SolidColor(Color.Black),
            pathFillType = PathFillType.EvenOdd,
        )
    }.build()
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
private fun errorLabel(error: SessionError?): String? = when (error) {
    SessionError.AUTH_FAILED -> stringResource(R.string.error_auth_failed)
    SessionError.NETWORK_UNREACHABLE -> stringResource(R.string.error_network_unreachable)
    SessionError.CERTIFICATE_REJECTED -> stringResource(R.string.error_certificate_rejected)
    SessionError.UNKNOWN -> stringResource(R.string.status_failed)
    else -> null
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
