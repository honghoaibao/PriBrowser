package io.github.honghoaibao.pribrowser.ui

import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import io.github.honghoaibao.pribrowser.R
import io.github.honghoaibao.pribrowser.browser.AdBlockState
import io.github.honghoaibao.pribrowser.browser.BrowserViewModel
import io.github.honghoaibao.pribrowser.browser.Tab
import org.mozilla.geckoview.GeckoView

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrowserScreen(viewModel: BrowserViewModel) {
    val tab = viewModel.activeTab
    val state = tab.state
    val session = tab.session
    var screen by rememberSaveable { mutableStateOf(Screen.BROWSER) }
    var menuOpen by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf(AddressInput()) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val closeScreen = { screen = Screen.BROWSER }
    val showHome = state.isHome || (state.url.isEmpty() && state.title.isEmpty() && !state.isLoading)

    fun open(url: String) {
        focusManager.clearFocus()
        viewModel.openInActiveTab(url)
    }

    fun submit(text: String) {
        if (text.isBlank()) return
        focusManager.clearFocus()
        viewModel.submit(text)
    }

    WindowEffects(isFullScreen = state.isFullScreen, isPrivate = tab.isPrivate)

    // Later handlers take priority over earlier ones.
    BackHandler(enabled = viewModel.canGoBack) { viewModel.goBack() }
    BackHandler(enabled = viewModel.find != null) { viewModel.closeFind() }
    BackHandler(enabled = state.isFullScreen) { viewModel.exitFullScreen() }
    BackHandler(enabled = input.isEditing) { focusManager.clearFocus() }
    BackHandler(enabled = screen != Screen.BROWSER) { closeScreen() }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.imePadding(),
            topBar = {
                if (!state.isFullScreen) {
                    TopBar(viewModel, input, focusRequester, onInput = { input = it }, onSubmit = ::submit)
                }
            },
            bottomBar = {
                // Out of the way while typing, so it does not ride on top of the keyboard.
                if (!state.isFullScreen && !input.isEditing && !WindowInsets.isImeVisible && viewModel.find == null) {
                    BottomBar(viewModel, onTabs = { screen = Screen.TABS }, onMenu = { menuOpen = true })
                }
            },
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
                if (showHome) {
                    HomePage(
                        isPrivate = tab.isPrivate,
                        bookmarks = viewModel.bookmarks,
                        onSearch = { focusRequester.requestFocus() },
                        onOpen = ::open,
                    )
                } else if (state.isCrashed) {
                    Crashed(onReload = viewModel::reload)
                }
                // Drawn over the page: showing it must not resize and re-lay out the web content.
                LoadingBar(tab, isWaitingForBlocker = viewModel.adBlockState == AdBlockState.LOADING && !showHome)
                if (input.isEditing) {
                    Suggestions(
                        viewModel = viewModel,
                        query = input.value.text,
                        onOpen = ::open,
                        onSubmit = ::submit,
                        onEdit = { input = input.copy(value = TextFieldValue(it, TextRange(it.length))) },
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

    if (menuOpen) {
        MenuSheet(viewModel, onNavigate = { screen = it }, onDismiss = { menuOpen = false })
    }
    RequestDialogs(viewModel)
}

/** Its own composable, so frequent progress updates redraw only the bar. */
@Composable
private fun LoadingBar(tab: Tab, isWaitingForBlocker: Boolean) {
    if (isWaitingForBlocker) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    } else if (tab.state.isLoading && !tab.state.isHome) {
        LinearProgressIndicator(progress = { tab.progress / 100f }, modifier = Modifier.fillMaxWidth())
    }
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
private fun Crashed(onReload: () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(stringResource(R.string.tab_stopped), style = MaterialTheme.typography.titleLarge)
            Button(onClick = onReload) { Text(stringResource(R.string.reload)) }
        }
    }
}
