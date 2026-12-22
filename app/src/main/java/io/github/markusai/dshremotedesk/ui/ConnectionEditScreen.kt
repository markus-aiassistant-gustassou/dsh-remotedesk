package io.github.markusai.dshremotedesk.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.github.markusai.dshremotedesk.R
import io.github.markusai.dshremotedesk.model.ConnectionProfile
import io.github.markusai.dshremotedesk.model.ResolutionMode
import io.github.markusai.dshremotedesk.model.TouchMode
import io.github.markusai.dshremotedesk.model.ValidationError
import androidx.core.content.ContextCompat
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectionEditScreen(
    initial: ConnectionProfile?,
    onSave: (profile: ConnectionProfile, plaintextPassword: String?) -> Boolean,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    defaultTouchMode: TouchMode = TouchMode.TOUCHPAD,
    defaultResolution: ResolutionMode = ResolutionMode.AUTO,
) {
    var draftId by rememberSaveable(initial?.id) {
        mutableStateOf(initial?.id ?: UUID.randomUUID().toString())
    }
    var friendlyName by rememberSaveable(draftId) { mutableStateOf(initial?.friendlyName.orEmpty()) }
    var host by rememberSaveable(draftId) { mutableStateOf(initial?.host.orEmpty()) }
    var port by rememberSaveable(draftId) {
        mutableStateOf((initial?.port ?: ConnectionProfile.DEFAULT_PORT).toString())
    }
    var username by rememberSaveable(draftId) { mutableStateOf(initial?.username.orEmpty()) }
    var domain by rememberSaveable(draftId) { mutableStateOf(initial?.domain.orEmpty()) }
    var password by remember(draftId) { mutableStateOf("") }
    var passwordVisible by remember(draftId) { mutableStateOf(false) }
    var clipboardEnabled by rememberSaveable(draftId) {
        mutableStateOf(initial?.clipboardEnabled ?: true)
    }
    var soundEnabled by rememberSaveable(draftId) {
        mutableStateOf(initial?.soundEnabled ?: false)
    }
    var microphoneEnabled by rememberSaveable(draftId) {
        mutableStateOf(initial?.microphoneEnabled ?: false)
    }
    var microphoneDenied by rememberSaveable(draftId) { mutableStateOf(false) }
    val context = LocalContext.current
    val microphoneLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            microphoneEnabled = true
            microphoneDenied = false
        } else {
            microphoneEnabled = false
            microphoneDenied = true
        }
    }
    fun onMicrophoneChecked(enabled: Boolean) {
        if (!enabled) {
            microphoneEnabled = false
            microphoneDenied = false
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            microphoneEnabled = true
            microphoneDenied = false
        } else {
            microphoneLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    var touchModeName by rememberSaveable(draftId) {
        mutableStateOf((initial?.touchMode ?: defaultTouchMode).name)
    }
    var resolutionModeName by rememberSaveable(draftId) {
        mutableStateOf((initial?.resolutionMode ?: defaultResolution).name)
    }
    val touchMode = TouchMode.valueOf(touchModeName)
    val resolutionMode = ResolutionMode.valueOf(resolutionModeName)
    var attempted by rememberSaveable(draftId) { mutableStateOf(false) }
    var saveFailed by rememberSaveable(draftId) { mutableStateOf(false) }
    val scrollState = rememberSaveable(draftId, saver = ScrollState.Saver) { ScrollState(0) }

    fun buildProfile(): ConnectionProfile = ConnectionProfile(
        id = draftId,
        friendlyName = friendlyName.trim(),
        host = host.trim(),
        port = port.toIntOrNull() ?: -1,
        username = username.trim(),
        domain = domain.trim(),
        passwordCiphertext = initial?.passwordCiphertext.orEmpty(),
        clipboardEnabled = clipboardEnabled,
        soundEnabled = soundEnabled,
        microphoneEnabled = microphoneEnabled,
        touchMode = touchMode,
        resolutionMode = resolutionMode,
    )

    val errors = if (attempted) {
        buildProfile().validate(passwordProvided = password.isNotEmpty())
    } else {
        emptyList()
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (initial == null) R.string.add_connection else R.string.edit_connection,
                        ),
                    )
                },
                actions = {
                    TextButton(onClick = onCancel, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.cancel))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 2.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(16.dp),
                ) {
                    if (saveFailed) {
                        Text(
                            text = stringResource(R.string.error_save_failed),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(bottom = 12.dp),
                        )
                    }
                    Button(
                        onClick = {
                            attempted = true
                            val draft = buildProfile()
                            val found = draft.validate(passwordProvided = password.isNotEmpty())
                            if (found.isEmpty()) {
                                val plain = password.ifEmpty { null }
                                saveFailed = !onSave(draft, plain)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                    ) {
                        Text(stringResource(R.string.save_connection))
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SectionCard(R.string.section_server) {
                LabeledField(
                    label = R.string.label_friendly_name,
                    value = friendlyName,
                    onValueChange = { friendlyName = it },
                )
                LabeledField(
                    label = R.string.label_host,
                    value = host,
                    onValueChange = { host = it },
                    error = errorText(ValidationError.HOST_REQUIRED, errors),
                )
                LabeledField(
                    label = R.string.label_port,
                    value = port,
                    onValueChange = { port = it },
                    keyboardType = KeyboardType.Number,
                    error = errorText(ValidationError.PORT_INVALID, errors),
                )
            }

            SectionCard(R.string.section_access) {
                LabeledField(
                    label = R.string.label_username,
                    value = username,
                    onValueChange = { username = it },
                    error = errorText(ValidationError.USERNAME_REQUIRED, errors),
                )
                LabeledField(
                    label = R.string.label_domain_optional,
                    value = domain,
                    onValueChange = { domain = it },
                )
                LabeledField(
                    label = R.string.label_password,
                    value = password,
                    onValueChange = { password = it },
                    keyboardType = KeyboardType.Password,
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    helper = if (initial != null) stringResource(R.string.label_password_keep) else null,
                    error = errorText(ValidationError.PASSWORD_REQUIRED, errors),
                    trailingIcon = {
                        TextButton(
                            onClick = { passwordVisible = !passwordVisible },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(
                                stringResource(
                                    if (passwordVisible) R.string.hide_password else R.string.show_password,
                                ),
                            )
                        }
                    },
                )
            }

            SectionCard(R.string.section_session) {
                FieldDropdown(
                    label = stringResource(R.string.touch_mode_label),
                    currentLabel = touchModeLabel(touchMode),
                    options = TouchMode.entries,
                    optionLabel = { touchModeLabel(it) },
                    onSelect = { touchModeName = it.name },
                )
                FieldDropdown(
                    label = stringResource(R.string.resolution_label),
                    currentLabel = resolutionLabel(resolutionMode),
                    options = ResolutionMode.entries,
                    optionLabel = { resolutionLabel(it) },
                    onSelect = { resolutionModeName = it.name },
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.clipboard_label))
                        Text(
                            text = stringResource(R.string.clipboard_helper),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = clipboardEnabled, onCheckedChange = { clipboardEnabled = it })
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.sound_label))
                        Text(
                            text = stringResource(R.string.sound_helper),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = soundEnabled, onCheckedChange = { soundEnabled = it })
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.microphone_label))
                        Text(
                            text = stringResource(R.string.microphone_helper),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = microphoneEnabled, onCheckedChange = { onMicrophoneChecked(it) })
                }
                if (microphoneDenied) {
                    Text(
                        text = stringResource(R.string.microphone_permission_denied),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    titleRes: Int,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = {
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                content()
            },
        )
    }
}

@Composable
private fun LabeledField(
    label: Int,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    helper: String? = null,
    error: String? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            isError = error != null,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = visualTransformation,
            trailingIcon = trailingIcon,
            supportingText = {
                val supporting = error ?: helper
                if (supporting != null) {
                    Text(
                        text = supporting,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (error != null) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> FieldDropdown(
    label: String,
    currentLabel: String,
    options: List<T>,
    optionLabel: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
        ) {
            OutlinedTextField(
                value = currentLabel,
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth(),
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(optionLabel(option)) },
                        onClick = {
                            onSelect(option)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun touchModeLabel(mode: TouchMode): String = stringResource(
    when (mode) {
        TouchMode.POINTER -> R.string.touch_mode_pointer
        TouchMode.TOUCHPAD -> R.string.touch_mode_touchpad
    },
)

@Composable
private fun resolutionLabel(mode: ResolutionMode): String = stringResource(
    when (mode) {
        ResolutionMode.AUTO -> R.string.resolution_auto
        ResolutionMode.FIXED_1080P -> R.string.resolution_1080p
        ResolutionMode.FIXED_720P -> R.string.resolution_720p
    },
)

@Composable
private fun errorText(error: ValidationError, errors: List<ValidationError>): String? {
    if (error !in errors) return null
    return stringResource(
        when (error) {
            ValidationError.HOST_REQUIRED -> R.string.error_host_required
            ValidationError.PORT_INVALID -> R.string.error_port_invalid
            ValidationError.USERNAME_REQUIRED -> R.string.error_username_required
            ValidationError.PASSWORD_REQUIRED -> R.string.error_password_required
        },
    )
}
