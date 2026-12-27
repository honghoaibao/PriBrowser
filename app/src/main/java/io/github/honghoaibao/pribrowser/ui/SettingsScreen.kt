package io.github.honghoaibao.pribrowser.ui

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.honghoaibao.pribrowser.R
import io.github.honghoaibao.pribrowser.browser.AdBlockState
import io.github.honghoaibao.pribrowser.browser.BrowserViewModel
import io.github.honghoaibao.pribrowser.data.SearchEngine

@Composable
fun SettingsScreen(viewModel: BrowserViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    val roleRequest = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {}
    var choosingEngine by remember { mutableStateOf(false) }
    var confirmingClear by remember { mutableStateOf(false) }

    OverlayScreen(R.string.settings, onClose) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Group(R.string.group_blocking)
            SettingsCard { AdBlockRow(viewModel) }

            Group(R.string.group_search)
            SettingsCard {
                ActionRow(R.drawable.ic_search, R.string.search_engine, viewModel.searchEngine.label) {
                    choosingEngine = true
                }
            }

            Group(R.string.group_privacy)
            SettingsCard {
                SwitchRow(
                    icon = R.drawable.ic_lock,
                    title = R.string.https_only,
                    summary = R.string.https_only_summary,
                    checked = viewModel.httpsOnly,
                    onChange = viewModel::chooseHttpsOnly,
                )
                ActionRow(R.drawable.ic_trash, R.string.clear_data, stringResource(R.string.clear_data_summary)) {
                    confirmingClear = true
                }
            }

            Group(R.string.group_general)
            SettingsCard {
                ActionRow(R.drawable.ic_home, R.string.set_default) {
                    roleRequest.launch(defaultBrowserIntent(context))
                }
            }

            Group(R.string.group_advanced)
            SettingsCard {
                ActionRow(
                    R.drawable.ic_settings,
                    R.string.blocker_settings,
                    stringResource(R.string.blocker_settings_summary),
                    enabled = viewModel.adBlockEnabled && viewModel.dashboardUrl != null,
                ) {
                    viewModel.openDashboard()
                    onClose()
                }
            }
        }
    }

    if (choosingEngine) {
        AlertDialog(
            onDismissRequest = { choosingEngine = false },
            title = { Text(stringResource(R.string.search_engine)) },
            text = {
                Column {
                    SearchEngine.entries.forEach { engine ->
                        val selected = engine == viewModel.searchEngine
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(selected = selected) {
                                    viewModel.chooseSearchEngine(engine)
                                    choosingEngine = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Text(engine.label, modifier = Modifier.padding(start = 12.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { choosingEngine = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (confirmingClear) {
        AlertDialog(
            onDismissRequest = { confirmingClear = false },
            title = { Text(stringResource(R.string.clear_data)) },
            text = { Text(stringResource(R.string.clear_data_confirm)) },
            confirmButton = {
                TextButton(onClick = { confirmingClear = false; viewModel.clearBrowsingData() }) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmingClear = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

/** The one switch most people need; shared by the menu and the settings page. */
@Composable
fun AdBlockRow(viewModel: BrowserViewModel) {
    SwitchRow(
        icon = R.drawable.ic_shield,
        title = R.string.ad_block,
        summary = R.string.ad_block_summary,
        checked = viewModel.adBlockEnabled,
        enabled = viewModel.adBlockState == AdBlockState.READY,
        onChange = viewModel::chooseAdBlock,
    )
}

@Composable
fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(content = content)
    }
}

@Composable
private fun Group(title: Int) {
    Text(
        stringResource(title),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, top = 20.dp, bottom = 8.dp),
    )
}

@Composable
private fun SwitchRow(
    icon: Int,
    title: Int,
    summary: Int,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    ListItem(
        modifier = Modifier.toggleable(value = checked, enabled = enabled, onValueChange = onChange),
        // Transparent, so the card behind provides the background.
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = { RowIcon(icon) },
        headlineContent = { Text(stringResource(title)) },
        supportingContent = { Text(stringResource(summary)) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null, enabled = enabled) },
    )
}

@Composable
private fun ActionRow(
    icon: Int,
    title: Int,
    summary: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val color = if (enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    }
    ListItem(
        modifier = Modifier.clickable(enabled = enabled, onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = { RowIcon(icon) },
        headlineContent = { Text(stringResource(title), color = color) },
        supportingContent = summary?.let { { Text(it) } },
        trailingContent = { Icon(painterResource(R.drawable.ic_chevron), contentDescription = null) },
    )
}

@Composable
private fun RowIcon(icon: Int) {
    Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
}

private fun defaultBrowserIntent(context: Context): Intent {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val roles = context.getSystemService(RoleManager::class.java)
        if (roles.isRoleAvailable(RoleManager.ROLE_BROWSER) && !roles.isRoleHeld(RoleManager.ROLE_BROWSER)) {
            return roles.createRequestRoleIntent(RoleManager.ROLE_BROWSER)
        }
    }
    return Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
}
