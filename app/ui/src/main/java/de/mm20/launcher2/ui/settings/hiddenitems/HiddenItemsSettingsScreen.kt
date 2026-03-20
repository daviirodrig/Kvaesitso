package de.mm20.launcher2.ui.settings.hiddenitems

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import de.mm20.launcher2.icons.LauncherIcon
import de.mm20.launcher2.search.Application
import de.mm20.launcher2.search.CalendarEvent
import de.mm20.launcher2.search.SavableSearchable
import de.mm20.launcher2.searchable.VisibilityLevel
import de.mm20.launcher2.ui.R
import de.mm20.launcher2.ui.component.ShapedLauncherIcon
import de.mm20.launcher2.ui.component.preferences.PreferenceCategory
import de.mm20.launcher2.ui.component.preferences.PreferenceScreen
import de.mm20.launcher2.ui.component.preferences.SwitchPreference
import kotlinx.serialization.Serializable

@Serializable
data object HiddenItemsSettingsRoute: NavKey

@Composable
fun HiddenItemsSettingsScreen() {
    val viewModel: HiddenItemsSettingsScreenVM = viewModel()

    val density = LocalDensity.current

    val apps by viewModel.allApps.collectAsState()
    val other by viewModel.hiddenItems.collectAsState()

    val showButton by viewModel.hiddenItemsButton.collectAsState()
    val vaultPassphraseSet by viewModel.vaultPassphraseSet.collectAsState()

    PreferenceScreen(
        title = stringResource(R.string.preference_hidden_items),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        item {
            PreferenceCategory {
                SwitchPreference(
                    title = stringResource(R.string.preference_hidden_items_reveal_button),
                    summary = stringResource(R.string.preference_hidden_items_reveal_button_summary),
                    value = showButton,
                    onValueChanged = { viewModel.setHiddenItemsButton(it) }
                )
            }
        }
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
            )
        }
        item {
            PreferenceCategory(
                title = stringResource(R.string.preference_vault_section),
            ) {
                Text(
                    text = stringResource(R.string.preference_vault_passphrase_summary),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                VaultPassphraseSection(
                    passphraseSet = vaultPassphraseSet,
                    onSetPassphrase = { viewModel.setVaultPassphrase(it) },
                    onClearPassphrase = { viewModel.clearVaultPassphrase() },
                )
            }
        }
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
            )
        }
        itemsIndexed(apps, key = { i, it -> it.key }) { i, searchable ->
            val icon by remember(searchable.key) {
                viewModel.getIcon(searchable, with(density) { 32.dp.roundToPx() })
            }.collectAsState(null)

            val visibility by remember(searchable.key) {
                viewModel.getVisibility(searchable)
            }.collectAsState(null)

            var showDropdown by remember { mutableStateOf(false) }

            val xs = MaterialTheme.shapes.extraSmall
            val md = MaterialTheme.shapes.medium

            Box(
                modifier = Modifier
                    .clip(
                        xs.copy(
                            topStart = if (i == 0) md.topStart else xs.topStart,
                            topEnd = if (i == 0) md.topEnd else xs.topEnd,
                            bottomStart = if (i == apps.lastIndex) md.bottomStart else xs.bottomStart,
                            bottomEnd = if (i == apps.lastIndex) md.bottomEnd else xs.bottomEnd
                        )
                    )
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                HiddenItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (searchable is Application || searchable is CalendarEvent) {
                                showDropdown = true
                            } else {
                                if (visibility == null) return@clickable
                                viewModel.setVisibility(
                                    searchable,
                                    if (visibility == VisibilityLevel.Default) VisibilityLevel.Hidden else VisibilityLevel.Default
                                )
                            }
                        },
                    icon = icon,
                    label = searchable.label,
                    visibility = visibility,
                )
                VisibilityDropdown(
                    expanded = showDropdown,
                    onDismissRequest = { showDropdown = false },
                    item = searchable,
                    value = visibility,
                    vaultAvailable = vaultPassphraseSet,
                    onValueChanged = {
                        viewModel.setVisibility(searchable, it)
                        showDropdown = false
                    }
                )
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
            )
        }

        itemsIndexed(other, key = { i, it -> it.key }) { i, searchable ->
            val icon by remember(searchable.key) {
                viewModel.getIcon(searchable, with(density) { 32.dp.roundToPx() })
            }.collectAsState(null)

            val visibility by remember(searchable.key) {
                viewModel.getVisibility(searchable)
            }.collectAsState(null)

            var showDropdown by remember { mutableStateOf(false) }

            val xs = MaterialTheme.shapes.extraSmall
            val md = MaterialTheme.shapes.medium

            Box(
                modifier = Modifier
                    .clip(
                        xs.copy(
                            topStart = if (i == 0) md.topStart else xs.topStart,
                            topEnd = if (i == 0) md.topEnd else xs.topEnd,
                            bottomStart = if (i == other.lastIndex) md.bottomStart else xs.bottomStart,
                            bottomEnd = if (i == other.lastIndex) md.bottomEnd else xs.bottomEnd
                        )
                    )
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                HiddenItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (searchable is Application || searchable is CalendarEvent) {
                                showDropdown = true
                            } else {
                                if (visibility == null) return@clickable
                                viewModel.setVisibility(
                                    searchable,
                                    if (visibility == VisibilityLevel.Default) VisibilityLevel.Hidden else VisibilityLevel.Default
                                )
                            }
                        },
                    icon = icon,
                    label = searchable.label,
                    visibility = visibility,
                )
                VisibilityDropdown(
                    expanded = showDropdown,
                    onDismissRequest = { showDropdown = false },
                    item = searchable,
                    value = visibility,
                    vaultAvailable = vaultPassphraseSet,
                    onValueChanged = {
                        viewModel.setVisibility(searchable, it)
                        showDropdown = false
                    }
                )
            }
        }
    }
}

@Composable
private fun VaultPassphraseSection(
    passphraseSet: Boolean,
    onSetPassphrase: (String) -> Unit,
    onClearPassphrase: () -> Unit,
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!passphraseSet) {
            var passphrase by remember { mutableStateOf("") }
            var confirm by remember { mutableStateOf("") }
            var error by remember { mutableStateOf(false) }

            OutlinedTextField(
                value = passphrase,
                onValueChange = {
                    passphrase = it
                    error = false
                },
                label = { Text(stringResource(R.string.preference_vault_passphrase_hint)) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = confirm,
                onValueChange = {
                    confirm = it
                    error = false
                },
                label = { Text(stringResource(R.string.preference_vault_passphrase_confirm_hint)) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                isError = error,
                supportingText = if (error) {
                    { Text(stringResource(R.string.preference_vault_passphrase_mismatch)) }
                } else null,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    if (passphrase.isNotEmpty() && passphrase == confirm) {
                        onSetPassphrase(passphrase)
                        passphrase = ""
                        confirm = ""
                    } else {
                        error = true
                    }
                },
                modifier = Modifier.align(Alignment.End),
            ) {
                Text(stringResource(R.string.preference_vault_set_passphrase))
            }
        } else {
            var showChangeFields by remember { mutableStateOf(false) }

            if (showChangeFields) {
                var passphrase by remember { mutableStateOf("") }
                var confirm by remember { mutableStateOf("") }
                var error by remember { mutableStateOf(false) }

                OutlinedTextField(
                    value = passphrase,
                    onValueChange = {
                        passphrase = it
                        error = false
                    },
                    label = { Text(stringResource(R.string.preference_vault_passphrase_hint)) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = confirm,
                    onValueChange = {
                        confirm = it
                        error = false
                    },
                    label = { Text(stringResource(R.string.preference_vault_passphrase_confirm_hint)) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    isError = error,
                    supportingText = if (error) {
                        { Text(stringResource(R.string.preference_vault_passphrase_mismatch)) }
                    } else null,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.align(Alignment.End),
                ) {
                    TextButton(onClick = { showChangeFields = false }) {
                        Text(stringResource(R.string.close))
                    }
                    Button(
                        onClick = {
                            if (passphrase.isNotEmpty() && passphrase == confirm) {
                                onSetPassphrase(passphrase)
                                passphrase = ""
                                confirm = ""
                                showChangeFields = false
                            } else {
                                error = true
                            }
                        },
                    ) {
                        Text(stringResource(R.string.save))
                    }
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(onClick = { showChangeFields = true }) {
                        Text(stringResource(R.string.preference_vault_change_passphrase))
                    }
                    OutlinedButton(onClick = onClearPassphrase) {
                        Text(stringResource(R.string.preference_vault_clear_passphrase))
                    }
                }
                Text(
                    text = stringResource(R.string.preference_vault_clear_passphrase_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun VisibilityDropdown(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    item: SavableSearchable,
    value: VisibilityLevel?,
    vaultAvailable: Boolean,
    onValueChanged: (VisibilityLevel) -> Unit,
) {
    DropdownMenuPopup(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
    ) {
        DropdownMenuGroup(
            shapes = MenuDefaults.groupShapes(),
        ) {
            MenuDefaults.Label {
                Text(
                    text = stringResource(R.string.customize_item_visibility),
                )
            }

            val hasExtraLevels = item is Application || item is CalendarEvent
            val count = when {
                hasExtraLevels && vaultAvailable -> 4
                hasExtraLevels -> 3
                else -> 2
            }

            DropdownMenuItem(
                selected = value == VisibilityLevel.Default,
                shapes = MenuDefaults.itemShape(0, count),
                leadingIcon = {
                    Icon(
                        painterResource(R.drawable.visibility_24px_filled),
                        contentDescription = null
                    )
                },
                selectedLeadingIcon = {
                    Icon(
                        painterResource(R.drawable.check_24px),
                        contentDescription = null
                    )
                },
                text = {
                    Text(
                        when (item) {
                            is Application -> stringResource(R.string.item_visibility_app_default)
                            is CalendarEvent -> stringResource(R.string.item_visibility_calendar_default)
                            else -> stringResource(R.string.item_visibility_search_only)
                        }
                    )
                },
                onClick = {
                    onValueChanged(VisibilityLevel.Default)
                },
            )
            if (hasExtraLevels) {
                DropdownMenuItem(
                    selected = value == VisibilityLevel.SearchOnly,
                    shapes = MenuDefaults.itemShape(1, count),
                    leadingIcon = {
                        Icon(
                            painterResource(R.drawable.visibility_24px),
                            contentDescription = null
                        )
                    },
                    selectedLeadingIcon = {
                        Icon(
                            painterResource(R.drawable.check_24px),
                            contentDescription = null
                        )
                    },
                    text = {
                        Text(stringResource(R.string.item_visibility_search_only))
                    },
                    onClick = {
                        onValueChanged(VisibilityLevel.SearchOnly)
                    },
                )
            }
            DropdownMenuItem(
                selected = value == VisibilityLevel.Hidden,
                shapes = MenuDefaults.itemShape(if (hasExtraLevels) 2 else 1, count),
                leadingIcon = {
                    Icon(
                        painterResource(R.drawable.visibility_off_24px),
                        contentDescription = null
                    )
                },
                selectedLeadingIcon = {
                    Icon(
                        painterResource(R.drawable.check_24px),
                        contentDescription = null
                    )
                },
                text = {
                    Text(stringResource(R.string.item_visibility_hidden))
                },
                onClick = {
                    onValueChanged(VisibilityLevel.Hidden)
                },
            )
            if (hasExtraLevels && vaultAvailable) {
                DropdownMenuItem(
                    selected = value == VisibilityLevel.Vault,
                    shapes = MenuDefaults.itemShape(count - 1, count),
                    leadingIcon = {
                        Icon(
                            painterResource(R.drawable.lock_24px),
                            contentDescription = null
                        )
                    },
                    selectedLeadingIcon = {
                        Icon(
                            painterResource(R.drawable.check_24px),
                            contentDescription = null
                        )
                    },
                    text = {
                        Text(stringResource(R.string.item_visibility_vault))
                    },
                    onClick = {
                        onValueChanged(VisibilityLevel.Vault)
                    },
                )
            }
        }
    }
}

@Composable
private fun HiddenItem(
    modifier: Modifier,
    icon: LauncherIcon?,
    label: String,
    visibility: VisibilityLevel?,
) {
    Row(
        modifier = modifier
            .padding(vertical = 12.dp, horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ShapedLauncherIcon(
            size = 32.dp,
            icon = { icon },
            modifier = Modifier.padding(end = 20.dp)
        )
        Text(
            label,
            modifier = Modifier.weight(1f, fill = true),
            style = MaterialTheme.typography.titleMedium
        )
        if (visibility != null) {
            Icon(
                modifier = Modifier.alpha(
                    if (visibility == VisibilityLevel.Hidden || visibility == VisibilityLevel.Vault) 0.3f else 1f
                ),
                painter = painterResource(
                    when (visibility) {
                    VisibilityLevel.Hidden -> R.drawable.visibility_off_24px
                    VisibilityLevel.Default -> R.drawable.visibility_24px_filled
                    VisibilityLevel.SearchOnly -> R.drawable.visibility_24px
                    VisibilityLevel.Vault -> R.drawable.lock_24px
                }),
                tint = if (visibility == VisibilityLevel.Default) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                contentDescription = null
            )
        }
    }
}
