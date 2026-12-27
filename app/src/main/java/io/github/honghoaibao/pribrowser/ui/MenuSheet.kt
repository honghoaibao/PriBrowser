package io.github.honghoaibao.pribrowser.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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

private class MenuItem(
    val icon: Int,
    val label: Int,
    val enabled: Boolean = true,
    val selected: Boolean = false,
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
        MenuItem(R.drawable.ic_search, R.string.find_in_page, enabled = onPage) { viewModel.openFind() },
        MenuItem(R.drawable.ic_desktop, R.string.desktop_site, enabled = onPage, selected = state.isDesktopMode) {
            viewModel.toggleDesktopMode()
        },
        MenuItem(R.drawable.ic_settings, R.string.settings) { onNavigate(Screen.SETTINGS) },
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            AdBlockRow(viewModel)
            HorizontalDivider()
            items.chunked(3).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    row.forEach { item ->
                        MenuTile(item, Modifier.weight(1f)) {
                            onDismiss()
                            item.onClick()
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun MenuTile(item: MenuItem, modifier: Modifier, onClick: () -> Unit) {
    val color = when {
        !item.enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        item.selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    Column(
        modifier = modifier.clickable(enabled = item.enabled, onClick = onClick).padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(painterResource(item.icon), contentDescription = null, tint = color)
        Text(
            stringResource(item.label),
            color = color,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

private fun share(context: Context, url: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, url)
    context.startActivity(Intent.createChooser(send, null))
}
