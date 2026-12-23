package io.github.markusai.dshremotedesk

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import io.github.markusai.dshremotedesk.data.AppSettings
import io.github.markusai.dshremotedesk.data.SharedPreferencesAppSettingsStore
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
import io.github.markusai.dshremotedesk.ui.SettingsScreen

private sealed interface Screen {
    data object List : Screen

    data class Edit(val profile: ConnectionProfile?) : Screen

    data object Settings : Screen

    data class Session(val profile: ConnectionProfile, val plaintextPassword: String) : Screen
}

class MainActivity : ComponentActivity() {
    private lateinit var passwordCipher: PasswordCipher
    private lateinit var store: SharedPreferencesConnectionStore
    private lateinit var settingsStore: SharedPreferencesAppSettingsStore
    private lateinit var engine: RemoteSessionEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        passwordCipher = AndroidKeystorePasswordCipher.create()
        store = SharedPreferencesConnectionStore(this, passwordCipher)
        settingsStore = SharedPreferencesAppSettingsStore(this)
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
                    initialSettings = settingsStore.load(),
                    onSaveSettings = { saved -> settingsStore.save(saved) },
                    engine = engine,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        applySystemBars()
    }

    override fun onDestroy() {
        if (isFinishing && ::engine.isInitialized) {
            engine.close()
        }
        super.onDestroy()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // uiMode esta no configChanges do Manifest: sem sair do app, os
        // icones da barra do sistema nao se atualizavam ao alternar tema.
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
    initialSettings: AppSettings,
    onSaveSettings: (AppSettings) -> Boolean,
    engine: RemoteSessionEngine,
) {
    var profiles by remember { mutableStateOf(loadProfiles()) }
    var appSettings by remember { mutableStateOf(initialSettings) }
    var screen by remember { mutableStateOf<Screen>(Screen.List) }
    var unreadableProfile by remember { mutableStateOf<ConnectionProfile?>(null) }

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
                val plain = decryptPassword(profile.passwordCiphertext)
                if (profile.passwordCiphertext.isNotEmpty() && plain == null) {
                    unreadableProfile = profile
                } else {
                    screen = Screen.Session(profile, plain.orEmpty())
                }
            },
            onOpenSettings = { screen = Screen.Settings },
        )

        is Screen.Edit -> {
            BackHandler { screen = Screen.List }
            ConnectionEditScreen(
                initial = current.profile,
                defaultTouchMode = appSettings.defaultTouchMode,
                defaultResolution = appSettings.defaultResolution,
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

        Screen.Settings -> {
            BackHandler { screen = Screen.List }
            SettingsScreen(
                initial = appSettings,
                onSave = { saved ->
                    val ok = onSaveSettings(saved)
                    if (ok) appSettings = saved
                    ok
                },
                onBack = { screen = Screen.List },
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
                keepScreenOn = appSettings.keepScreenOn,
                autoKeyboard = appSettings.autoKeyboard,
                twoFingerScrollEnabled = appSettings.twoFingerScrollEnabled,
                onTwoFingerScrollChange = { enabled ->
                    val saved = appSettings.copy(twoFingerScrollEnabled = enabled)
                    if (onSaveSettings(saved)) {
                        appSettings = saved
                    }
                },
                useAvc420 = appSettings.useAvc420,
                onUseAvc420Change = { enabled ->
                    val saved = appSettings.copy(useAvc420 = enabled)
                    if (onSaveSettings(saved)) {
                        appSettings = saved
                    }
                },
            )
        }
    }

    unreadableProfile?.let { profile ->
        AlertDialog(
            onDismissRequest = { unreadableProfile = null },
            title = { Text(stringResource(R.string.password_unreadable_title)) },
            text = { Text(stringResource(R.string.password_unreadable_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        unreadableProfile = null
                        screen = Screen.Edit(profile)
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.edit_connection))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { unreadableProfile = null },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}
