package io.github.markusai.dshremotedesk

import io.github.markusai.dshremotedesk.rdpbridge.SessionRetryPolicy
import io.github.markusai.dshremotedesk.rdpbridge.SessionError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionRetryPolicyTest {
    @Test
    fun neverConnectedWithNoRetriesShouldAutoRetry() {
        assertTrue(
            SessionRetryPolicy.shouldAutoRetry(
                everConnected = false,
                retriesUsed = 0,
                error = SessionError.NETWORK_UNREACHABLE,
            ),
        )
        assertEquals(1000L, SessionRetryPolicy.backoffMs(retriesUsed = 0))
    }

    @Test
    fun neverConnectedWithOneRetryShouldAutoRetryAgain() {
        assertTrue(
            SessionRetryPolicy.shouldAutoRetry(
                everConnected = false,
                retriesUsed = 1,
                error = SessionError.NETWORK_UNREACHABLE,
            ),
        )
        assertEquals(2500L, SessionRetryPolicy.backoffMs(retriesUsed = 1))
    }

    @Test
    fun neverConnectedWithTwoRetriesShouldStop() {
        assertFalse(
            SessionRetryPolicy.shouldAutoRetry(
                everConnected = false,
                retriesUsed = 2,
                error = SessionError.NETWORK_UNREACHABLE,
            ),
        )
    }

    @Test
    fun everConnectedShouldNeverAutoRetry() {
        assertFalse(
            SessionRetryPolicy.shouldAutoRetry(
                everConnected = true,
                retriesUsed = 0,
                error = SessionError.NETWORK_UNREACHABLE,
            ),
        )
        assertFalse(
            SessionRetryPolicy.shouldAutoRetry(
                everConnected = true,
                retriesUsed = 1,
                error = SessionError.NETWORK_UNREACHABLE,
            ),
        )
    }

    @Test
    fun authFailureShouldNeverAutoRetry() {
        assertFalse(
            SessionRetryPolicy.shouldAutoRetry(
                everConnected = false,
                retriesUsed = 0,
                error = SessionError.AUTH_FAILED,
            ),
        )
    }

    @Test
    fun certificateRejectedShouldNeverAutoRetry() {
        assertFalse(
            SessionRetryPolicy.shouldAutoRetry(
                everConnected = false,
                retriesUsed = 0,
                error = SessionError.CERTIFICATE_REJECTED,
            ),
        )
    }

    @Test
    fun unknownOrMissingErrorShouldNeverAutoRetry() {
        assertFalse(
            SessionRetryPolicy.shouldAutoRetry(
                everConnected = false,
                retriesUsed = 0,
                error = SessionError.UNKNOWN,
            ),
        )
        assertFalse(
            SessionRetryPolicy.shouldAutoRetry(
                everConnected = false,
                retriesUsed = 0,
                error = null,
            ),
        )
    }

    @Test
    fun engineNotReadyShouldNeverAutoRetry() {
        assertFalse(
            SessionRetryPolicy.shouldAutoRetry(
                everConnected = false,
                retriesUsed = 0,
                error = SessionError.ENGINE_NOT_READY,
            ),
        )
    }
}
