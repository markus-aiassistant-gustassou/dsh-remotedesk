package io.github.markusai.dshremotedesk.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.IntSize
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
import io.github.markusai.dshremotedesk.rdpbridge.SessionRetryPolicy
import io.github.markusai.dshremotedesk.rdpbridge.SessionStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max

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
    twoFingerScrollEnabled: Boolean = true,
    onTwoFingerScrollChange: (Boolean) -> Unit = {},
    useAvc420: Boolean = false,
    onUseAvc420Change: (Boolean) -> Unit = {},
) {
    val state by engine.state.collectAsState()
    val bitmap by engine.frameBitmap.collectAsState()
    val certificatePrompt by engine.certificatePrompt.collectAsState()
    val context = LocalContext.current

    var viewSize by remember { mutableStateOf(0 to 0) }
    var started by remember { mutableStateOf(false) }
    var everConnected by remember { mutableStateOf(false) }
    var autoRetries by remember { mutableIntStateOf(0) }
    var retrying by remember { mutableStateOf(false) }
    var attemptsExhausted by remember { mutableStateOf(false) }
    var reconnectTick by remember { mutableIntStateOf(0) }
    var firstBackAtMs by remember { mutableLongStateOf(0L) }
    val snackbarHostState = remember { SnackbarHostState() }
    var lastSentSize by remember { mutableStateOf(0 to 0) }
    var remoteView by remember { mutableStateOf<RemoteSurfaceView?>(null) }
    var menuExpanded by remember { mutableStateOf(true) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var lastInteractionMs by remember { mutableStateOf(0L) }
    var stickyModifiers by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var keyBarVisible by rememberSaveable { mutableStateOf(false) }
    var sessionSettingsVisible by rememberSaveable { mutableStateOf(false) }
    var menuPosX by remember { mutableFloatStateOf(0f) }
    var menuPosY by remember { mutableFloatStateOf(0f) }
    var menuW by remember { mutableIntStateOf(0) }
    var menuH by remember { mutableIntStateOf(0) }
    var containerW by remember { mutableIntStateOf(0) }
    var containerH by remember { mutableIntStateOf(0) }
    var menuPositioned by remember { mutableStateOf(false) }
    var menuDragging by remember { mutableStateOf(false) }
    var menuPressed by remember { mutableStateOf(false) }
    var pillW by remember { mutableIntStateOf(0) }
    var pillH by remember { mutableIntStateOf(0) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    val menuAnimX = remember { Animatable(0f) }
    val menuAnimY = remember { Animatable(0f) }
    val menuScope = rememberCoroutineScope()
    val pressScale by animateFloatAsState(
        targetValue = if (menuPressed) 0.9f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "ballPress",
    )
    // Uma mola so para o morph do menu: posicao, tamanho e troca de
    // conteudo terminam juntos, sem um acabar antes do outro.
    val menuPositionSpec = spring<Float>(dampingRatio = 0.85f, stiffness = 360f)
    val menuSizeSpec = spring<IntSize>(dampingRatio = 0.85f, stiffness = 360f)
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

    fun ballMaxX(): Float = (containerW - menuBallPx).coerceAtLeast(0f)
    fun ballMinY(): Float = menuTopInsetPx
    fun ballMaxY(): Float = (containerH - menuBallPx - menuBottomInsetPx).coerceAtLeast(ballMinY())

    fun animateMenuAnimToCurrentPos() {
        val targetX = menuPosX
        val targetY = menuPosY
        settleJob?.cancel()
        settleJob = menuScope.launch {
            coroutineScope {
                launch { menuAnimX.animateTo(targetX, menuPositionSpec) }
                launch { menuAnimY.animateTo(targetY, menuPositionSpec) }
            }
        }
    }

    fun collapseMenu() {
        if (!menuExpanded) return
        val centerX = menuPosX + gripPx
        val centerY = menuPosY + menuH / 2f
        menuPosX = (centerX - gripPx).coerceIn(0f, ballMaxX())
        menuPosY = (centerY - menuBallPx / 2f).coerceIn(ballMinY(), ballMaxY())
        menuExpanded = false
        if (!menuDragging) {
            animateMenuAnimToCurrentPos()
        }
    }

    fun expandMenu() {
        if (menuExpanded) return
        val centerX = menuPosX + menuBallPx / 2f
        val centerY = menuPosY + menuBallPx / 2f
        val targetW = (if (pillW > 0) pillW else menuW).toFloat()
        val targetH = (if (pillH > 0) pillH else menuH).toFloat()
        val maxPillX = (containerW - targetW).coerceAtLeast(0f)
        val maxPillY = (containerH - targetH).coerceAtLeast(0f)
        menuPosX = (centerX - gripPx).coerceIn(0f, maxPillX)
        menuPosY = (centerY - targetH / 2f).coerceIn(0f, maxPillY)
        menuExpanded = true
        if (!menuDragging) animateMenuAnimToCurrentPos()
    }

    fun settleMenuToEdge(velocityX: Float, velocityY: Float) {
        val (vx, vy) = PointerMath.clampVelocity(velocityX, velocityY)
        val releaseX = menuPosX
        val releaseY = menuPosY
        val projectedX = releaseX + vx * 0.15f
        val projectedY = releaseY + vy * 0.15f
        val (targetX, targetY) = PointerMath.snapBallToLongEdge(
            ballX = projectedX,
            ballY = projectedY,
            ballSize = menuBallPx,
            containerWidth = containerW.toFloat(),
            containerHeight = containerH.toFloat(),
            topInset = menuTopInsetPx,
            bottomInset = menuBottomInsetPx,
        )
        menuPosX = targetX
        menuPosY = targetY
        settleJob?.cancel()
        settleJob = menuScope.launch {
            menuAnimX.snapTo(releaseX)
            menuAnimY.snapTo(releaseY)
            coroutineScope {
                launch { menuAnimX.animateTo(targetX, menuPositionSpec, initialVelocity = vx) }
                launch { menuAnimY.animateTo(targetY, menuPositionSpec, initialVelocity = vy) }
            }
        }
    }

    fun releaseStickyModifiers() {
        stickyModifiers.forEach { engine.sendKey(it, false) }
        stickyModifiers = emptySet()
    }

    fun disconnectAndLeave() {
        releaseStickyModifiers()
        engine.disconnect()
        onDisconnect()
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

    suspend fun beginAttempt(): Boolean {
        repeat(8) {
            if (started) return true
            val (width, height) = viewSize
            val began = engine.connect(profile, plaintextPassword, width, height)
            if (began) {
                started = true
                lastSentSize = SessionSizePolicy.sizeFor(profile.resolutionMode, width, height)
                return true
            }
            delay(250)
        }
        return false
    }

    LaunchedEffect(reconnectTick) {
        everConnected = false
        autoRetries = 0
        retrying = false
        attemptsExhausted = false
        withTimeoutOrNull(600) {
            snapshotFlow { viewSize }.first { (width, height) -> width > 0 && height > 0 }
        }
        if (!started) {
            val began = beginAttempt()
            if (!began) attemptsExhausted = true
        }
        snapshotFlow { state.status }.collect { status ->
            when (status) {
                SessionStatus.CONNECTED -> {
                    everConnected = true
                    retrying = false
                    attemptsExhausted = false
                }
                SessionStatus.FAILED -> {
                    if (SessionRetryPolicy.shouldAutoRetry(everConnected, autoRetries, state.error)) {
                        retrying = true
                        delay(SessionRetryPolicy.backoffMs(autoRetries))
                        autoRetries++
                        started = false
                        val began = beginAttempt()
                        retrying = false
                        if (!began) attemptsExhausted = true
                    } else {
                        attemptsExhausted = true
                    }
                }
                else -> Unit
            }
        }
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

    val backHintText = stringResource(R.string.back_disconnect_hint)

    BackHandler(
        enabled = state.status == SessionStatus.CONNECTING || state.status == SessionStatus.CONNECTED,
    ) {
        if (sessionSettingsVisible) {
            sessionSettingsVisible = false
            return@BackHandler
        }
        if (keyBarVisible) {
            keyBarVisible = false
            firstBackAtMs = 0L
            snackbarHostState.currentSnackbarData?.dismiss()
            return@BackHandler
        }
        val now = System.currentTimeMillis()
        if (PointerMath.isSecondBack(firstBackAtMs, now)) {
            disconnectAndLeave()
        } else {
            firstBackAtMs = now
            menuScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(backHintText)
            }
        }
    }

    LaunchedEffect(firstBackAtMs) {
        if (firstBackAtMs > 0L) {
            delay(3000)
            firstBackAtMs = 0L
            snackbarHostState.currentSnackbarData?.dismiss()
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

    // Os callbacks do motor capturam a RemoteSurfaceView: sem limpar na
    // saida da composicao, a vista morta continua recebendo invalidacoes.
    DisposableEffect(profile.id) {
        onDispose {
            (engine as? FreeRdpSessionEngine)?.let { freeEngine ->
                freeEngine.onFrameUpdated = null
                freeEngine.onCursorUpdated = null
            }
        }
    }

    LaunchedEffect(containerW, containerH, menuW, menuH, menuExpanded) {
        if (!menuPositioned && containerW > 0 && containerH > 0 && menuW > 0 && menuH > 0 && menuExpanded) {
            val maxX = (containerW - menuW).coerceAtLeast(0)
            val maxY = (containerH - menuH).coerceAtLeast(0)
            val minY = (menuTopInsetPx + menuMarginPx).toInt()
            menuPosX = (containerW - menuW - menuMarginPx).toInt().coerceIn(0, maxX).toFloat()
            menuPosY = minY.coerceAtMost(maxY).toFloat()
            menuAnimX.snapTo(menuPosX)
            menuAnimY.snapTo(menuPosY)
            menuPositioned = true
        }
    }

    LaunchedEffect(containerW, containerH) {
        if (containerW <= 0 || containerH <= 0 || menuDragging) return@LaunchedEffect
        if (menuPositioned) {
            val formW = if (menuExpanded) menuW.toFloat() else menuBallPx
            val formH = if (menuExpanded) menuH.toFloat() else menuBallPx
            menuPosX = menuPosX.coerceIn(0f, (containerW - formW).coerceAtLeast(0f))
            menuPosY = menuPosY.coerceIn(0f, (containerH - formH).coerceAtLeast(0f))
            menuAnimX.snapTo(menuPosX)
            menuAnimY.snapTo(menuPosY)
        }
    }

    LaunchedEffect(menuW, menuH, menuExpanded, menuDragging) {
        if (menuExpanded && !menuDragging && menuW > 0 && menuH > 0) {
            delay(250)
            pillW = menuW
            pillH = menuH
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
                    view.onTextInput = { text ->
                        // Com Ctrl/Alt/Win travado, letra e digito precisam
                        // sair como tecla comum: texto Unicode chega sem
                        // modificador e o atalho nao acontece no Windows.
                        // O teclado virtual confirma a letra as vezes junto
                        // com o espaco seguinte ("c "): o espaco nao sai.
                        val shortcutVk = PointerMath.shortcutCharFromCommitted(text)
                            ?.let { PointerMath.shortcutVirtualKey(it) }
                        if (stickyModifiers.isNotEmpty() && shortcutVk != null) {
                            pressVirtualKey(shortcutVk)
                        } else {
                            withStickyModifiers { engine.sendText(text) }
                        }
                    }
                    // Tecla fisica ou de hardware: encaminha down e up
                    // como vier, para segurar seta repetir a acao no PC em
                    // vez de virar toques completos a cada repeticao.
                    view.onSpecialKey = { vk, down ->
                        engine.sendKey(vk, down)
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
                    view.twoFingerScrollEnabled = twoFingerScrollEnabled
                    if (engine is FreeRdpSessionEngine) {
                        engine.useAvc420 = useAvc420
                        view.frameLock = engine.bitmapLock
                        engine.onFrameUpdated = { frameX, frameY, frameW, frameH ->
                            view.addDirtyFrame(frameX, frameY, frameW, frameH)
                        }
                        engine.onCursorUpdated = {
                            view.post { view.invalidate() }
                        }
                    }
                }
            },
            update = { view ->
                view.touchMode = profile.touchMode
                view.twoFingerScrollEnabled = twoFingerScrollEnabled
                (engine as? FreeRdpSessionEngine)?.useAvc420 = useAvc420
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
                .graphicsLayer {
                    translationX = if (menuDragging) menuPosX else menuAnimX.value
                    translationY = if (menuDragging) menuPosY else menuAnimY.value
                    scaleX = pressScale
                    scaleY = pressScale
                },
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f),
                modifier = Modifier
                    .onSizeChanged { size ->
                        menuW = size.width
                        menuH = size.height
                    }
                    .pointerInput(containerW, containerH) {
                      awaitPointerEventScope {
                        val slopPx = 6.dp.toPx()
                        while (true) {
                            val downEvent = awaitPointerEvent(PointerEventPass.Initial)
                            val downChange = downEvent.changes
                                .firstOrNull { it.changedToDownIgnoreConsumed() } ?: continue
                            if (downChange.position.x > menuBallPx) continue
                            settleJob?.cancel()
                            menuPosX = menuAnimX.value
                            menuPosY = menuAnimY.value
                            menuPressed = true
                            val tracker = VelocityTracker()
                            tracker.addPosition(downChange.uptimeMillis, downChange.position)
                            var lastPos = downChange.position
                            var movedX = 0f
                            var movedY = 0f
                            var dragging = false
                            var finished = false
                            while (!finished) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes
                                    .firstOrNull { it.id == downChange.id } ?: continue
                                when {
                                    !change.pressed -> {
                                        menuPressed = false
                                        if (dragging) {
                                            val velocity = if (change.changedToUpIgnoreConsumed()) {
                                                tracker.calculateVelocity()
                                            } else {
                                                Velocity(0f, 0f)
                                            }
                                            menuDragging = false
                                            settleMenuToEdge(velocity.x, velocity.y)
                                            interactionTick++
                                        } else if (change.changedToUpIgnoreConsumed()) {
                                            if (menuExpanded) collapseMenu() else expandMenu()
                                        }
                                        finished = true
                                    }
                                    change.pressed -> {
                                        tracker.addPosition(change.uptimeMillis, change.position)
                                        val delta = change.position - lastPos
                                        lastPos = change.position
                                        movedX += delta.x
                                        movedY += delta.y
                                        if (!dragging && hypot(movedX, movedY) > slopPx) {
                                            dragging = true
                                            menuDragging = true
                                            if (menuExpanded) collapseMenu()
                                        }
                                        if (dragging) {
                                            change.consume()
                                            menuPosX = (menuPosX + delta.x).coerceIn(0f, ballMaxX())
                                            menuPosY = (menuPosY + delta.y)
                                                .coerceIn(ballMinY(), ballMaxY())
                                        }
                                    }
                                }
                            }
                            menuPressed = false
                        }
                      }
                    },
            ) {
                AnimatedContent(
                    targetState = menuExpanded,
                    transitionSpec = {
                        (fadeIn(tween(160)) togetherWith fadeOut(tween(160))).using(
                            SizeTransform(
                                clip = true,
                                sizeAnimationSpec = { _, _ -> menuSizeSpec },
                            ),
                        )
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
                                icon = Icons.Filled.Settings,
                                contentDescription = stringResource(R.string.settings_title),
                                onClick = {
                                    sessionSettingsVisible = true
                                    interactionTick++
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

        val showFailureCard = attemptsExhausted && !retrying &&
            (state.status == SessionStatus.FAILED || state.error == SessionError.ENGINE_NOT_READY)
        if (showFailureCard) {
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
                                reconnectTick++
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
                        onClick = { disconnectAndLeave() },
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

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            )
        }

    }

    if (sessionSettingsVisible) {
        ModalBottomSheet(
            onDismissRequest = { sessionSettingsVisible = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(R.string.gestures_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.two_finger_scroll_label))
                            Text(
                                text = stringResource(R.string.two_finger_scroll_helper),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = twoFingerScrollEnabled,
                            onCheckedChange = { enabled ->
                                onTwoFingerScrollChange(enabled)
                                interactionTick++
                            },
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.video_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.setting_avc420))
                            Text(
                                text = stringResource(R.string.setting_avc420_helper),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = useAvc420,
                            onCheckedChange = { enabled ->
                                onUseAvc420Change(enabled)
                                interactionTick++
                            },
                        )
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
