package io.github.markusai.dshremotedesk.rdpbridge

object SessionErrorClassifier {
    fun classifyFailure(certRejected: Boolean, tcpReachable: Boolean): SessionError = when {
        certRejected -> SessionError.CERTIFICATE_REJECTED
        tcpReachable -> SessionError.AUTH_FAILED
        else -> SessionError.NETWORK_UNREACHABLE
    }
}
