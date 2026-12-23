package io.github.markusai.dshremotedesk.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.markusai.dshremotedesk.R
import io.github.markusai.dshremotedesk.data.AppSettings
import io.github.markusai.dshremotedesk.model.ResolutionMode
import io.github.markusai.dshremotedesk.model.TouchMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    initial: AppSettings,
    onSave: (AppSettings) -> Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var keepScreenOn by rememberSaveable { mutableStateOf(initial.keepScreenOn) }
    var autoKeyboard by rememberSaveable { mutableStateOf(initial.autoKeyboard) }
    var touchName by rememberSaveable { mutableStateOf(initial.defaultTouchMode.name) }
    var resolutionName by rememberSaveable { mutableStateOf(initial.defaultResolution.name) }
    var useAvc420 by rememberSaveable { mutableStateOf(initial.useAvc420) }

    fun persist() {
        onSave(
            AppSettings(
                keepScreenOn = keepScreenOn,
                autoKeyboard = autoKeyboard,
                defaultTouchMode = TouchMode.valueOf(touchName),
                defaultResolution = ResolutionMode.valueOf(resolutionName),
                twoFingerScrollEnabled = initial.twoFingerScrollEnabled,
                useAvc420 = useAvc420,
            ),
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                actions = {
                    TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.cancel))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingsCard {
                SettingSwitchRow(
                    labelRes = R.string.setting_keep_screen_on,
                    helperRes = R.string.setting_keep_screen_on_helper,
                    checked = keepScreenOn,
                    onCheckedChange = {
                        keepScreenOn = it
                        persist()
                    },
                )
                SettingSwitchRow(
                    labelRes = R.string.setting_auto_keyboard,
                    helperRes = R.string.setting_auto_keyboard_helper,
                    checked = autoKeyboard,
                    onCheckedChange = {
                        autoKeyboard = it
                        persist()
                    },
                )
                SettingSwitchRow(
                    labelRes = R.string.setting_avc420,
                    helperRes = R.string.setting_avc420_helper,
                    checked = useAvc420,
                    onCheckedChange = {
                        useAvc420 = it
                        persist()
                    },
                )
            }
            SettingsCard {
                SettingsDropdown(
                    label = stringResource(R.string.setting_default_touch),
                    currentLabel = touchModeLabel(TouchMode.valueOf(touchName)),
                    options = TouchMode.entries,
                    optionLabel = { touchModeLabel(it) },
                    onSelect = {
                        touchName = it.name
                        persist()
                    },
                )
                SettingsDropdown(
                    label = stringResource(R.string.setting_default_resolution),
                    currentLabel = resolutionLabel(ResolutionMode.valueOf(resolutionName)),
                    options = ResolutionMode.entries,
                    optionLabel = { resolutionLabel(it) },
                    onSelect = {
                        resolutionName = it.name
                        persist()
                    },
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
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
            content = { content() },
        )
    }
}

@Composable
private fun SettingSwitchRow(
    labelRes: Int,
    helperRes: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(labelRes))
            Text(
                text = stringResource(helperRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> SettingsDropdown(
    label: String,
    currentLabel: String,
    options: List<T>,
    optionLabel: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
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
