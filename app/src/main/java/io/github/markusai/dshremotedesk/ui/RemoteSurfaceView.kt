package io.github.markusai.dshremotedesk.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.os.SystemClock
import android.view.Choreographer
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import io.github.markusai.dshremotedesk.model.TouchMode
import io.github.markusai.dshremotedesk.rdpbridge.PointerAction
import io.github.markusai.dshremotedesk.rdpbridge.RemoteCursor
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

class RemoteSurfaceView(context: Context) : View(context) {

    var onPointer: ((Int, Int, PointerAction) -> Unit)? = null
    var onTextInput: ((String) -> Unit)? = null
    var onSpecialKey: ((Int, Boolean) -> Unit)? = null
    var onSizeMeasured: ((Int, Int) -> Unit)? = null
    var onUserInteraction: (() -> Unit)? = null
    var cursorProvider: (() -> RemoteCursor?)? = null
    // Cadeado compartilhado com o motor: a escrita nativa dos pixels e o
    // desenho leem o mesmo Bitmap. Sem ele, um frame pode sair rasgado.
    var frameLock: Any? = null

    var touchMode: TouchMode = TouchMode.TOUCHPAD
        set(value) {
            // A tela de sessao reaplica o modo a cada recomposicao: repetir
            // o mesmo valor nao pode recentralizar o cursor nem redesenhar.
            if (field == value) return
            field = value
            invalidate()
        }

    var twoFingerScrollEnabled: Boolean = true
        set(value) {
            // Mesmo padrao do touchMode: repetir o mesmo valor a cada
            // recomposicao nao pode ter efeito colateral nenhum.
            if (field == value) return
            field = value
        }

    private var bitmap: Bitmap? = null
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val destRect = RectF()
    private val cursorRect = RectF()
    private val dirtyRect = Rect()
    private val cursorFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = android.graphics.Color.WHITE
    }
    private val cursorStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.6f
        color = android.graphics.Color.BLACK
    }
    private val defaultCursorPath = Path().apply {
        moveTo(4f, 2f)
        lineTo(19f, 12f)
        lineTo(12f, 13f)
        lineTo(15.5f, 21f)
        lineTo(12.5f, 22.5f)
        lineTo(9f, 14.5f)
        lineTo(4f, 19f)
        close()
    }
    private var pendingMoveX = 0
    private var pendingMoveY = 0
    private var hasPendingMove = false
    private var moveCallbackScheduled = false
    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            moveCallbackScheduled = false
            dispatchPendingMove()
        }
    }

    private var fitScale = 1f
    private var zoom = 1f
    private var panX = 0f
    private var panY = 0f
    private var offsetX = 0f
    private var offsetY = 0f

    private var cursorX = 0f
    private var cursorY = 0f
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var downTimeMs = 0L
    private var downX = 0f
    private var downY = 0f
    private var leftButtonDown = false
    private var longPressHandled = false
    private var twoFingerTapHandled = false
    private var twoFingerGestureDone = false
    private var pinching = false
    private var pinchDistance = 0f
    private var pinchStartDistance = 0f
    private var twoFingerMode = PointerMath.TwoFingerDecision.UNDECIDED
    private var secondDownTimeMs = 0L
    private var pinchStartMidX = 0f
    private var pinchStartMidY = 0f
    private var lastTwoFingerX = 0f
    private var lastTwoFingerY = 0f
    private var scrollAccumulator = 0f
    private val dirtyLock = Object()
    private val pendingDirtyRect = Rect()
    private val framePostScheduled = AtomicBoolean(false)

    private val longPressRunnable = Runnable {
        if (pinching || twoFingerTapHandled) return@Runnable
        val moved = hypot(lastTouchX - downX, lastTouchY - downY)
        if (moved > TAP_SLOP_PX) return@Runnable
        val x = cursorX.roundToInt()
        val y = cursorY.roundToInt()
        // No modo ponteiro o botao esquerdo esta pressionado desde o encoste:
        // solta ele antes do clique direito para nao grudar arrastando.
        if (leftButtonDown) {
            flushPendingMove()
            onPointer?.invoke(x, y, PointerAction.LEFT_UP)
            leftButtonDown = false
        }
        onPointer?.invoke(x, y, PointerAction.RIGHT_DOWN)
        onPointer?.invoke(x, y, PointerAction.RIGHT_UP)
        longPressHandled = true
    }

    init {
        isFocusableInTouchMode = true
        // Preto fixo e documentado: é a cor das faixas ao redor da área remota.
        setBackgroundColor(android.graphics.Color.BLACK)
    }

    fun setBitmap(newBitmap: Bitmap?) {
        if (bitmap === newBitmap) return
        val oldWidth = bitmap?.width ?: 0
        val oldHeight = bitmap?.height ?: 0
        bitmap = newBitmap
        synchronized(dirtyLock) { pendingDirtyRect.setEmpty() }
        if (oldWidth > 0 && oldHeight > 0 && width > 0 && height > 0) {
            val newImage = newBitmap
            if (newImage != null && newImage.width > 0 && newImage.height > 0) {
                val oldFit = minOf(width.toFloat() / oldWidth, height.toFloat() / oldHeight)
                val newFit = minOf(width.toFloat() / newImage.width, height.toFloat() / newImage.height)
                if (oldFit > 0f) {
                    val ratio = newFit / oldFit
                    panX *= ratio
                    panY *= ratio
                }
            }
        }
        updateTransform()
        val (x, y) = PointerMath.preservedCursor(
            oldX = cursorX,
            oldY = cursorY,
            oldWidth = oldWidth,
            oldHeight = oldHeight,
            newWidth = remoteWidth(),
            newHeight = remoteHeight(),
        )
        cursorX = x
        cursorY = y
        invalidate()
    }

    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        super.onSizeChanged(width, height, oldWidth, oldHeight)
        updateTransform()
        if (width > 0 && height > 0) onSizeMeasured?.invoke(width, height)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(longPressRunnable)
        if (moveCallbackScheduled) {
            Choreographer.getInstance().removeFrameCallback(frameCallback)
            moveCallbackScheduled = false
        }
        framePostScheduled.set(false)
        synchronized(dirtyLock) { pendingDirtyRect.setEmpty() }
        super.onDetachedFromWindow()
    }

    fun showKeyboard() {
        requestFocus()
        val manager = context.getSystemService(InputMethodManager::class.java) ?: return
        manager.restartInput(this)
        manager.showSoftInput(this, InputMethodManager.SHOW_IMPLICIT)
    }

    fun addDirtyFrame(remoteX: Int, remoteY: Int, remoteWidth: Int, remoteHeight: Int) {
        synchronized(dirtyLock) {
            pendingDirtyRect.union(
                remoteX,
                remoteY,
                remoteX + remoteWidth,
                remoteY + remoteHeight,
            )
        }
        if (framePostScheduled.compareAndSet(false, true)) {
            post {
                framePostScheduled.set(false)
                val snapshot = Rect()
                synchronized(dirtyLock) {
                    snapshot.set(pendingDirtyRect)
                    pendingDirtyRect.setEmpty()
                }
                if (!snapshot.isEmpty) {
                    invalidateFrame(snapshot)
                }
            }
        }
    }

    fun invalidateFrame(remoteDirty: Rect?) {
        val image = bitmap
        if (image == null || remoteDirty == null || remoteDirty.isEmpty) {
            invalidate()
            return
        }
        val s = scale()
        if (s <= 0f) {
            invalidate()
            return
        }
        dirtyRect.set(
            (offsetX + remoteDirty.left * s).toInt() - 2,
            (offsetY + remoteDirty.top * s).toInt() - 2,
            (offsetX + remoteDirty.right * s).toInt() + 2,
            (offsetY + remoteDirty.bottom * s).toInt() + 2,
        )
        dirtyRect.intersect(0, 0, width, height)
        if (dirtyRect.isEmpty) return
        if (dirtyRect.width() >= width && dirtyRect.height() >= height) {
            invalidate()
        } else {
            invalidate(dirtyRect)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val image = bitmap ?: return
        destRect.set(offsetX, offsetY, offsetX + image.width * scale(), offsetY + image.height * scale())
        val lock = frameLock
        if (lock != null) {
            synchronized(lock) { canvas.drawBitmap(image, null, destRect, paint) }
        } else {
            canvas.drawBitmap(image, null, destRect, paint)
        }
        drawRemoteCursor(canvas)
    }

    private fun drawRemoteCursor(canvas: Canvas) {
        val cursor = cursorProvider?.invoke() ?: return
        if (!cursor.visible) return
        val s = scale()
        if (s <= 0f) return
        val viewX = offsetX + cursorX * s
        val viewY = offsetY + cursorY * s
        // Altura visual unica de 18dp nos dois formatos: nem o cursor do
        // servidor encolhido pela sessao, nem o bitmap de 32dp desenhado
        // na escala cheia da densidade.
        val density = resources.displayMetrics.density
        val bitmap = cursor.bitmap
        if (bitmap != null) {
            val cursorScale = PointerMath.cursorScale(density, bitmap.height)
            if (cursorScale <= 0f) return
            cursorRect.set(
                viewX - cursor.hotX * cursorScale,
                viewY - cursor.hotY * cursorScale,
                viewX + (bitmap.width - cursor.hotX) * cursorScale,
                viewY + (bitmap.height - cursor.hotY) * cursorScale,
            )
            canvas.drawBitmap(bitmap, null, cursorRect, paint)
        } else if (cursor.isDefault) {
            val defaultScale = PointerMath.defaultCursorScale(density)
            if (defaultScale <= 0f) return
            canvas.save()
            canvas.translate(viewX, viewY)
            canvas.scale(defaultScale, defaultScale)
            canvas.drawPath(defaultCursorPath, cursorStrokePaint)
            canvas.drawPath(defaultCursorPath, cursorFillPaint)
            canvas.restore()
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                onUserInteraction?.invoke()
                requestFocus()
                downTimeMs = SystemClock.uptimeMillis()
                downX = event.x
                downY = event.y
                lastTouchX = event.x
                lastTouchY = event.y
                longPressHandled = false
                twoFingerTapHandled = false
                twoFingerGestureDone = false
                twoFingerMode = PointerMath.TwoFingerDecision.UNDECIDED
                pinching = false
                if (touchMode == TouchMode.POINTER) {
                    val remote = toRemote(event.x, event.y)
                    cursorX = remote.first
                    cursorY = remote.second
                    onPointer?.invoke(remote.first.roundToInt(), remote.second.roundToInt(), PointerAction.MOVE)
                    onPointer?.invoke(remote.first.roundToInt(), remote.second.roundToInt(), PointerAction.LEFT_DOWN)
                    leftButtonDown = true
                }
                postDelayed(longPressRunnable, LONG_PRESS_MS)
                return true
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                removeCallbacks(longPressRunnable)
                if (event.actionIndex == 1) {
                    if (leftButtonDown) {
                        flushPendingMove()
                        onPointer?.invoke(
                            cursorX.roundToInt(),
                            cursorY.roundToInt(),
                            PointerAction.LEFT_UP,
                        )
                        leftButtonDown = false
                    }
                    // O clique direito de dois dedos so e decidido ao soltar:
                    // disparar no encoste roubaria o comeco de uma pinca rapida.
                    secondDownTimeMs = SystemClock.uptimeMillis()
                    pinching = true
                    twoFingerGestureDone = false
                    twoFingerMode = PointerMath.TwoFingerDecision.UNDECIDED
                    pinchDistance = pointerDistance(event)
                    pinchStartDistance = pinchDistance
                    pinchStartMidX = (event.getX(0) + event.getX(1)) / 2f
                    pinchStartMidY = (event.getY(0) + event.getY(1)) / 2f
                    lastTwoFingerX = pinchStartMidX
                    lastTwoFingerY = pinchStartMidY
                    scrollAccumulator = 0f
                }
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                onUserInteraction?.invoke()
                if (event.pointerCount >= 2 && pinching) {
                    val distance = pointerDistance(event)
                    val middleX = (event.getX(0) + event.getX(1)) / 2f
                    val middleY = (event.getY(0) + event.getY(1)) / 2f
                    val previousMode = twoFingerMode
                    twoFingerMode = PointerMath.twoFingerDecision(
                        current = twoFingerMode,
                        startDistance = pinchStartDistance,
                        distance = distance,
                        midDx = middleX - pinchStartMidX,
                        midDy = middleY - pinchStartMidY,
                    )
                    if (twoFingerMode == PointerMath.TwoFingerDecision.PINCH &&
                        previousMode != PointerMath.TwoFingerDecision.PINCH
                    ) {
                        // A trava da pinca zera o acumulado do periodo
                        // indeciso: o zoom conta so daqui em diante.
                        pinchDistance = distance
                    }
                    val deltaX = middleX - lastTwoFingerX
                    val deltaY = middleY - lastTwoFingerY
                    lastTwoFingerX = middleX
                    lastTwoFingerY = middleY
                    when (twoFingerMode) {
                        PointerMath.TwoFingerDecision.PINCH -> {
                            if (pinchDistance > 0f && distance > 0f) {
                                val newZoom = PointerMath.pinchZoom(zoom, distance / pinchDistance)
                                if (newZoom != zoom) {
                                    val (anchoredX, anchoredY) = PointerMath.zoomKeepingAnchor(
                                        offsetX = offsetX,
                                        offsetY = offsetY,
                                        anchorX = middleX,
                                        anchorY = middleY,
                                        oldScale = scale(),
                                        newScale = fitScale * newZoom,
                                    )
                                    zoom = newZoom
                                    panX = anchoredX
                                    panY = anchoredY
                                    if (zoom <= PointerMath.MIN_ZOOM) {
                                        panX = 0f
                                        panY = 0f
                                    }
                                }
                            }
                            pinchDistance = distance
                        }
                        PointerMath.TwoFingerDecision.SCROLL -> {
                            if (twoFingerScrollEnabled) {
                                scrollAccumulator += deltaY
                                val (notches, remainder) = PointerMath.consumeScroll(scrollAccumulator)
                                scrollAccumulator = remainder
                                if (notches != 0) {
                                    val action = if (notches > 0) PointerAction.SCROLL_DOWN else PointerAction.SCROLL_UP
                                    repeat(abs(notches)) {
                                        onPointer?.invoke(cursorX.roundToInt(), cursorY.roundToInt(), action)
                                    }
                                }
                            } else if (zoom > PointerMath.MIN_ZOOM) {
                                panX += deltaX
                                panY += deltaY
                            }
                        }
                        PointerMath.TwoFingerDecision.UNDECIDED -> Unit
                    }
                    updateTransform()
                    return true
                }
                if (event.pointerCount != 1) return true
                if (touchMode == TouchMode.POINTER) {
                    val remote = toRemote(event.x, event.y)
                    cursorX = remote.first
                    cursorY = remote.second
                    queuePendingMove(remote.first.roundToInt(), remote.second.roundToInt())
                    invalidate()
                } else {
                    val currentScale = scale()
                    val dx = PointerMath.touchpadDelta(event.x - lastTouchX, currentScale)
                    val dy = PointerMath.touchpadDelta(event.y - lastTouchY, currentScale)
                    cursorX = (cursorX + dx).coerceIn(0f, remoteWidth().coerceAtLeast(1).toFloat())
                    cursorY = (cursorY + dy).coerceIn(0f, remoteHeight().coerceAtLeast(1).toFloat())
                    queuePendingMove(cursorX.roundToInt(), cursorY.roundToInt())
                    invalidate()
                }
                lastTouchX = event.x
                lastTouchY = event.y
                return true
            }

            MotionEvent.ACTION_POINTER_UP -> {
                if (event.pointerCount == 2) {
                    val quick = SystemClock.uptimeMillis() - secondDownTimeMs < TWO_FINGER_TAP_MS
                    val middleX = (event.getX(0) + event.getX(1)) / 2f
                    val middleY = (event.getY(0) + event.getY(1)) / 2f
                    val stayed = hypot(middleX - pinchStartMidX, middleY - pinchStartMidY) < TAP_SLOP_PX
                    if (pinching && quick && stayed &&
                        twoFingerMode == PointerMath.TwoFingerDecision.UNDECIDED &&
                        !twoFingerTapHandled
                    ) {
                        val x = cursorX.roundToInt()
                        val y = cursorY.roundToInt()
                        onPointer?.invoke(x, y, PointerAction.RIGHT_DOWN)
                        onPointer?.invoke(x, y, PointerAction.RIGHT_UP)
                        twoFingerTapHandled = true
                    }
                    // O dedo que fica vira a referencia do proximo
                    // movimento de um dedo. Sem isto, o delta seria
                    // calculado contra o ponto medio antigo e o cursor
                    // saltaria ao soltar o segundo dedo.
                    val remainingIndex = if (event.actionIndex == 0) 1 else 0
                    if (event.pointerCount > remainingIndex) {
                        lastTouchX = event.getX(remainingIndex)
                        lastTouchY = event.getY(remainingIndex)
                    }
                    twoFingerGestureDone = true
                    pinching = false
                    twoFingerMode = PointerMath.TwoFingerDecision.UNDECIDED
                    scrollAccumulator = 0f
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                removeCallbacks(longPressRunnable)
                flushPendingMove()
                val duration = SystemClock.uptimeMillis() - downTimeMs
                val moved = hypot(event.x - downX, event.y - downY)
                when {
                    pinching || twoFingerTapHandled || twoFingerGestureDone || longPressHandled -> Unit
                    touchMode == TouchMode.TOUCHPAD && duration < TAP_MS && moved < TAP_SLOP_PX -> {
                        onPointer?.invoke(cursorX.roundToInt(), cursorY.roundToInt(), PointerAction.LEFT_DOWN)
                        onPointer?.invoke(cursorX.roundToInt(), cursorY.roundToInt(), PointerAction.LEFT_UP)
                    }
                    leftButtonDown -> {
                        onPointer?.invoke(cursorX.roundToInt(), cursorY.roundToInt(), PointerAction.LEFT_UP)
                    }
                }
                leftButtonDown = false
                pinching = false
                twoFingerMode = PointerMath.TwoFingerDecision.UNDECIDED
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(longPressRunnable)
                flushPendingMove()
                if (leftButtonDown) {
                    onPointer?.invoke(cursorX.roundToInt(), cursorY.roundToInt(), PointerAction.LEFT_UP)
                }
                leftButtonDown = false
                pinching = false
                twoFingerMode = PointerMath.TwoFingerDecision.UNDECIDED
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val vk = specialKeyCode(keyCode)
        if (vk != null) {
            onSpecialKey?.invoke(vk, true)
            return true
        }
        val unicode = event.unicodeChar
        if (unicode != 0 && event.action == KeyEvent.ACTION_DOWN) {
            onTextInput?.invoke(unicode.toChar().toString())
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        val vk = specialKeyCode(keyCode)
        if (vk != null) {
            onSpecialKey?.invoke(vk, false)
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onCreateInputConnection(outAttrs: EditorInfo): InputConnection {
        outAttrs.inputType = EditorInfo.TYPE_CLASS_TEXT
        return object : BaseInputConnection(this, false) {
            override fun commitText(text: CharSequence?, newCursorPosition: Int): Boolean {
                val value = text?.toString().orEmpty()
                if (value.isNotEmpty()) onTextInput?.invoke(value)
                return true
            }

            override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
                repeat(beforeLength.coerceAtLeast(0)) {
                    onSpecialKey?.invoke(VK_BACK, true)
                    onSpecialKey?.invoke(VK_BACK, false)
                }
                return true
            }
        }
    }

    private fun queuePendingMove(x: Int, y: Int) {
        pendingMoveX = x
        pendingMoveY = y
        hasPendingMove = true
        if (!moveCallbackScheduled) {
            moveCallbackScheduled = true
            Choreographer.getInstance().postFrameCallback(frameCallback)
        }
    }

    private fun dispatchPendingMove() {
        if (!hasPendingMove) return
        hasPendingMove = false
        onPointer?.invoke(pendingMoveX, pendingMoveY, PointerAction.MOVE)
    }

    private fun flushPendingMove() {
        if (moveCallbackScheduled) {
            Choreographer.getInstance().removeFrameCallback(frameCallback)
            moveCallbackScheduled = false
        }
        dispatchPendingMove()
    }

    private fun scale(): Float = fitScale * zoom

    private fun remoteWidth(): Int = bitmap?.width ?: 0

    private fun remoteHeight(): Int = bitmap?.height ?: 0

    private fun updateTransform() {
        val image = bitmap ?: return
        if (width == 0 || height == 0 || image.width == 0 || image.height == 0) return
        fitScale = minOf(width.toFloat() / image.width, height.toFloat() / image.height)
        offsetX = PointerMath.clampPan(panX, image.width * scale(), width.toFloat())
        offsetY = PointerMath.clampPan(panY, image.height * scale(), height.toFloat())
        invalidate()
    }

    private fun toRemote(viewX: Float, viewY: Float): Pair<Float, Float> {
        val s = scale()
        if (s <= 0f) return 0f to 0f
        val x = ((viewX - offsetX) / s).coerceIn(0f, remoteWidth().coerceAtLeast(1).toFloat())
        val y = ((viewY - offsetY) / s).coerceIn(0f, remoteHeight().coerceAtLeast(1).toFloat())
        return x to y
    }

    private fun pointerDistance(event: MotionEvent): Float {
        val dx = event.getX(0) - event.getX(1)
        val dy = event.getY(0) - event.getY(1)
        return hypot(dx, dy)
    }

    private fun specialKeyCode(keyCode: Int): Int? = when (keyCode) {
        KeyEvent.KEYCODE_DEL -> VK_BACK
        KeyEvent.KEYCODE_FORWARD_DEL -> VK_DELETE
        KeyEvent.KEYCODE_TAB -> VK_TAB
        KeyEvent.KEYCODE_ENTER -> VK_RETURN
        KeyEvent.KEYCODE_ESCAPE -> VK_ESCAPE
        KeyEvent.KEYCODE_SPACE -> VK_SPACE
        KeyEvent.KEYCODE_DPAD_LEFT -> VK_LEFT
        KeyEvent.KEYCODE_DPAD_RIGHT -> VK_RIGHT
        KeyEvent.KEYCODE_DPAD_UP -> VK_UP
        KeyEvent.KEYCODE_DPAD_DOWN -> VK_DOWN
        KeyEvent.KEYCODE_HOME -> VK_HOME
        KeyEvent.KEYCODE_MOVE_HOME -> VK_HOME
        KeyEvent.KEYCODE_MOVE_END -> VK_END
        KeyEvent.KEYCODE_PAGE_UP -> VK_PRIOR
        KeyEvent.KEYCODE_PAGE_DOWN -> VK_NEXT
        KeyEvent.KEYCODE_INSERT -> VK_INSERT
        KeyEvent.KEYCODE_SHIFT_LEFT -> VK_LSHIFT
        KeyEvent.KEYCODE_SHIFT_RIGHT -> VK_RSHIFT
        KeyEvent.KEYCODE_CTRL_LEFT -> VK_LCONTROL
        KeyEvent.KEYCODE_CTRL_RIGHT -> VK_RCONTROL
        KeyEvent.KEYCODE_ALT_LEFT -> VK_LMENU
        KeyEvent.KEYCODE_ALT_RIGHT -> VK_RMENU
        KeyEvent.KEYCODE_META_LEFT -> VK_LWIN
        KeyEvent.KEYCODE_META_RIGHT -> VK_RWIN
        else -> null
    }

    private companion object {
        const val LONG_PRESS_MS = 500L
        const val TWO_FINGER_TAP_MS = 250L
        const val TAP_MS = 300L
        const val TAP_SLOP_PX = 24f

        const val VK_BACK = 0x08
        const val VK_TAB = 0x09
        const val VK_RETURN = 0x0D
        const val VK_SHIFT = 0x10
        const val VK_ESCAPE = 0x1B
        const val VK_SPACE = 0x20
        const val VK_PRIOR = 0x21
        const val VK_NEXT = 0x22
        const val VK_END = 0x23
        const val VK_HOME = 0x24
        const val VK_LEFT = 0x25
        const val VK_UP = 0x26
        const val VK_RIGHT = 0x27
        const val VK_DOWN = 0x28
        const val VK_INSERT = 0x2D
        const val VK_DELETE = 0x2E
        const val VK_LSHIFT = 0xA0
        const val VK_RSHIFT = 0xA1
        const val VK_LCONTROL = 0xA2
        const val VK_RCONTROL = 0xA3
        const val VK_LMENU = 0xA4
        const val VK_RMENU = 0xA5
        const val VK_LWIN = 0x5B
        const val VK_RWIN = 0x5C
    }
}
