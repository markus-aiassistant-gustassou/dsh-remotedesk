package io.github.markusai.dshremotedesk.ui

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

    fun touchpadDelta(viewDeltaPx: Float, scale: Float, sensitivity: Float = TOUCHPAD_SENSITIVITY): Float {
        if (scale <= 0f) return 0f
        return viewDeltaPx * sensitivity / scale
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
