package io.github.markusai.dshremotedesk.ui

import kotlin.math.abs
import kotlin.math.hypot

/**
 * Matematica pura do ponteiro, sem dependencia da tela.
 *
 * A escala e a razao entre pixels da tela do celular e pixels da area
 * remota (fitScale vezes zoom). No modo touchpad, o cursor precisa andar
 * na tela na mesma proporcao do dedo, entao o deslocamento remoto e o
 * deslocamento do dedo multiplicado pela sensibilidade e dividido pela
 * escala. Com escala menor que 1, um pixel de dedo vale mais de um pixel
 * remoto; com escala maior que 1, vale menos.
 */
object PointerMath {

    const val TOUCHPAD_SENSITIVITY = 1.5f
    const val SCROLL_STEP_PX = 72f
    const val MAX_NOTCHES_PER_MOVE = 3

    /** Altura visual alvo do cursor desenhado, em dp, nos dois formatos. */
    const val CURSOR_TARGET_HEIGHT_DP = 18f

    /** Altura do desenho da seta padrao em unidades dp (o caminho vai de 2 a 22). */
    const val DEFAULT_CURSOR_HEIGHT_DP = 20f

    const val MIN_ZOOM = 1f
    const val MAX_ZOOM = 4f

    fun touchpadDelta(viewDeltaPx: Float, scale: Float, sensitivity: Float = TOUCHPAD_SENSITIVITY): Float {
        if (scale <= 0f) return 0f
        return viewDeltaPx * sensitivity / scale
    }

    /** Modo travado de um gesto de dois dedos ate os dedos levantarem. */
    enum class TwoFingerDecision {
        UNDECIDED,
        SCROLL,
        PINCH,
    }

    const val TWO_FINGER_PINCH_MIN_CHANGE_PX = 40f
    const val TWO_FINGER_PINCH_RATIO = 0.20f
    const val TWO_FINGER_SCROLL_DECISION_PX = 24f

    /**
     * Classifica um gesto de dois dedos uma unica vez.
     *
     * Decidido nao volta atras dentro do mesmo gesto: numa rolagem real a
     * distancia entre os dedos deriva, e reavaliar a cada evento trocaria
     * rolagem por pinca no meio do arrasto. A pinca e avaliada antes da
     * rolagem porque numa pinca assimetrica (um dedo parado, outro se
     * movendo) o ponto medio tambem anda, e os dois limites podem cruzar
     * no mesmo evento.
     */
    fun twoFingerDecision(
        current: TwoFingerDecision,
        startDistance: Float,
        distance: Float,
        midDx: Float,
        midDy: Float,
    ): TwoFingerDecision {
        if (current != TwoFingerDecision.UNDECIDED) return current
        if (startDistance <= 0f) return current
        val change = abs(distance - startDistance)
        val pinchThreshold = maxOf(
            TWO_FINGER_PINCH_MIN_CHANGE_PX,
            startDistance * TWO_FINGER_PINCH_RATIO,
        )
        if (change >= pinchThreshold) return TwoFingerDecision.PINCH
        if (hypot(midDx, midDy) >= TWO_FINGER_SCROLL_DECISION_PX) {
            return TwoFingerDecision.SCROLL
        }
        return TwoFingerDecision.UNDECIDED
    }

    /**
     * Codigo virtual para atalho de teclado com modificador travado.
     *
     * Texto Unicode nao carrega modificador para o Windows: com Ctrl
     * pressionado, digitar a letra precisa sair como tecla comum para o
     * atalho (Ctrl+C, Ctrl+V) acontecer. So letras e digitos ASCII tem
     * correspondencia direta; o resto continua como texto.
     */
    fun shortcutVirtualKey(char: Char): Int? = when (char) {
        in 'A'..'Z' -> char.code
        in 'a'..'z' -> char.uppercaseChar().code
        in '0'..'9' -> char.code
        else -> null
    }

    /**
     * Caractere de atalho num texto recem-confirmado pelo teclado virtual.
     *
     * O teclado mantem a letra em composicao e so entrega ao app na
     * confirmacao, muitas vezes junto com o espaco digitado em seguida
     * ("c "). Um caractere alfanumerico sozinho, ou seguido de um unico
     * espaco, e atalho de uma tecla; palavra confirma nao e.
     */
    fun shortcutCharFromCommitted(text: String): Char? {
        if (text.isEmpty() || text.length > 2) return null
        val first = text[0]
        if (shortcutVirtualKey(first) == null) return null
        if (text.length == 2 && text[1] != ' ') return null
        return first
    }

    /**
     * Converte pixels acumulados de rolagem em entalhes inteiros.
     *
     * Retorna os entalhes com sinal (positivo para baixo, negativo para
     * cima) limitados a [maxNotches] e o resto que ainda nao completou um
     * passo. O excesso alem do limite e descartado: guardar o resto cru
     * faria a rolagem continuar sozinha nos movimentos seguintes.
     */
    fun consumeScroll(
        accumulatedPx: Float,
        stepPx: Float = SCROLL_STEP_PX,
        maxNotches: Int = MAX_NOTCHES_PER_MOVE,
    ): Pair<Int, Float> {
        if (stepPx <= 0f) return 0 to accumulatedPx
        val rawNotches = (accumulatedPx / stepPx).toInt()
        val notches = rawNotches.coerceIn(-maxNotches, maxNotches)
        val remainder = accumulatedPx - rawNotches * stepPx
        return notches to remainder
    }

    /**
     * Posicao do cursor depois de uma troca de tamanho da area remota.
     *
     * Sem tamanho anterior (primeiro quadro), o cursor nasce no centro.
     * Com tamanho anterior, a proporcao e preservada e o ponto e limitado
     * as bordas da area nova.
     */
    /**
     * Escala de desenho do cursor vindo do servidor para ele ocupar a
     * altura visual alvo em qualquer densidade e qualquer tamanho original.
     */
    fun cursorScale(
        density: Float,
        bitmapHeightPx: Int,
        targetHeightDp: Float = CURSOR_TARGET_HEIGHT_DP,
    ): Float {
        if (density <= 0f || bitmapHeightPx <= 0) return 0f
        return targetHeightDp * density / bitmapHeightPx
    }

    /** Escala de desenho da seta padrao para a mesma altura visual alvo. */
    fun defaultCursorScale(density: Float, targetHeightDp: Float = CURSOR_TARGET_HEIGHT_DP): Float {
        if (density <= 0f) return 0f
        return density * targetHeightDp / DEFAULT_CURSOR_HEIGHT_DP
    }

    /** Zoom resultante de um passo de pinca, limitado ao intervalo valido. */
    fun pinchZoom(zoom: Float, distanceRatio: Float): Float {
        if (distanceRatio <= 0f) return zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
        return (zoom * distanceRatio).coerceIn(MIN_ZOOM, MAX_ZOOM)
    }

    /**
     * Deslocamento depois de mudar a escala mantendo fixo o ponto remoto
     * que esta sob a ancora (o ponto medio entre os dedos, na pinca).
     */
    fun zoomKeepingAnchor(
        offsetX: Float,
        offsetY: Float,
        anchorX: Float,
        anchorY: Float,
        oldScale: Float,
        newScale: Float,
    ): Pair<Float, Float> {
        if (oldScale <= 0f || newScale <= 0f) return offsetX to offsetY
        val ratio = newScale / oldScale
        return (anchorX - (anchorX - offsetX) * ratio) to (anchorY - (anchorY - offsetY) * ratio)
    }

    /**
     * Limita o deslocamento de um eixo: centraliza quando a dimensao
     * ampliada cabe na tela; quando excede, o deslocamento fica entre a
     * borda (zero) e a tela menos a dimensao.
     */
    fun clampPan(offset: Float, scaledSize: Float, viewSize: Float): Float {
        if (viewSize <= 0f) return offset
        if (scaledSize <= viewSize) return (viewSize - scaledSize) / 2f
        return offset.coerceIn(viewSize - scaledSize, 0f)
    }

    /**
     * Encaixa a bolinha do menu na borda maior mais proxima do centro dela.
     *
     * Retrato: bordas esquerda e direita, altura livre limitada entre os
     * insets. Paisagem: bordas superior e inferior, largura livre limitada
     * as laterais. Centro exatamente na metade escolhe a segunda borda.
     */
    fun snapBallToLongEdge(
        ballX: Float,
        ballY: Float,
        ballSize: Float,
        containerWidth: Float,
        containerHeight: Float,
        topInset: Float,
        bottomInset: Float,
    ): Pair<Float, Float> {
        if (ballSize <= 0f || containerWidth <= 0f || containerHeight <= 0f) {
            return ballX to ballY
        }
        return if (containerHeight >= containerWidth) {
            val snappedX = if (ballX + ballSize / 2f < containerWidth / 2f) {
                0f
            } else {
                (containerWidth - ballSize).coerceAtLeast(0f)
            }
            val maxY = (containerHeight - ballSize - bottomInset).coerceAtLeast(topInset)
            snappedX to ballY.coerceIn(topInset, maxY)
        } else {
            val snappedY = if (ballY + ballSize / 2f < containerHeight / 2f) {
                0f
            } else {
                (containerHeight - ballSize).coerceAtLeast(0f)
            }
            val maxX = (containerWidth - ballSize).coerceAtLeast(0f)
            ballX.coerceIn(0f, maxX) to snappedY
        }
    }

    /** Limita a magnitude da velocidade preservando a direcao. */
    fun clampVelocity(
        vx: Float,
        vy: Float,
        maxPxPerSec: Float = 4000f,
    ): Pair<Float, Float> {
        if (maxPxPerSec <= 0f) return 0f to 0f
        val magnitude = kotlin.math.hypot(vx, vy)
        if (magnitude <= maxPxPerSec || magnitude == 0f) return vx to vy
        val scale = maxPxPerSec / magnitude
        return (vx * scale) to (vy * scale)
    }

    /**
     * Verdadeiro quando o toque atual e o segundo voltar dentro da janela
     * aberta pelo primeiro. Zero marca nenhum primeiro toque pendente.
     */
    fun isSecondBack(
        firstBackAtMs: Long,
        nowMs: Long,
        windowMs: Long = 3000L,
    ): Boolean {
        if (firstBackAtMs <= 0L) return false
        val elapsed = nowMs - firstBackAtMs
        return elapsed in 0..windowMs
    }

    fun preservedCursor(
        oldX: Float,
        oldY: Float,
        oldWidth: Int,
        oldHeight: Int,
        newWidth: Int,
        newHeight: Int,
    ): Pair<Float, Float> {
        if (newWidth <= 0 || newHeight <= 0) return 0f to 0f
        if (oldWidth <= 0 || oldHeight <= 0) {
            return (newWidth / 2f) to (newHeight / 2f)
        }
        val x = (oldX * newWidth / oldWidth).coerceIn(0f, newWidth.toFloat())
        val y = (oldY * newHeight / oldHeight).coerceIn(0f, newHeight.toFloat())
        return x to y
    }
}
