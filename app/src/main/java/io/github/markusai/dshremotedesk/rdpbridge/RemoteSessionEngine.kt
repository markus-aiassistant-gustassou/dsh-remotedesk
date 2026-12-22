package io.github.markusai.dshremotedesk.rdpbridge

import android.graphics.Bitmap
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
    AUTH_FAILED,
    NETWORK_UNREACHABLE,
    CERTIFICATE_REJECTED,
}

data class SessionUiState(
    val status: SessionStatus = SessionStatus.ENGINE_NOT_READY,
    val error: SessionError? = null,
    val profileId: String? = null,
)

data class CertificatePrompt(
    val host: String,
    val port: Long,
    val commonName: String,
    val subject: String,
    val issuer: String,
    val fingerprint: String,
    val changed: Boolean = false,
    val oldFingerprint: String? = null,
)

data class RemoteCursor(
    val bitmap: Bitmap?,
    val hotX: Int = 0,
    val hotY: Int = 0,
    val visible: Boolean = true,
    val isDefault: Boolean = true,
)

enum class PointerAction {
    MOVE,
    LEFT_DOWN,
    LEFT_UP,
    RIGHT_DOWN,
    RIGHT_UP,
    MIDDLE_DOWN,
    MIDDLE_UP,
    SCROLL_UP,
    SCROLL_DOWN,
}

interface RemoteSessionEngine {
    val state: StateFlow<SessionUiState>

    val frameBitmap: StateFlow<Bitmap?>

    val frameVersion: StateFlow<Long>

    val certificatePrompt: StateFlow<CertificatePrompt?>

    fun connect(
        profile: ConnectionProfile,
        plaintextPassword: String,
        initialWidth: Int = 0,
        initialHeight: Int = 0,
    ): Boolean

    fun disconnect()

    fun attachBitmap(bitmap: Bitmap) {}

    fun detachBitmap() {}

    fun sendPointer(x: Int, y: Int, action: PointerAction) {}

    fun sendKey(keyCode: Int, down: Boolean) {}

    fun sendText(text: String) {}

    fun sendClipboardText(text: String) {}

    fun respondToCertificate(accepted: Boolean) {}

    fun resize(width: Int, height: Int) {}

    fun close()
}

class UnavailableSessionEngine : RemoteSessionEngine {
    private val mutableState = MutableStateFlow(SessionUiState())

    override val state: StateFlow<SessionUiState> = mutableState.asStateFlow()

    override val frameBitmap: StateFlow<Bitmap?> = MutableStateFlow(null)

    override val frameVersion: StateFlow<Long> = MutableStateFlow(0L)

    override val certificatePrompt: StateFlow<CertificatePrompt?> = MutableStateFlow(null)

    override fun connect(
        profile: ConnectionProfile,
        plaintextPassword: String,
        initialWidth: Int,
        initialHeight: Int,
    ): Boolean {
        mutableState.value = SessionUiState(
            status = SessionStatus.FAILED,
            error = SessionError.ENGINE_NOT_READY,
            profileId = profile.id,
        )
        return false
    }

    override fun disconnect() {
        mutableState.value = SessionUiState(status = SessionStatus.DISCONNECTED)
    }

    override fun close() {
        disconnect()
    }
}
