package io.github.markusai.dshremotedesk.data

import android.content.Context
import io.github.markusai.dshremotedesk.model.ResolutionMode
import io.github.markusai.dshremotedesk.model.TouchMode

data class AppSettings(
    val keepScreenOn: Boolean = true,
    val autoKeyboard: Boolean = false,
    val defaultTouchMode: TouchMode = TouchMode.TOUCHPAD,
    val defaultResolution: ResolutionMode = ResolutionMode.AUTO,
    val twoFingerScrollEnabled: Boolean = true,
    val useAvc420: Boolean = false,
) {
    companion object {
        fun fromStored(
            keepScreenOn: Boolean?,
            autoKeyboard: Boolean?,
            touchModeName: String?,
            resolutionModeName: String?,
            twoFingerScrollEnabled: Boolean? = null,
            useAvc420: Boolean? = null,
        ): AppSettings = AppSettings(
            keepScreenOn = keepScreenOn ?: true,
            autoKeyboard = autoKeyboard ?: false,
            defaultTouchMode = touchModeName?.let {
                runCatching { TouchMode.valueOf(it) }.getOrNull()
            } ?: TouchMode.TOUCHPAD,
            defaultResolution = resolutionModeName?.let {
                runCatching { ResolutionMode.valueOf(it) }.getOrNull()
            } ?: ResolutionMode.AUTO,
            twoFingerScrollEnabled = twoFingerScrollEnabled ?: true,
            useAvc420 = useAvc420 ?: false,
        )
    }
}

interface AppSettingsStore {
    fun load(): AppSettings

    fun save(settings: AppSettings): Boolean
}

class SharedPreferencesAppSettingsStore(context: Context) : AppSettingsStore {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun load(): AppSettings = AppSettings.fromStored(
        keepScreenOn = if (preferences.contains(KEY_KEEP_SCREEN_ON)) {
            preferences.getBoolean(KEY_KEEP_SCREEN_ON, true)
        } else {
            null
        },
        autoKeyboard = if (preferences.contains(KEY_AUTO_KEYBOARD)) {
            preferences.getBoolean(KEY_AUTO_KEYBOARD, false)
        } else {
            null
        },
        touchModeName = preferences.getString(KEY_TOUCH_MODE, null),
        resolutionModeName = preferences.getString(KEY_RESOLUTION, null),
        twoFingerScrollEnabled = if (preferences.contains(KEY_TWO_FINGER_SCROLL)) {
            preferences.getBoolean(KEY_TWO_FINGER_SCROLL, true)
        } else {
            null
        },
        useAvc420 = if (preferences.contains(KEY_USE_AVC420)) {
            preferences.getBoolean(KEY_USE_AVC420, false)
        } else {
            null
        },
    )

    override fun save(settings: AppSettings): Boolean {
        preferences.edit()
            .putBoolean(KEY_KEEP_SCREEN_ON, settings.keepScreenOn)
            .putBoolean(KEY_AUTO_KEYBOARD, settings.autoKeyboard)
            .putString(KEY_TOUCH_MODE, settings.defaultTouchMode.name)
            .putString(KEY_RESOLUTION, settings.defaultResolution.name)
            .putBoolean(KEY_TWO_FINGER_SCROLL, settings.twoFingerScrollEnabled)
            .putBoolean(KEY_USE_AVC420, settings.useAvc420)
            .apply()
        return true
    }

    private companion object {
        const val PREFERENCES_NAME = "settings"
        const val KEY_KEEP_SCREEN_ON = "keep_screen_on_v1"
        const val KEY_AUTO_KEYBOARD = "auto_keyboard_v1"
        const val KEY_TOUCH_MODE = "default_touch_mode_v1"
        const val KEY_RESOLUTION = "default_resolution_v1"
        const val KEY_TWO_FINGER_SCROLL = "two_finger_scroll_v1"
        const val KEY_USE_AVC420 = "use_avc420_v1"
    }
}
