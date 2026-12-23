package io.github.markusai.dshremotedesk.data

import android.content.Context
import io.github.markusai.dshremotedesk.model.ConnectionProfile
import io.github.markusai.dshremotedesk.model.ResolutionMode
import io.github.markusai.dshremotedesk.model.TouchMode
import io.github.markusai.dshremotedesk.security.PasswordCipher
import org.json.JSONArray
import org.json.JSONObject

/**
 * Migracao unica do padrao de mouse: perfis salvos antes dela nascem no
 * modo touchpad. Quem ja passou por ela mantem a escolha gravada, inclusive
 * se voltar para o modo ponteiro na tela de editar.
 */
fun migrateTouchModesOnce(
    profiles: List<ConnectionProfile>,
    alreadyMigrated: Boolean,
): List<ConnectionProfile> {
    if (alreadyMigrated) return profiles
    return profiles.map { it.copy(touchMode = TouchMode.TOUCHPAD) }
}

interface ConnectionStore {
    fun loadAll(): List<ConnectionProfile>

    fun save(profile: ConnectionProfile, plaintextPassword: String?): Boolean

    fun delete(id: String): Boolean
}

class SharedPreferencesConnectionStore(
    context: Context,
    private val passwordCipher: PasswordCipher,
) : ConnectionStore {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    @Synchronized
    override fun loadAll(): List<ConnectionProfile> {
        val raw = preferences.getString(KEY_PROFILES, null) ?: return emptyList()
        val stored = try {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    array.optJSONObject(index)?.let { item -> add(item.toProfile()) }
                }
            }
        } catch (e: Exception) {
            emptyList()
        }
        val migrated = preferences.getBoolean(KEY_TOUCH_MODE_MIGRATED_V2, false)
        if (migrated) return stored
        val converted = migrateTouchModesOnce(stored, alreadyMigrated = false)
        // Persiste convertido e marca a migracao para nunca mais mexer na escolha.
        writeAll(converted)
        preferences.edit().putBoolean(KEY_TOUCH_MODE_MIGRATED_V2, true).apply()
        return converted
    }

    @Synchronized
    override fun save(profile: ConnectionProfile, plaintextPassword: String?): Boolean {
        val current = loadAll().toMutableList()
        val existing = current.firstOrNull { it.id == profile.id }
        val ciphertext = try {
            when {
                !plaintextPassword.isNullOrEmpty() -> passwordCipher.encrypt(plaintextPassword)
                existing != null -> existing.passwordCiphertext
                else -> profile.passwordCiphertext
            }
        } catch (e: Exception) {
            return false
        }
        val toStore = profile.copy(passwordCiphertext = ciphertext)
        val position = current.indexOfFirst { it.id == profile.id }
        if (position >= 0) {
            current[position] = toStore
        } else {
            current += toStore
        }
        return writeAll(current)
    }

    @Synchronized
    override fun delete(id: String): Boolean {
        return writeAll(loadAll().filterNot { it.id == id })
    }

    private fun writeAll(profiles: List<ConnectionProfile>): Boolean {
        val array = JSONArray()
        profiles.forEach { array.put(it.toJson()) }
        preferences.edit().putString(KEY_PROFILES, array.toString()).apply()
        return true
    }

    private fun ConnectionProfile.toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("friendlyName", friendlyName)
        put("host", host)
        put("port", port)
        put("username", username)
        put("domain", domain)
        put("passwordCiphertext", passwordCiphertext)
        put("clipboardEnabled", clipboardEnabled)
        put("soundEnabled", soundEnabled)
        put("microphoneEnabled", microphoneEnabled)
        put("touchMode", touchMode.name)
        put("resolutionMode", resolutionMode.name)
    }

    private fun JSONObject.toProfile(): ConnectionProfile = ConnectionProfile(
        id = optString("id"),
        friendlyName = optString("friendlyName"),
        host = optString("host"),
        port = optInt("port", ConnectionProfile.DEFAULT_PORT),
        username = optString("username"),
        domain = optString("domain"),
        passwordCiphertext = optString("passwordCiphertext"),
        clipboardEnabled = optBoolean("clipboardEnabled", true),
        soundEnabled = optBoolean("soundEnabled", false),
        microphoneEnabled = optBoolean("microphoneEnabled", false),
        touchMode = runCatching { TouchMode.valueOf(optString("touchMode")) }
            .getOrDefault(TouchMode.TOUCHPAD),
        resolutionMode = runCatching { ResolutionMode.valueOf(optString("resolutionMode")) }
            .getOrDefault(ResolutionMode.AUTO),
    )

    private companion object {
        const val PREFERENCES_NAME = "connections"
        const val KEY_PROFILES = "profiles_json_v1"
        const val KEY_TOUCH_MODE_MIGRATED_V2 = "touch_mode_migrated_v2"
    }
}
