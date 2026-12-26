package io.github.honghoaibao.pribrowser.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import io.github.honghoaibao.pribrowser.R
import io.github.honghoaibao.pribrowser.browser.BrowserViewModel
import io.github.honghoaibao.pribrowser.data.PageEntry

/**
 * Shown while typing an address. Suggestions come only from this device's history and
 * bookmarks: keystrokes are never sent to a search engine.
 */
@Composable
fun Suggestions(
    viewModel: BrowserViewModel,
    query: String,
    onOpen: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onEdit: (String) -> Unit,
) {
    val matches by produceState(emptyList<PageEntry>(), query) { value = viewModel.suggest(query) }
    val state = viewModel.activeTab.state

    Surface(modifier = Modifier.fillMaxSize()) {
        LazyColumn {
            if (query.isBlank()) {
                if (state.url.isNotEmpty() && !state.isHome) {
                    item {
                        ListItem(
                            modifier = Modifier.clickable { onEdit(state.url) },
                            leadingContent = { SiteBadge(state.url) },
                            headlineContent = { OneLine(state.title.ifEmpty { state.url }) },
                            supportingContent = { OneLine(state.url) },
                            trailingContent = {
                                ToolbarButton(R.drawable.ic_arrow_up, R.string.edit) { onEdit(state.url) }
                            },
                        )
                    }
                }
            } else {
                item {
                    ListItem(
                        modifier = Modifier.clickable { onSubmit(query) },
                        leadingContent = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
                        headlineContent = { OneLine(stringResource(R.string.search_for, query.trim())) },
                    )
                }
                items(matches, key = { it.url }) { entry ->
                    ListItem(
                        modifier = Modifier.clickable { onOpen(entry.url) },
                        leadingContent = { SiteBadge(entry.url) },
                        headlineContent = { OneLine(entry.title) },
                        supportingContent = { OneLine(entry.url) },
                    )
                }
            }
        }
    }
}

@Composable
private fun OneLine(text: String) {
    Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
}
