package io.github.markusai.dshremotedesk

import io.github.markusai.dshremotedesk.rdpbridge.SessionRetryPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionRetryPolicyTest {
    @Test
    fun neverConnectedWithNoRetriesShouldAutoRetry() {
        assertTrue(SessionRetryPolicy.shouldAutoRetry(everConnected = false, retriesUsed = 0))
        assertEquals(1000L, SessionRetryPolicy.backoffMs(retriesUsed = 0))
    }

    @Test
    fun neverConnectedWithOneRetryShouldAutoRetryAgain() {
        assertTrue(SessionRetryPolicy.shouldAutoRetry(everConnected = false, retriesUsed = 1))
        assertEquals(2500L, SessionRetryPolicy.backoffMs(retriesUsed = 1))
    }

    @Test
    fun neverConnectedWithTwoRetriesShouldStop() {
        assertFalse(SessionRetryPolicy.shouldAutoRetry(everConnected = false, retriesUsed = 2))
    }

    @Test
    fun everConnectedShouldNeverAutoRetry() {
        assertFalse(SessionRetryPolicy.shouldAutoRetry(everConnected = true, retriesUsed = 0))
        assertFalse(SessionRetryPolicy.shouldAutoRetry(everConnected = true, retriesUsed = 1))
    }
}
