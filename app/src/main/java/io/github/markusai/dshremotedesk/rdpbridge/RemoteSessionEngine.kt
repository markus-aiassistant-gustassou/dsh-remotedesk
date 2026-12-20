package io.github.markusai.dshremotedesk.rdpbridge

import io.github.markusai.dshremotedesk.model.ConnectionProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SessionStatus {
    ENGINE_NOT_READY,
    CONNECTING,
    CONNECTED,
    DISCONNECTED,
    FAILED,
}

enum class SessionError {
    ENGINE_NOT_READY,
    UNKNOWN,
}

data class SessionUiState(
    val status: SessionStatus = SessionStatus.ENGINE_NOT_READY,
    val error: SessionError? = null,
    val profileId: String? = null,
)

interface RemoteSessionEngine {
    val state: StateFlow<SessionUiState>

    fun connect(profile: ConnectionProfile, plaintextPassword: String)

    fun disconnect()

    fun close()
}

class UnavailableSessionEngine : RemoteSessionEngine {
    private val mutableState = MutableStateFlow(SessionUiState())

    override val state: StateFlow<SessionUiState> = mutableState.asStateFlow()

    override fun connect(profile: ConnectionProfile, plaintextPassword: String) {
        mutableState.value = SessionUiState(
            status = SessionStatus.FAILED,
            error = SessionError.ENGINE_NOT_READY,
            profileId = profile.id,
        )
    }

    override fun disconnect() {
        mutableState.value = SessionUiState(status = SessionStatus.DISCONNECTED)
    }

    override fun close() {
        disconnect()
    }
}
