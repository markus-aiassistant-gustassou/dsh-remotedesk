package io.github.markusai.dshremotedesk

import io.github.markusai.dshremotedesk.data.migrateTouchModesOnce
import io.github.markusai.dshremotedesk.model.ConnectionProfile
import io.github.markusai.dshremotedesk.model.TouchMode
import io.github.markusai.dshremotedesk.ui.PointerMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PointerMathTest {
    @Test
    fun touchpadDeltaCompensatesSmallScale() {
        // Area remota de 1920px numa tela de ~960px: escala 0,5.
        // 10px de dedo com sensibilidade 1,5 viram 30px remotos,
        // para o cursor andar 15px na tela pelo mesmo 10px de dedo.
        assertEquals(30f, PointerMath.touchpadDelta(10f, scale = 0.5f), 0.001f)
    }

    @Test
    fun touchpadDeltaCompensatesLargeScale() {
        assertEquals(7.5f, PointerMath.touchpadDelta(10f, scale = 2f), 0.001f)
    }

    @Test
    fun touchpadDeltaWithZeroScaleIsZero() {
        assertEquals(0f, PointerMath.touchpadDelta(10f, scale = 0f), 0.001f)
    }

    @Test
    fun scrollStepEmitsOneNotchAndKeepsRemainder() {
        val (notches, remainder) = PointerMath.consumeScroll(72f)
        assertEquals(1, notches)
        assertEquals(0f, remainder, 0.001f)
    }

    @Test
    fun scrollStepKeepsPartialRemainder() {
        val (notches, remainder) = PointerMath.consumeScroll(200f)
        assertEquals(2, notches)
        assertEquals(56f, remainder, 0.001f)
    }

    @Test
    fun scrollStepIsSymmetricNegative() {
        val (notches, remainder) = PointerMath.consumeScroll(-200f)
        assertEquals(-2, notches)
        assertEquals(-56f, remainder, 0.001f)
    }

    @Test
    fun scrollStepCapsNotchesAndDiscardsExcess() {
        val (notches, remainder) = PointerMath.consumeScroll(1000f)
        assertEquals(3, notches)
        assertEquals(64f, remainder, 0.001f)
    }

    @Test
    fun preservedCursorScalesRatioOnResize() {
        val (x, y) = PointerMath.preservedCursor(
            oldX = 480f, oldY = 270f, oldWidth = 960, oldHeight = 540,
            newWidth = 1920, newHeight = 1080,
        )
        assertEquals(960f, x, 0.001f)
        assertEquals(540f, y, 0.001f)
    }

    @Test
    fun preservedCursorCentersOnFirstFrame() {
        val (x, y) = PointerMath.preservedCursor(
            oldX = 0f, oldY = 0f, oldWidth = 0, oldHeight = 0,
            newWidth = 1920, newHeight = 1080,
        )
        assertEquals(960f, x, 0.001f)
        assertEquals(540f, y, 0.001f)
    }

    @Test
    fun preservedCursorClampsToNewBounds() {
        val (x, y) = PointerMath.preservedCursor(
            oldX = 5000f, oldY = -50f, oldWidth = 960, oldHeight = 540,
            newWidth = 800, newHeight = 600,
        )
        assertEquals(800f, x, 0.001f)
        assertEquals(0f, y, 0.001f)
    }

    @Test
    fun cursorScaleTargetsFixedVisualHeight() {
        // Bitmap de 32px com densidade 2: altura visual alvo de 18dp = 36px.
        assertEquals(1.125f, PointerMath.cursorScale(density = 2f, bitmapHeightPx = 32), 0.001f)
        assertEquals(36f, PointerMath.cursorScale(2f, 32) * 32, 0.001f)
    }

    @Test
    fun cursorScaleWithZeroHeightIsZero() {
        assertEquals(0f, PointerMath.cursorScale(density = 2f, bitmapHeightPx = 0), 0.001f)
    }

    @Test
    fun defaultCursorScaleTargetsSameVisualHeight() {
        // O desenho padrao tem 20 unidades de altura; alvo de 18dp pede fator 0,9.
        assertEquals(1.8f, PointerMath.defaultCursorScale(density = 2f), 0.001f)
    }

    @Test
    fun zoomKeepingAnchorKeepsRemotePointUnderAnchor() {
        val (x, y) = PointerMath.zoomKeepingAnchor(
            offsetX = 0f, offsetY = 0f,
            anchorX = 540f, anchorY = 960f,
            oldScale = 0.5f, newScale = 1f,
        )
        assertEquals(-540f, x, 0.001f)
        assertEquals(-960f, y, 0.001f)
        // O ponto remoto sob a ancora e o mesmo antes e depois.
        assertEquals((540f - 0f) / 0.5f, (540f - x) / 1f, 0.001f)
        assertEquals((960f - 0f) / 0.5f, (960f - y) / 1f, 0.001f)
    }

    @Test
    fun pinchZoomClampsBetweenOneAndFour() {
        assertEquals(1f, PointerMath.pinchZoom(2f, 0.1f), 0.001f)
        assertEquals(4f, PointerMath.pinchZoom(2f, 3f), 0.001f)
        assertEquals(3f, PointerMath.pinchZoom(2f, 1.5f), 0.001f)
    }

    @Test
    fun clampPanCentersWhenImageFits() {
        assertEquals(100f, PointerMath.clampPan(999f, scaledSize = 800f, viewSize = 1000f), 0.001f)
    }

    @Test
    fun clampPanLimitsToEdgesWhenImageOverflows() {
        assertEquals(0f, PointerMath.clampPan(50f, scaledSize = 2000f, viewSize = 1000f), 0.001f)
        assertEquals(-1000f, PointerMath.clampPan(-1500f, scaledSize = 2000f, viewSize = 1000f), 0.001f)
        assertEquals(-500f, PointerMath.clampPan(-500f, scaledSize = 2000f, viewSize = 1000f), 0.001f)
    }

    @Test
    fun snapPortraitLeftEdgeKeepsHeight() {
        val (x, y) = PointerMath.snapBallToLongEdge(
            ballX = 400f, ballY = 500f, ballSize = 100f,
            containerWidth = 1000f, containerHeight = 2000f,
            topInset = 50f, bottomInset = 80f,
        )
        assertEquals(0f, x, 0.001f)
        assertEquals(500f, y, 0.001f)
    }

    @Test
    fun snapPortraitRightEdgeKeepsHeight() {
        val (x, y) = PointerMath.snapBallToLongEdge(
            ballX = 600f, ballY = 500f, ballSize = 100f,
            containerWidth = 1000f, containerHeight = 2000f,
            topInset = 50f, bottomInset = 80f,
        )
        assertEquals(900f, x, 0.001f)
        assertEquals(500f, y, 0.001f)
    }

    @Test
    fun snapPortraitClampsHeightBetweenInsets() {
        val (_, top) = PointerMath.snapBallToLongEdge(
            ballX = 400f, ballY = 10f, ballSize = 100f,
            containerWidth = 1000f, containerHeight = 2000f,
            topInset = 50f, bottomInset = 80f,
        )
        val (_, bottom) = PointerMath.snapBallToLongEdge(
            ballX = 400f, ballY = 1950f, ballSize = 100f,
            containerWidth = 1000f, containerHeight = 2000f,
            topInset = 50f, bottomInset = 80f,
        )
        assertEquals(50f, top, 0.001f)
        assertEquals(1820f, bottom, 0.001f)
    }

    @Test
    fun snapLandscapeTopEdgeKeepsWidth() {
        val (x, y) = PointerMath.snapBallToLongEdge(
            ballX = 500f, ballY = 100f, ballSize = 100f,
            containerWidth = 2000f, containerHeight = 1000f,
            topInset = 50f, bottomInset = 80f,
        )
        assertEquals(500f, x, 0.001f)
        assertEquals(0f, y, 0.001f)
    }

    @Test
    fun snapLandscapeBottomEdgeKeepsWidth() {
        val (x, y) = PointerMath.snapBallToLongEdge(
            ballX = 500f, ballY = 800f, ballSize = 100f,
            containerWidth = 2000f, containerHeight = 1000f,
            topInset = 50f, bottomInset = 80f,
        )
        assertEquals(500f, x, 0.001f)
        assertEquals(900f, y, 0.001f)
    }

    @Test
    fun snapLandscapeClampsWidthToContainer() {
        val (x, _) = PointerMath.snapBallToLongEdge(
            ballX = 1950f, ballY = 100f, ballSize = 100f,
            containerWidth = 2000f, containerHeight = 1000f,
            topInset = 50f, bottomInset = 80f,
        )
        assertEquals(1900f, x, 0.001f)
    }

    @Test
    fun snapExactCenterChoosesSecondEdge() {
        val (x, _) = PointerMath.snapBallToLongEdge(
            ballX = 450f, ballY = 500f, ballSize = 100f,
            containerWidth = 1000f, containerHeight = 2000f,
            topInset = 50f, bottomInset = 80f,
        )
        assertEquals(900f, x, 0.001f)
    }

    @Test
    fun clampVelocityKeepsSmallVelocityIntact() {
        val (vx, vy) = PointerMath.clampVelocity(100f, -50f)
        assertEquals(100f, vx, 0.001f)
        assertEquals(-50f, vy, 0.001f)
    }

    @Test
    fun clampVelocityScalesLargeVelocityPreservingDirection() {
        val (vx, vy) = PointerMath.clampVelocity(3000f, 4000f)
        assertEquals(2400f, vx, 0.001f)
        assertEquals(3200f, vy, 0.001f)
    }

    @Test
    fun clampVelocityKeepsZero() {
        val (vx, vy) = PointerMath.clampVelocity(0f, 0f)
        assertEquals(0f, vx, 0.001f)
        assertEquals(0f, vy, 0.001f)
    }

    @Test
    fun clampVelocityHonoursCustomMax() {
        val (vx, vy) = PointerMath.clampVelocity(1000f, 0f, maxPxPerSec = 500f)
        assertEquals(500f, vx, 0.001f)
        assertEquals(0f, vy, 0.001f)
    }

    @Test
    fun secondBackWithinWindowCounts() {
        assertTrue(PointerMath.isSecondBack(firstBackAtMs = 1000L, nowMs = 3000L))
    }

    @Test
    fun secondBackExactlyAtWindowEdgeCounts() {
        assertTrue(PointerMath.isSecondBack(firstBackAtMs = 1000L, nowMs = 4000L))
    }

    @Test
    fun secondBackAfterWindowDoesNotCount() {
        assertFalse(PointerMath.isSecondBack(firstBackAtMs = 1000L, nowMs = 4001L))
    }

    @Test
    fun secondBackWithoutFirstDoesNotCount() {
        assertFalse(PointerMath.isSecondBack(firstBackAtMs = 0L, nowMs = 1000L))
        assertFalse(PointerMath.isSecondBack(firstBackAtMs = 0L, nowMs = 60000L))
    }

    @Test
    fun migrationConvertsProfilesOnce() {
        val profiles = listOf(
            ConnectionProfile(id = "1", host = "a.local", username = "u", touchMode = TouchMode.POINTER),
            ConnectionProfile(id = "2", host = "b.local", username = "u", touchMode = TouchMode.TOUCHPAD),
        )
        val migrated = migrateTouchModesOnce(profiles, alreadyMigrated = false)
        assertEquals(listOf(TouchMode.TOUCHPAD, TouchMode.TOUCHPAD), migrated.map { it.touchMode })
    }

    @Test
    fun twoFingerStableDistanceMovingLocksScroll() {
        assertEquals(
            PointerMath.TwoFingerDecision.SCROLL,
            PointerMath.twoFingerDecision(
                current = PointerMath.TwoFingerDecision.UNDECIDED,
                startDistance = 100f, distance = 102f, midDx = 0f, midDy = 30f,
            ),
        )
    }

    @Test
    fun twoFingerDistanceChangeLocksPinch() {
        assertEquals(
            PointerMath.TwoFingerDecision.PINCH,
            PointerMath.twoFingerDecision(
                current = PointerMath.TwoFingerDecision.UNDECIDED,
                startDistance = 200f, distance = 270f, midDx = 3f, midDy = 0f,
            ),
        )
    }

    @Test
    fun twoFingerPinchWinsWhenBothThresholdsCrossTogether() {
        // Pinca assimetrica: o ponto medio anda junto com a abertura.
        assertEquals(
            PointerMath.TwoFingerDecision.PINCH,
            PointerMath.twoFingerDecision(
                current = PointerMath.TwoFingerDecision.UNDECIDED,
                startDistance = 100f, distance = 145f, midDx = 0f, midDy = 100f,
            ),
        )
    }

    @Test
    fun twoFingerLockedScrollIgnoresLaterDistanceDrift() {
        assertEquals(
            PointerMath.TwoFingerDecision.SCROLL,
            PointerMath.twoFingerDecision(
                current = PointerMath.TwoFingerDecision.SCROLL,
                startDistance = 100f, distance = 250f, midDx = 0f, midDy = 500f,
            ),
        )
    }

    @Test
    fun twoFingerLockedPinchIgnoresLaterMidpointMove() {
        assertEquals(
            PointerMath.TwoFingerDecision.PINCH,
            PointerMath.twoFingerDecision(
                current = PointerMath.TwoFingerDecision.PINCH,
                startDistance = 100f, distance = 101f, midDx = 400f, midDy = 400f,
            ),
        )
    }

    @Test
    fun twoFingerSmallMovementStaysUndecided() {
        assertEquals(
            PointerMath.TwoFingerDecision.UNDECIDED,
            PointerMath.twoFingerDecision(
                current = PointerMath.TwoFingerDecision.UNDECIDED,
                startDistance = 100f, distance = 105f, midDx = 10f, midDy = 5f,
            ),
        )
        assertEquals(
            PointerMath.TwoFingerDecision.UNDECIDED,
            PointerMath.twoFingerDecision(
                current = PointerMath.TwoFingerDecision.UNDECIDED,
                startDistance = 0f, distance = 0f, midDx = 0f, midDy = 0f,
            ),
        )
    }

    @Test
    fun twoFingerPinchThresholdUsesRelativeChangeForLargeDistance() {
        // 300px iniciais: 20% sao 60px, acima do minimo de 40px.
        assertEquals(
            PointerMath.TwoFingerDecision.PINCH,
            PointerMath.twoFingerDecision(
                current = PointerMath.TwoFingerDecision.UNDECIDED,
                startDistance = 300f, distance = 360f, midDx = 0f, midDy = 0f,
            ),
        )
        assertEquals(
            PointerMath.TwoFingerDecision.UNDECIDED,
            PointerMath.twoFingerDecision(
                current = PointerMath.TwoFingerDecision.UNDECIDED,
                startDistance = 300f, distance = 350f, midDx = 0f, midDy = 0f,
            ),
        )
    }

    @Test
    fun migrationRespectsUserChoiceAfterDone() {
        val profiles = listOf(
            ConnectionProfile(id = "1", host = "a.local", username = "u", touchMode = TouchMode.POINTER),
        )
        val migrated = migrateTouchModesOnce(profiles, alreadyMigrated = true)
        assertEquals(TouchMode.POINTER, migrated.single().touchMode)
    }

    @Test
    fun shortcutVirtualKeyMapsLettersAndDigits() {
        assertEquals(0x43, PointerMath.shortcutVirtualKey('c'))
        assertEquals(0x56, PointerMath.shortcutVirtualKey('V'))
        assertEquals(0x41, PointerMath.shortcutVirtualKey('a'))
        assertEquals(0x5A, PointerMath.shortcutVirtualKey('z'))
        assertEquals(0x30, PointerMath.shortcutVirtualKey('0'))
        assertEquals(0x39, PointerMath.shortcutVirtualKey('9'))
    }

    @Test
    fun shortcutVirtualKeyRejectsOtherCharacters() {
        assertEquals(null, PointerMath.shortcutVirtualKey('-'))
        assertEquals(null, PointerMath.shortcutVirtualKey(' '))
        assertEquals(null, PointerMath.shortcutVirtualKey('ç'))
        assertEquals(null, PointerMath.shortcutVirtualKey('\n'))
    }

    @Test
    fun shortcutCharFromCommittedAcceptsSingleCharWithOptionalSpace() {
        assertEquals('c', PointerMath.shortcutCharFromCommitted("c"))
        assertEquals('C', PointerMath.shortcutCharFromCommitted("C"))
        assertEquals('1', PointerMath.shortcutCharFromCommitted("1"))
        assertEquals('r', PointerMath.shortcutCharFromCommitted("r "))
    }

    @Test
    fun shortcutCharFromCommittedRejectsWordsAndOtherText() {
        assertEquals(null, PointerMath.shortcutCharFromCommitted("copy"))
        assertEquals(null, PointerMath.shortcutCharFromCommitted("cc"))
        assertEquals(null, PointerMath.shortcutCharFromCommitted("ç "))
        assertEquals(null, PointerMath.shortcutCharFromCommitted(" "))
        assertEquals(null, PointerMath.shortcutCharFromCommitted(""))
        assertEquals(null, PointerMath.shortcutCharFromCommitted("c  "))
    }
}
