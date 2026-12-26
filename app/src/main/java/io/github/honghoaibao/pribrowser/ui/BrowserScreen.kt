package io.github.honghoaibao.pribrowser.ui

import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import io.github.honghoaibao.pribrowser.R
import io.github.honghoaibao.pribrowser.browser.BrowserViewModel
import org.mozilla.geckoview.GeckoView

@Composable
fun BrowserScreen(viewModel: BrowserViewModel) {
    val tab = viewModel.activeTab
    val state = tab.state
    val session = tab.session
    var screen by rememberSaveable { mutableStateOf(Screen.BROWSER) }
    val closeScreen = { screen = Screen.BROWSER }

    WindowEffects(isFullScreen = state.isFullScreen, isPrivate = tab.isPrivate)

    // Later handlers take priority over earlier ones.
    BackHandler(enabled = state.canGoBack) { viewModel.goBack() }
    BackHandler(enabled = viewModel.find != null) { viewModel.closeFind() }
    BackHandler(enabled = state.isFullScreen) { viewModel.exitFullScreen() }
    BackHandler(enabled = screen != Screen.BROWSER) { closeScreen() }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.imePadding(),
            topBar = { if (!state.isFullScreen) BrowserToolbar(viewModel) { screen = it } },
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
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
                if (state.isCrashed) {
                    Placeholder(stringResource(R.string.tab_stopped)) {
                        Button(onClick = { viewModel.reload() }) { Text(stringResource(R.string.reload)) }
                    }
                } else if (state.url.isEmpty() && state.title.isEmpty() && !state.isLoading) {
                    Placeholder(
                        stringResource(if (tab.isPrivate) R.string.private_hint else R.string.app_name),
                    )
                }
            }
        }

        when (screen) {
            Screen.BROWSER -> Unit
            Screen.TABS -> TabsScreen(viewModel, closeScreen)
            Screen.BOOKMARKS -> BookmarksScreen(viewModel, closeScreen)
            Screen.HISTORY -> HistoryScreen(viewModel, closeScreen)
            Screen.SETTINGS -> SettingsScreen(viewModel, closeScreen)
        }
    }

    RequestDialogs(viewModel)
}

@Composable
private fun WindowEffects(isFullScreen: Boolean, isPrivate: Boolean) {
    val window = LocalActivity.current?.window ?: return

    LaunchedEffect(isFullScreen) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (isFullScreen) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Keep private pages out of screenshots and the recent apps preview.
    LaunchedEffect(isPrivate) {
        if (isPrivate) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}

@Composable
private fun Placeholder(message: String, action: @Composable () -> Unit = {}) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(message, style = MaterialTheme.typography.titleLarge)
            action()
        }
    }
}
