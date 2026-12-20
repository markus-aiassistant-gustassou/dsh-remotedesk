package io.github.markusai.dshremotedesk

import io.github.markusai.dshremotedesk.model.ResolutionMode
import io.github.markusai.dshremotedesk.model.SessionSizePolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionSizePolicyTest {
    @Test
    fun autoCapsPortraitPhoneBoxKeepingAspect() {
        val size = SessionSizePolicy.sizeFor(ResolutionMode.AUTO, 1080, 2400)

        assertEquals(864 to 1920, size)
        assertTrue(size.first.toLong() * size.second <= 1920L * 1080L)
    }

    @Test
    fun autoCapsLandscapeBoxKeepingAspect() {
        val size = SessionSizePolicy.sizeFor(ResolutionMode.AUTO, 2400, 1080)

        assertEquals(1920 to 864, size)
        assertTrue(size.first.toLong() * size.second <= 1920L * 1080L)
    }

    @Test
    fun autoCapsTotalPixelsOnHugeBox() {
        val size = SessionSizePolicy.sizeFor(ResolutionMode.AUTO, 4000, 3000)

        assertEquals(1662 to 1246, size)
        assertTrue(size.first.toLong() * size.second <= 1920L * 1080L)
    }

    @Test
    fun autoFallsBackWhenBoxIsUnknown() {
        assertEquals(1280 to 720, SessionSizePolicy.sizeFor(ResolutionMode.AUTO, 0, 0))
    }

    @Test
    fun fixedModesIgnoreBox() {
        assertEquals(1920 to 1080, SessionSizePolicy.sizeFor(ResolutionMode.FIXED_1080P, 800, 600))
        assertEquals(1280 to 720, SessionSizePolicy.sizeFor(ResolutionMode.FIXED_720P, 0, 0))
    }
}
