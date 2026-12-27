package io.github.honghoaibao.pribrowser.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.honghoaibao.pribrowser.R
import io.github.honghoaibao.pribrowser.browser.BrowserViewModel

/** The main actions, within reach of the thumb. */
@Composable
fun BottomBar(viewModel: BrowserViewModel, onTabs: () -> Unit, onMenu: () -> Unit) {
    val state = viewModel.activeTab.state
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = 16.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToolbarButton(R.drawable.ic_arrow_back, R.string.back, viewModel.canGoBack) { viewModel.goBack() }
            ToolbarButton(R.drawable.ic_arrow_forward, R.string.forward, state.canGoForward && !state.isHome) {
                viewModel.goForward()
            }
            HomeButton { viewModel.goHome() }
            TabsButton(viewModel.tabs.size, onTabs)
            ToolbarButton(R.drawable.ic_more_vert, R.string.menu, onClick = onMenu)
        }
    }
}

@Composable
private fun HomeButton(onClick: () -> Unit) {
    val label = stringResource(R.string.home)
    val source = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .pressScale(source)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
    ) {
        GradientIcon(R.drawable.ic_home, size = 48)
    }
}

@Composable
private fun TabsButton(count: Int, onClick: () -> Unit) {
    val label = stringResource(R.string.tabs)
    val source = remember { MutableInteractionSource() }
    IconButton(
        onClick = onClick,
        interactionSource = source,
        modifier = Modifier.pressScale(source).semantics { contentDescription = label },
    ) {
        Box(
            modifier = Modifier
                .size(23.dp)
                .border(2.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = count,
                transitionSpec = {
                    (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut())
                },
                label = "tabCount",
            ) {
                Text(it.toString(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
        }
    }
}
