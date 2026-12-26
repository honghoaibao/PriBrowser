package io.github.honghoaibao.pribrowser.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.honghoaibao.pribrowser.R
import io.github.honghoaibao.pribrowser.browser.BrowserViewModel
import io.github.honghoaibao.pribrowser.data.PageEntry
import io.github.honghoaibao.pribrowser.data.SearchEngine

enum class Screen { BROWSER, TABS, BOOKMARKS, HISTORY, SETTINGS }

@Composable
fun TabsScreen(viewModel: BrowserViewModel, onClose: () -> Unit) {
    OverlayScreen(R.string.tabs, onClose) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(onClick = { viewModel.newTab(); onClose() }) {
                Text(stringResource(R.string.new_tab))
            }
            OutlinedButton(onClick = { viewModel.newTab(isPrivate = true); onClose() }) {
                Text(stringResource(R.string.new_private_tab))
            }
        }
        LazyColumn {
            items(viewModel.tabs, key = { it.id }) { tab ->
                val name = tab.state.title.ifEmpty { tab.state.url }.ifEmpty { stringResource(R.string.new_tab) }
                ListItem(
                    modifier = Modifier.clickable { viewModel.select(tab); onClose() },
                    headlineContent = {
                        Text(
                            name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (tab === viewModel.activeTab) FontWeight.Bold else null,
                        )
                    },
                    supportingContent = {
                        Text(
                            if (tab.isPrivate) stringResource(R.string.private_tab) else tab.state.url,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    trailingContent = {
                        ToolbarButton(R.drawable.ic_close, R.string.close_tab) { viewModel.closeTab(tab) }
                    },
                )
            }
        }
    }
}

@Composable
fun BookmarksScreen(viewModel: BrowserViewModel, onClose: () -> Unit) {
    OverlayScreen(R.string.bookmarks, onClose) {
        PageList(
            entries = viewModel.bookmarks,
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
            onOpen = { viewModel.openInActiveTab(it); onClose() },
            onRemove = viewModel::removeHistory,
        )
    }
}

@Composable
private fun PageList(entries: List<PageEntry>, onOpen: (String) -> Unit, onRemove: (String) -> Unit) {
    if (entries.isEmpty()) {
        Text(stringResource(R.string.list_empty), modifier = Modifier.padding(16.dp))
        return
    }
    LazyColumn {
        items(entries, key = { it.url }) { entry ->
            ListItem(
                modifier = Modifier.clickable { onOpen(entry.url) },
                headlineContent = { Text(entry.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                supportingContent = { Text(entry.url, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                trailingContent = {
                    ToolbarButton(R.drawable.ic_close, R.string.remove) { onRemove(entry.url) }
                },
            )
        }
    }
}

@Composable
fun SettingsScreen(viewModel: BrowserViewModel, onClose: () -> Unit) {
    OverlayScreen(R.string.settings, onClose) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text(stringResource(R.string.search_engine), style = MaterialTheme.typography.titleMedium)
            SearchEngine.entries.forEach { engine ->
                val selected = engine == viewModel.searchEngine
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(selected = selected) { viewModel.chooseSearchEngine(engine) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = selected, onClick = null)
                    Text(engine.label, modifier = Modifier.padding(start = 12.dp))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.https_only), modifier = Modifier.weight(1f))
                Switch(checked = viewModel.httpsOnly, onCheckedChange = viewModel::chooseHttpsOnly)
            }
            TextButton(onClick = viewModel::clearBrowsingData) {
                Text(stringResource(R.string.clear_data))
            }
        }
    }
}
