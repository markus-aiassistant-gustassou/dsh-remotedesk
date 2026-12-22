package io.github.markusai.dshremotedesk.model

enum class TouchMode {
    POINTER,
    TOUCHPAD,
}

enum class ResolutionMode {
    AUTO,
    FIXED_1080P,
    FIXED_720P,
}

enum class ValidationError {
    HOST_REQUIRED,
    PORT_INVALID,
    USERNAME_REQUIRED,
    PASSWORD_REQUIRED,
}

data class ConnectionProfile(
    val id: String,
    val friendlyName: String = "",
    val host: String,
    val port: Int = DEFAULT_PORT,
    val username: String,
    val domain: String = "",
    val passwordCiphertext: String = "",
    val clipboardEnabled: Boolean = true,
    val soundEnabled: Boolean = false,
    val microphoneEnabled: Boolean = false,
    val touchMode: TouchMode = TouchMode.TOUCHPAD,
    val resolutionMode: ResolutionMode = ResolutionMode.AUTO,
) {
    val displayName: String
        get() = friendlyName.ifBlank { host }

    fun validate(passwordProvided: Boolean): List<ValidationError> {
        val errors = mutableListOf<ValidationError>()
        if (host.isBlank()) errors += ValidationError.HOST_REQUIRED
        if (port !in PORT_RANGE) errors += ValidationError.PORT_INVALID
        if (username.isBlank()) errors += ValidationError.USERNAME_REQUIRED
        if (!passwordProvided && passwordCiphertext.isBlank()) {
            errors += ValidationError.PASSWORD_REQUIRED
        }
        return errors
    }

    fun targetSize(deviceWidth: Int, deviceHeight: Int): Pair<Int, Int> =
        SessionSizePolicy.sizeFor(resolutionMode, deviceWidth, deviceHeight)

    companion object {
        const val DEFAULT_PORT = 3389
        val PORT_RANGE = 1..65535
    }
}
