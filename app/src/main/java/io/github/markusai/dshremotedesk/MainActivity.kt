package io.github.markusai.dshremotedesk

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import io.github.markusai.dshremotedesk.data.SharedPreferencesConnectionStore
import io.github.markusai.dshremotedesk.model.ConnectionProfile
import io.github.markusai.dshremotedesk.rdpbridge.FreeRdpSessionEngine
import io.github.markusai.dshremotedesk.rdpbridge.RemoteSessionEngine
import io.github.markusai.dshremotedesk.rdpbridge.UnavailableSessionEngine
import io.github.markusai.dshremotedesk.security.AndroidKeystorePasswordCipher
import io.github.markusai.dshremotedesk.security.PasswordCipher
import io.github.markusai.dshremotedesk.ui.ConnectionEditScreen
import io.github.markusai.dshremotedesk.ui.ConnectionsScreen
import io.github.markusai.dshremotedesk.ui.DshRemoteDeskTheme
import io.github.markusai.dshremotedesk.ui.SessionScreen

private sealed interface Screen {
    data object List : Screen

    data class Edit(val profile: ConnectionProfile?) : Screen

    data class Session(val profile: ConnectionProfile, val plaintextPassword: String) : Screen
}

class MainActivity : ComponentActivity() {
    private lateinit var passwordCipher: PasswordCipher
    private lateinit var store: SharedPreferencesConnectionStore
    private lateinit var engine: RemoteSessionEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        passwordCipher = AndroidKeystorePasswordCipher.create()
        store = SharedPreferencesConnectionStore(this, passwordCipher)
        engine = try {
            FreeRdpSessionEngine(this)
        } catch (e: LinkageError) {
            UnavailableSessionEngine()
        }
        setContent {
            DshRemoteDeskTheme {
                AppRoot(
                    loadProfiles = { store.loadAll() },
                    onSave = { profile, plainPassword -> store.save(profile, plainPassword) },
                    onDelete = { id -> store.delete(id) },
                    decryptPassword = { stored -> passwordCipher.decrypt(stored) },
                    engine = engine,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        applySystemBars()
    }

    private fun applySystemBars() {
        val dark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
}

@Composable
private fun AppRoot(
    loadProfiles: () -> List<ConnectionProfile>,
    onSave: (ConnectionProfile, String?) -> Boolean,
    onDelete: (String) -> Boolean,
    decryptPassword: (String) -> String?,
    engine: RemoteSessionEngine,
) {
    var profiles by remember { mutableStateOf(loadProfiles()) }
    var screen by remember { mutableStateOf<Screen>(Screen.List) }

    when (val current = screen) {
        Screen.List -> ConnectionsScreen(
            profiles = profiles,
            onAdd = { screen = Screen.Edit(null) },
            onEdit = { screen = Screen.Edit(it) },
            onDelete = { profile ->
                if (onDelete(profile.id)) {
                    profiles = profiles.filterNot { it.id == profile.id }
                }
            },
            onConnect = { profile ->
                val plain = decryptPassword(profile.passwordCiphertext).orEmpty()
                screen = Screen.Session(profile, plain)
            },
        )

        is Screen.Edit -> {
            BackHandler { screen = Screen.List }
            ConnectionEditScreen(
                initial = current.profile,
                onSave = { profile, plainPassword ->
                    val saved = onSave(profile, plainPassword)
                    if (saved) {
                        profiles = loadProfiles()
                        screen = Screen.List
                    }
                    saved
                },
                onCancel = { screen = Screen.List },
            )
        }

        is Screen.Session -> {
            BackHandler {
                engine.disconnect()
                screen = Screen.List
            }
            SessionScreen(
                profile = current.profile,
                plaintextPassword = current.plaintextPassword,
                engine = engine,
                onDisconnect = { screen = Screen.List },
            )
        }
    }
}
