package io.github.markusai.dshremotedesk

import io.github.markusai.dshremotedesk.data.migrateTouchModesOnce
import io.github.markusai.dshremotedesk.model.ConnectionProfile
import io.github.markusai.dshremotedesk.model.TouchMode
import io.github.markusai.dshremotedesk.ui.PointerMath
import org.junit.Assert.assertEquals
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
    fun migrationConvertsProfilesOnce() {
        val profiles = listOf(
            ConnectionProfile(id = "1", host = "a.local", username = "u", touchMode = TouchMode.POINTER),
            ConnectionProfile(id = "2", host = "b.local", username = "u", touchMode = TouchMode.TOUCHPAD),
        )
        val migrated = migrateTouchModesOnce(profiles, alreadyMigrated = false)
        assertEquals(listOf(TouchMode.TOUCHPAD, TouchMode.TOUCHPAD), migrated.map { it.touchMode })
    }

    @Test
    fun migrationRespectsUserChoiceAfterDone() {
        val profiles = listOf(
            ConnectionProfile(id = "1", host = "a.local", username = "u", touchMode = TouchMode.POINTER),
        )
        val migrated = migrateTouchModesOnce(profiles, alreadyMigrated = true)
        assertEquals(TouchMode.POINTER, migrated.single().touchMode)
    }
}
