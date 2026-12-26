package io.github.honghoaibao.pribrowser.ui

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.honghoaibao.pribrowser.R
import io.github.honghoaibao.pribrowser.browser.AdBlockState
import io.github.honghoaibao.pribrowser.browser.BrowserViewModel
import io.github.honghoaibao.pribrowser.browser.FindState
import io.github.honghoaibao.pribrowser.browser.UrlResolver

@Composable
fun BrowserToolbar(viewModel: BrowserViewModel, onNavigate: (Screen) -> Unit) {
    val tab = viewModel.activeTab
    val state = tab.state

    Surface(tonalElevation = 3.dp) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AddressField(viewModel, Modifier.weight(1f))
                IconButton(onClick = { onNavigate(Screen.TABS) }) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .border(2.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(5.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(viewModel.tabs.size.toString(), style = MaterialTheme.typography.labelSmall)
                    }
                }
                BrowserMenu(viewModel, onNavigate)
            }
            val find = viewModel.find
            if (find != null) {
                FindBar(viewModel, find)
            } else {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ToolbarButton(R.drawable.ic_arrow_back, R.string.back, state.canGoBack) { viewModel.goBack() }
                    ToolbarButton(R.drawable.ic_arrow_forward, R.string.forward, state.canGoForward) {
                        viewModel.goForward()
                    }
                    if (state.isLoading) {
                        ToolbarButton(R.drawable.ic_close, R.string.stop) { viewModel.stop() }
                    } else {
                        ToolbarButton(R.drawable.ic_refresh, R.string.reload, state.url.isNotEmpty()) {
                            viewModel.reload()
                        }
                    }
                    if (tab.isPrivate) {
                        Text(stringResource(R.string.private_tab), style = MaterialTheme.typography.labelMedium)
                    }
                    Box(modifier = Modifier.weight(1f))
                    val bookmarked = viewModel.isBookmarked(state.url)
                    ToolbarButton(
                        if (bookmarked) R.drawable.ic_star else R.drawable.ic_star_outline,
                        if (bookmarked) R.string.remove_bookmark else R.string.add_bookmark,
                        UrlResolver.isWebUrl(state.url),
                    ) { viewModel.toggleBookmark() }
                }
            }
            BlockerStatus(viewModel.adBlockState)
            if (state.isLoading) {
                LinearProgressIndicator(
                    progress = { state.progress / 100f },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun AddressField(viewModel: BrowserViewModel, modifier: Modifier) {
    val tab = viewModel.activeTab
    val url = tab.state.url
    val focusManager = LocalFocusManager.current
    var text by remember { mutableStateOf("") }
    var isEditing by remember { mutableStateOf(false) }

    // Follow navigation, but never overwrite what the user is typing.
    LaunchedEffect(tab.id, url, isEditing) {
        if (!isEditing) text = url
    }

    TextField(
        value = text,
        onValueChange = { text = it },
        modifier = modifier
            .padding(start = 8.dp, top = 4.dp, bottom = 4.dp)
            .onFocusChanged { isEditing = it.isFocused },
        singleLine = true,
        placeholder = { Text(stringResource(R.string.address_hint)) },
        leadingIcon = if (tab.state.isSecure && url.startsWith("https://")) {
            {
                Icon(
                    painterResource(R.drawable.ic_lock),
                    contentDescription = stringResource(R.string.secure_connection),
                )
            }
        } else {
            null
        },
        trailingIcon = if (isEditing && text.isNotEmpty()) {
            { ToolbarButton(R.drawable.ic_close, R.string.clear) { text = "" } }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Go,
        ),
        keyboardActions = KeyboardActions(
            onGo = {
                viewModel.submit(text)
                focusManager.clearFocus()
            },
        ),
    )
}

@Composable
private fun FindBar(viewModel: BrowserViewModel, find: FindState) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TextField(
            value = find.query,
            onValueChange = { viewModel.findInPage(it) },
            modifier = Modifier.weight(1f).padding(start = 8.dp),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.find_in_page)) },
            suffix = { Text("${find.current}/${find.total}") },
        )
        ToolbarButton(R.drawable.ic_arrow_up, R.string.find_previous, find.total > 0) {
            viewModel.findInPage(find.query, backwards = true)
        }
        ToolbarButton(R.drawable.ic_arrow_down, R.string.find_next, find.total > 0) {
            viewModel.findInPage(find.query)
        }
        ToolbarButton(R.drawable.ic_close, R.string.close) { viewModel.closeFind() }
    }
}

@Composable
private fun BrowserMenu(viewModel: BrowserViewModel, onNavigate: (Screen) -> Unit) {
    val context = LocalContext.current
    val state = viewModel.activeTab.state
    var open by remember { mutableStateOf(false) }
    val roleRequest = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {}

    @Composable
    fun Item(label: Int, enabled: Boolean = true, onClick: () -> Unit) {
        DropdownMenuItem(
            text = { Text(stringResource(label)) },
            enabled = enabled,
            onClick = {
                open = false
                onClick()
            },
        )
    }

    Box {
        ToolbarButton(R.drawable.ic_more_vert, R.string.menu) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Item(R.string.new_tab) { viewModel.newTab() }
            Item(R.string.new_private_tab) { viewModel.newTab(isPrivate = true) }
            Item(R.string.bookmarks) { onNavigate(Screen.BOOKMARKS) }
            Item(R.string.history) { onNavigate(Screen.HISTORY) }
            Item(R.string.find_in_page, state.url.isNotEmpty()) { viewModel.openFind() }
            Item(
                if (state.isDesktopMode) R.string.mobile_site else R.string.desktop_site,
                state.url.isNotEmpty(),
            ) { viewModel.toggleDesktopMode() }
            Item(R.string.share, UrlResolver.isWebUrl(state.url)) { share(context, state.url) }
            Item(R.string.blocker_settings, viewModel.dashboardUrl != null) { viewModel.openDashboard() }
            Item(R.string.set_default) { roleRequest.launch(defaultBrowserIntent(context)) }
            Item(R.string.settings) { onNavigate(Screen.SETTINGS) }
        }
    }
}

@Composable
private fun BlockerStatus(state: AdBlockState) {
    val message = when (state) {
        AdBlockState.LOADING -> R.string.blocker_loading
        AdBlockState.FAILED -> R.string.blocker_failed
        AdBlockState.READY -> return
    }
    Text(
        text = stringResource(message),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        style = MaterialTheme.typography.bodySmall,
        color = if (state == AdBlockState.FAILED) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    )
}

private fun share(context: Context, url: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, url)
    context.startActivity(Intent.createChooser(send, null))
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
