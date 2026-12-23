package io.github.markusai.dshremotedesk

import io.github.markusai.dshremotedesk.data.AppSettings
import io.github.markusai.dshremotedesk.model.ConnectionProfile
import io.github.markusai.dshremotedesk.model.ResolutionMode
import io.github.markusai.dshremotedesk.model.TouchMode
import io.github.markusai.dshremotedesk.rdpbridge.SessionError
import io.github.markusai.dshremotedesk.rdpbridge.SessionErrorClassifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EnhancementsTest {
    @Test
    fun certificateRejectionClassifiesRejected() {
        assertEquals(
            SessionError.CERTIFICATE_REJECTED,
            SessionErrorClassifier.classifyFailure(certRejected = true, tcpReachable = true),
        )
        assertEquals(
            SessionError.CERTIFICATE_REJECTED,
            SessionErrorClassifier.classifyFailure(certRejected = true, tcpReachable = false),
        )
    }

    @Test
    fun reachableFailureClassifiesAuthOrServerRefusal() {
        assertEquals(
            SessionError.AUTH_FAILED,
            SessionErrorClassifier.classifyFailure(certRejected = false, tcpReachable = true),
        )
    }

    @Test
    fun unreachableFailureClassifiesNetwork() {
        assertEquals(
            SessionError.NETWORK_UNREACHABLE,
            SessionErrorClassifier.classifyFailure(certRejected = false, tcpReachable = false),
        )
    }

    @Test
    fun appSettingsDefaultsAreSafe() {
        val settings = AppSettings()

        assertTrue(settings.keepScreenOn)
        assertFalse(settings.autoKeyboard)
        assertEquals(TouchMode.TOUCHPAD, settings.defaultTouchMode)
        assertEquals(ResolutionMode.AUTO, settings.defaultResolution)
        assertTrue(settings.twoFingerScrollEnabled)
        assertFalse(settings.useAvc420)
    }

    @Test
    fun appSettingsFromStoredToleratesInvalidValues() {
        val settings = AppSettings.fromStored(
            keepScreenOn = false,
            autoKeyboard = true,
            touchModeName = "TOUCHPAD",
            resolutionModeName = "not-a-mode",
            twoFingerScrollEnabled = false,
            useAvc420 = true,
        )

        assertFalse(settings.keepScreenOn)
        assertTrue(settings.autoKeyboard)
        assertEquals(TouchMode.TOUCHPAD, settings.defaultTouchMode)
        assertEquals(ResolutionMode.AUTO, settings.defaultResolution)
        assertFalse(settings.twoFingerScrollEnabled)
        assertTrue(settings.useAvc420)
    }

    @Test
    fun appSettingsFromStoredDefaultsTouchpadWhenAbsentOrInvalid() {
        val settings = AppSettings.fromStored(
            keepScreenOn = null,
            autoKeyboard = null,
            touchModeName = "not-a-mode",
            resolutionModeName = null,
            twoFingerScrollEnabled = null,
            useAvc420 = null,
        )

        assertEquals(TouchMode.TOUCHPAD, settings.defaultTouchMode)
        assertEquals(ResolutionMode.AUTO, settings.defaultResolution)
        assertTrue(settings.twoFingerScrollEnabled)
        assertFalse(settings.useAvc420)
    }

    @Test
    fun profileDefaultTouchModeIsTouchpad() {
        val profile = ConnectionProfile(id = "1", host = "pc.local", username = "usuario")

        assertEquals(TouchMode.TOUCHPAD, profile.touchMode)
    }

    @Test
    fun profileAudioRedirectDefaultsStayOff() {
        val profile = ConnectionProfile(id = "1", host = "pc.local", username = "usuario")

        assertFalse(profile.soundEnabled)
        assertFalse(profile.microphoneEnabled)
    }
}
