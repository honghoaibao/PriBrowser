package io.github.honghoaibao.pribrowser.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.honghoaibao.pribrowser.R
import io.github.honghoaibao.pribrowser.browser.AdBlockState
import io.github.honghoaibao.pribrowser.browser.BrowserViewModel
import org.mozilla.geckoview.GeckoView

@Composable
fun BrowserScreen(viewModel: BrowserViewModel) {
    val tab = viewModel.tab
    val session = viewModel.session

    BackHandler(enabled = tab.canGoBack, onBack = viewModel::goBack)

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = { BrowserToolbar(viewModel) },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            AndroidView(
                factory = { GeckoView(it) },
                update = { view ->
                    if (view.session !== session) {
                        view.releaseSession()
                        view.setSession(session)
                    }
                },
                onRelease = { it.releaseSession() },
                modifier = Modifier.fillMaxSize(),
            )
            if (tab.isCrashed) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(stringResource(R.string.tab_stopped))
                        Button(onClick = viewModel::reload) { Text(stringResource(R.string.reload)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrowserToolbar(viewModel: BrowserViewModel) {
    val tab = viewModel.tab
    val focusManager = LocalFocusManager.current
    var text by remember { mutableStateOf("") }
    var isEditing by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    // Follow navigation, but never overwrite what the user is typing.
    LaunchedEffect(tab.url, isEditing) {
        if (!isEditing) text = tab.url
    }

    Surface(tonalElevation = 3.dp) {
        Column(modifier = Modifier.statusBarsPadding()) {
            TextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .onFocusChanged { isEditing = it.isFocused },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.address_hint)) },
                leadingIcon = if (tab.isSecure && tab.url.startsWith("https://")) {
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
                    { ToolbarButton(R.drawable.ic_close, R.string.clear, true) { text = "" } }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ToolbarButton(R.drawable.ic_arrow_back, R.string.back, tab.canGoBack, viewModel::goBack)
                ToolbarButton(R.drawable.ic_arrow_forward, R.string.forward, tab.canGoForward, viewModel::goForward)
                if (tab.isLoading) {
                    ToolbarButton(R.drawable.ic_close, R.string.stop, true, viewModel::stop)
                } else {
                    ToolbarButton(R.drawable.ic_refresh, R.string.reload, tab.url.isNotEmpty(), viewModel::reload)
                }
                Box(modifier = Modifier.weight(1f))
                Box {
                    ToolbarButton(R.drawable.ic_more_vert, R.string.menu, true) { menuOpen = true }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.blocker_settings)) },
                            enabled = viewModel.dashboardUrl != null,
                            onClick = {
                                menuOpen = false
                                viewModel.openDashboard()
                            },
                        )
                    }
                }
            }
            BlockerStatus(viewModel.adBlockState)
            if (tab.isLoading) {
                LinearProgressIndicator(
                    progress = { tab.progress / 100f },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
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

@Composable
private fun ToolbarButton(
    @DrawableRes icon: Int,
    @StringRes description: Int,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(painterResource(icon), contentDescription = stringResource(description))
    }
}
