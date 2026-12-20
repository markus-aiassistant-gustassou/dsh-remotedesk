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
    val touchMode: TouchMode = TouchMode.POINTER,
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
        when (resolutionMode) {
            ResolutionMode.AUTO -> deviceWidth.coerceAtLeast(320) to deviceHeight.coerceAtLeast(240)
            ResolutionMode.FIXED_1080P -> 1920 to 1080
            ResolutionMode.FIXED_720P -> 1280 to 720
        }

    companion object {
        const val DEFAULT_PORT = 3389
        val PORT_RANGE = 1..65535
    }
}
