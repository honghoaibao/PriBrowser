package io.github.honghoaibao.pribrowser.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.honghoaibao.pribrowser.R
import io.github.honghoaibao.pribrowser.browser.AdBlockState
import io.github.honghoaibao.pribrowser.browser.BrowserViewModel
import io.github.honghoaibao.pribrowser.browser.FindState
import io.github.honghoaibao.pribrowser.browser.UrlResolver

/** What the user is typing into the address bar. */
data class AddressInput(val isEditing: Boolean = false, val value: TextFieldValue = TextFieldValue())

private enum class AddressAction { CLEAR, STOP, RELOAD, NONE }

@Composable
fun TopBar(
    viewModel: BrowserViewModel,
    input: AddressInput,
    focusRequester: FocusRequester,
    onInput: (AddressInput) -> Unit,
    onSubmit: (String) -> Unit,
) {
    Surface {
        Column(modifier = Modifier.statusBarsPadding()) {
            val find = viewModel.find
            if (find != null) {
                FindBar(viewModel, find)
            } else {
                AddressBar(viewModel, input, focusRequester, onInput, onSubmit)
            }
            if (viewModel.adBlockState == AdBlockState.FAILED) {
                Text(
                    stringResource(R.string.blocker_failed),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun AddressBar(
    viewModel: BrowserViewModel,
    input: AddressInput,
    focusRequester: FocusRequester,
    onInput: (AddressInput) -> Unit,
    onSubmit: (String) -> Unit,
) {
    val tab = viewModel.activeTab
    val state = tab.state
    val url = if (state.isHome) "" else state.url
    val shown = if (input.isEditing) input.value else TextFieldValue(UrlResolver.displayAddress(url))
    val isSecure = state.isSecure && url.startsWith("https://")
    val border by animateColorAsState(
        if (input.isEditing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        label = "addressBorder",
    )

    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(if (input.isEditing) 2.dp else 1.dp, border),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(modifier = Modifier.height(50.dp), verticalAlignment = Alignment.CenterVertically) {
            val (icon, description) = when {
                tab.isPrivate -> R.drawable.ic_private to R.string.private_hint
                !input.isEditing && isSecure -> R.drawable.ic_lock to R.string.secure_connection
                else -> R.drawable.ic_search to null
            }
            Icon(
                painterResource(icon),
                contentDescription = description?.let { stringResource(it) },
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, end = 10.dp).size(20.dp),
            )
            BasicTextField(
                value = shown,
                onValueChange = { if (input.isEditing) onInput(input.copy(value = it)) },
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .onFocusChanged {
                        // Start empty, so typing replaces the address like in other browsers.
                        if (it.isFocused != input.isEditing) onInput(AddressInput(isEditing = it.isFocused))
                    },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Go,
                ),
                keyboardActions = KeyboardActions(onGo = { onSubmit(input.value.text) }),
                decorationBox = { field ->
                    Box {
                        if (shown.text.isEmpty()) {
                            Text(
                                stringResource(R.string.address_hint),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        field()
                    }
                },
            )
            val action = when {
                input.isEditing -> AddressAction.CLEAR
                state.isLoading && !state.isHome -> AddressAction.STOP
                url.isNotEmpty() -> AddressAction.RELOAD
                else -> AddressAction.NONE
            }
            Crossfade(action, label = "addressAction") {
                when (it) {
                    AddressAction.CLEAR ->
                        ToolbarButton(R.drawable.ic_close, R.string.clear, input.value.text.isNotEmpty()) {
                            onInput(AddressInput(isEditing = true))
                        }
                    AddressAction.STOP -> ToolbarButton(R.drawable.ic_close, R.string.stop) { viewModel.stop() }
                    AddressAction.RELOAD -> ToolbarButton(R.drawable.ic_refresh, R.string.reload) { viewModel.reload() }
                    AddressAction.NONE -> Box(Modifier.size(12.dp))
                }
            }
        }
    }
}

@Composable
private fun FindBar(viewModel: BrowserViewModel, find: FindState) {
    // Open the keyboard right away, as other browsers do.
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextField(
            value = find.query,
            onValueChange = { viewModel.findInPage(it) },
            modifier = Modifier.weight(1f).padding(start = 12.dp).focusRequester(focusRequester),
            singleLine = true,
            shape = CircleShape,
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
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
