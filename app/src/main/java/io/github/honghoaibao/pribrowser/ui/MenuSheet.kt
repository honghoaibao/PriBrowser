package io.github.honghoaibao.pribrowser.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.honghoaibao.pribrowser.R
import io.github.honghoaibao.pribrowser.browser.BrowserViewModel
import io.github.honghoaibao.pribrowser.browser.UrlResolver
import kotlinx.coroutines.launch

private class MenuItem(
    val icon: Int,
    val label: Int,
    val enabled: Boolean = true,
    val selected: Boolean = false,
    /** Set for actions that need the keyboard, which the open sheet would keep. */
    val runsAfterClose: Boolean = false,
    val onClick: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuSheet(viewModel: BrowserViewModel, onNavigate: (Screen) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val state = viewModel.activeTab.state
    val onPage = state.url.isNotEmpty() && !state.isHome
    val isWebPage = onPage && UrlResolver.isWebUrl(state.url)
    val bookmarked = isWebPage && viewModel.isBookmarked(state.url)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var isClosing by remember { mutableStateOf(false) }

    // The action starts at once while the sheet slides away.
    fun choose(item: MenuItem) {
        if (isClosing) return
        isClosing = true
        if (!item.runsAfterClose) item.onClick()
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            onDismiss()
            if (item.runsAfterClose) item.onClick()
        }
    }

    val items = listOf(
        MenuItem(R.drawable.ic_add, R.string.new_tab) { viewModel.newTab() },
        MenuItem(R.drawable.ic_private, R.string.new_private_tab) { viewModel.newTab(isPrivate = true) },
        MenuItem(
            if (bookmarked) R.drawable.ic_star else R.drawable.ic_star_outline,
            if (bookmarked) R.string.remove_bookmark else R.string.add_bookmark,
            enabled = isWebPage,
            selected = bookmarked,
        ) { viewModel.toggleBookmark() },
        MenuItem(R.drawable.ic_bookmarks, R.string.bookmarks) { onNavigate(Screen.BOOKMARKS) },
        MenuItem(R.drawable.ic_history, R.string.history) { onNavigate(Screen.HISTORY) },
        MenuItem(R.drawable.ic_share, R.string.share, enabled = isWebPage) { share(context, state.url) },
        MenuItem(R.drawable.ic_search, R.string.find_in_page, enabled = onPage, runsAfterClose = true) {
            viewModel.openFind()
        },
        MenuItem(R.drawable.ic_desktop, R.string.desktop_site, enabled = onPage, selected = state.isDesktopMode) {
            viewModel.toggleDesktopMode()
        },
        MenuItem(R.drawable.ic_settings, R.string.settings) { onNavigate(Screen.SETTINGS) },
    )

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SettingsCard { AdBlockRow(viewModel) }
            items.chunked(3).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { item -> MenuTile(item, Modifier.weight(1f)) { choose(item) } }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun MenuTile(item: MenuItem, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val color = when {
        !item.enabled -> colors.onSurface.copy(alpha = 0.38f)
        item.selected -> colors.onPrimaryContainer
        else -> colors.onSurface
    }
    PressableSurface(
        onClick = onClick,
        modifier = modifier,
        enabled = item.enabled,
        color = if (item.selected) colors.primaryContainer else colors.surfaceContainerHighest,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                painterResource(item.icon),
                contentDescription = null,
                tint = if (item.enabled && !item.selected) colors.primary else color,
            )
            Text(
                stringResource(item.label),
                color = color,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

private fun share(context: Context, url: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, url)
    context.startActivity(Intent.createChooser(send, null))
}
