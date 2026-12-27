package io.github.honghoaibao.pribrowser.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.honghoaibao.pribrowser.R
import io.github.honghoaibao.pribrowser.browser.BrowserViewModel
import io.github.honghoaibao.pribrowser.browser.Tab
import io.github.honghoaibao.pribrowser.browser.UrlResolver

@Composable
fun TabsScreen(viewModel: BrowserViewModel, onClose: () -> Unit) {
    var showPrivate by remember { mutableStateOf(viewModel.activeTab.isPrivate) }
    var confirmCloseAll by remember { mutableStateOf(false) }
    val visible = viewModel.tabs.filter { it.isPrivate == showPrivate }

    OverlayScreen(
        R.string.tabs,
        onClose,
        action = {
            TextButton(onClick = { confirmCloseAll = true }, enabled = visible.isNotEmpty()) {
                Text(stringResource(R.string.close_all))
            }
        },
    ) {
        Row(modifier = Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val privateCount = viewModel.tabs.count { it.isPrivate }
            FilterChip(
                selected = !showPrivate,
                onClick = { showPrivate = false },
                label = { Text(stringResource(R.string.normal_tabs, viewModel.tabs.size - privateCount)) },
            )
            FilterChip(
                selected = showPrivate,
                onClick = { showPrivate = true },
                label = { Text(stringResource(R.string.private_tabs, privateCount)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_private), contentDescription = null) },
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(visible, key = { it.id }) { tab ->
                TabCard(
                    tab = tab,
                    isActive = tab === viewModel.activeTab,
                    onSelect = { viewModel.select(tab); onClose() },
                    onCloseTab = { viewModel.closeTab(tab) },
                    // Remaining cards glide into place when one is closed.
                    modifier = Modifier.animateItem(),
                )
            }
        }
        // At the bottom, where the thumb is.
        Button(
            onClick = { viewModel.newTab(isPrivate = showPrivate); onClose() },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).height(52.dp),
        ) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = null)
            Text(
                stringResource(if (showPrivate) R.string.new_private_tab else R.string.new_tab),
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }

    if (confirmCloseAll) {
        AlertDialog(
            onDismissRequest = { confirmCloseAll = false },
            title = { Text(stringResource(R.string.close_all)) },
            text = { Text(stringResource(R.string.close_all_confirm)) },
            confirmButton = {
                TextButton(onClick = { confirmCloseAll = false; viewModel.closeTabs(showPrivate) }) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmCloseAll = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun TabCard(tab: Tab, isActive: Boolean, onSelect: () -> Unit, onCloseTab: () -> Unit, modifier: Modifier) {
    val state = tab.state
    val name = state.title.ifEmpty { state.url }.ifEmpty { stringResource(R.string.new_tab) }
    val thumbnail = tab.thumbnail?.takeUnless { state.isHome || state.url.isEmpty() }
    Card(
        onClick = onSelect,
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        border = if (isActive) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    name,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f).padding(start = 12.dp),
                )
                ToolbarButton(R.drawable.ic_close, R.string.close_tab, onClick = onCloseTab)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                if (thumbnail != null) {
                    Image(
                        thumbnail.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else if (tab.isPrivate) {
                    GradientIcon(R.drawable.ic_private, size = 56, brush = PrivateGradient)
                } else {
                    SiteBadge(state.url, size = 56)
                }
            }
            Text(
                UrlResolver.displayAddress(state.url),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
    }
}
