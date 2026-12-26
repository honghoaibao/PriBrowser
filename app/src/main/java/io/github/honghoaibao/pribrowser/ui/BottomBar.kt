package io.github.honghoaibao.pribrowser.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.honghoaibao.pribrowser.R
import io.github.honghoaibao.pribrowser.browser.BrowserViewModel

/** The main actions, within reach of the thumb. */
@Composable
fun BottomBar(viewModel: BrowserViewModel, onTabs: () -> Unit, onMenu: () -> Unit) {
    val state = viewModel.activeTab.state
    Surface(tonalElevation = 2.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            ToolbarButton(R.drawable.ic_arrow_back, R.string.back, viewModel.canGoBack) { viewModel.goBack() }
            ToolbarButton(R.drawable.ic_arrow_forward, R.string.forward, state.canGoForward && !state.isHome) {
                viewModel.goForward()
            }
            ToolbarButton(R.drawable.ic_home, R.string.home) { viewModel.goHome() }
            val label = stringResource(R.string.tabs)
            IconButton(onClick = onTabs, modifier = Modifier.semantics { contentDescription = label }) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .border(2.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(5.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(viewModel.tabs.size.toString(), style = MaterialTheme.typography.labelSmall)
                }
            }
            ToolbarButton(R.drawable.ic_more_vert, R.string.menu, onClick = onMenu)
        }
    }
}
