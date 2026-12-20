package io.github.markusai.dshremotedesk

import io.github.markusai.dshremotedesk.model.ConnectionProfile
import io.github.markusai.dshremotedesk.model.ResolutionMode
import io.github.markusai.dshremotedesk.model.ValidationError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectionProfileTest {
    @Test
    fun validProfileHasNoErrors() {
        val profile = ConnectionProfile(
            id = "1",
            host = "pc.local",
            port = 3389,
            username = "usuario",
            passwordCiphertext = "ciphertext",
        )

        assertTrue(profile.validate(passwordProvided = false).isEmpty())
    }

    @Test
    fun blankFieldsReportEachError() {
        val profile = ConnectionProfile(id = "1", host = " ", port = 0, username = "")

        assertEquals(
            listOf(
                ValidationError.HOST_REQUIRED,
                ValidationError.PORT_INVALID,
                ValidationError.USERNAME_REQUIRED,
                ValidationError.PASSWORD_REQUIRED,
            ),
            profile.validate(passwordProvided = false),
        )
    }

    @Test
    fun providedPasswordSatisfiesPasswordRule() {
        val profile = ConnectionProfile(id = "1", host = "pc.local", username = "usuario")

        assertTrue(profile.validate(passwordProvided = true).isEmpty())
    }

    @Test
    fun displayNameFallsBackToHost() {
        val profile = ConnectionProfile(
            id = "1",
            host = "pc.local",
            username = "usuario",
            passwordCiphertext = "ciphertext",
        )

        assertEquals("pc.local", profile.displayName)
    }

    @Test
    fun targetSizeHonorsResolutionMode() {
        val auto = ConnectionProfile(
            id = "1",
            host = "pc.local",
            username = "usuario",
            passwordCiphertext = "ciphertext",
        )
        val fixed = auto.copy(resolutionMode = ResolutionMode.FIXED_720P)

        assertEquals(2400 to 1080, auto.targetSize(2400, 1080))
        assertEquals(1280 to 720, fixed.targetSize(2400, 1080))
        assertEquals(320 to 240, auto.targetSize(10, 10))
    }
}
