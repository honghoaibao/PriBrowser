package io.github.honghoaibao.pribrowser.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.honghoaibao.pribrowser.R
import io.github.honghoaibao.pribrowser.browser.BrowserViewModel
import io.github.honghoaibao.pribrowser.data.PageEntry

enum class Screen { BROWSER, TABS, BOOKMARKS, HISTORY, SETTINGS }

@Composable
fun BookmarksScreen(viewModel: BrowserViewModel, onClose: () -> Unit) {
    OverlayScreen(R.string.bookmarks, onClose) {
        PageList(
            entries = viewModel.bookmarks,
            emptyIcon = R.drawable.ic_bookmarks,
            onOpen = { viewModel.openInActiveTab(it); onClose() },
            onRemove = viewModel::removeBookmark,
        )
    }
}

@Composable
fun HistoryScreen(viewModel: BrowserViewModel, onClose: () -> Unit) {
    LaunchedEffect(Unit) { viewModel.refreshHistory() }
    OverlayScreen(R.string.history, onClose) {
        PageList(
            entries = viewModel.history,
            emptyIcon = R.drawable.ic_history,
            onOpen = { viewModel.openInActiveTab(it); onClose() },
            onRemove = viewModel::removeHistory,
        )
    }
}

@Composable
private fun PageList(
    entries: List<PageEntry>,
    emptyIcon: Int,
    onOpen: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    if (entries.isEmpty()) {
        EmptyState(emptyIcon, R.string.list_empty)
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(entries, key = { it.url }) { entry ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.animateItem(),
            ) {
                ListItem(
                    modifier = Modifier.clickable { onOpen(entry.url) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    leadingContent = { SiteBadge(entry.url) },
                    headlineContent = { Text(entry.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingContent = { Text(entry.url, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    trailingContent = {
                        ToolbarButton(R.drawable.ic_close, R.string.remove) { onRemove(entry.url) }
                    },
                )
            }
        }
    }
}
