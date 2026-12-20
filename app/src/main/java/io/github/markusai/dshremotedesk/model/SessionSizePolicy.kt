package io.github.markusai.dshremotedesk.model

import kotlin.math.sqrt

object SessionSizePolicy {
    const val MAX_LONG_EDGE = 1920
    const val MAX_PIXELS = 1920 * 1080
    const val MIN_WIDTH = 320
    const val MIN_HEIGHT = 240

    private val FALLBACK = 1280 to 720

    fun sizeFor(mode: ResolutionMode, boxWidth: Int, boxHeight: Int): Pair<Int, Int> =
        when (mode) {
            ResolutionMode.FIXED_1080P -> 1920 to 1080
            ResolutionMode.FIXED_720P -> 1280 to 720
            ResolutionMode.AUTO -> autoSize(boxWidth, boxHeight)
        }

    private fun autoSize(boxWidth: Int, boxHeight: Int): Pair<Int, Int> {
        if (boxWidth <= 0 || boxHeight <= 0) return FALLBACK
        val pixels = boxWidth.toDouble() * boxHeight.toDouble()
        val scale = minOf(
            1.0,
            MAX_LONG_EDGE / maxOf(boxWidth, boxHeight).toDouble(),
            sqrt(MAX_PIXELS / pixels),
        )
        val width = ((boxWidth * scale).toInt() / 2 * 2).coerceAtLeast(MIN_WIDTH)
        val height = ((boxHeight * scale).toInt() / 2 * 2).coerceAtLeast(MIN_HEIGHT)
        return width to height
    }
}
