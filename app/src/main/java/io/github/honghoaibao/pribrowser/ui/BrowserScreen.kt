package io.github.honghoaibao.pribrowser.ui

import android.graphics.Bitmap
import android.util.Log
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalDensity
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
import kotlinx.coroutines.flow.collectLatest
import org.mozilla.geckoview.GeckoView

private const val THUMBNAIL_WIDTH = 360

/** Reaches the view for screenshots without making it observable state. */
private class ViewHolder {
    var view: GeckoView? = null
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrowserScreen(viewModel: BrowserViewModel) {
    val tab = viewModel.activeTab
    val session = tab.session
    var screen by rememberSaveable { mutableStateOf(Screen.BROWSER) }
    var menuOpen by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf(AddressInput()) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val holder = remember { ViewHolder() }
    val closeScreen = { screen = Screen.BROWSER }

    // Derived, so that this screen is not recomposed for every change of the page or
    // every keystroke, only when one of these answers changes.
    val isEditing by remember { derivedStateOf { input.isEditing } }
    val isFullScreen by remember(tab) { derivedStateOf { tab.state.isFullScreen } }
    val isCrashed by remember(tab) { derivedStateOf { tab.state.isCrashed } }
    val showHome by remember(tab) {
        derivedStateOf {
            val state = tab.state
            state.isHome || (state.url.isEmpty() && state.title.isEmpty() && !state.isLoading)
        }
    }
    val canGoBack by remember { derivedStateOf { viewModel.canGoBack } }
    val isFinding by remember { derivedStateOf { viewModel.find != null } }

    // The web view is resized once, to the keyboard's final size, instead of on every
    // frame of its animation; and not at all while the address bar has the keyboard.
    val density = LocalDensity.current
    val keyboardTarget = WindowInsets.imeAnimationTarget
    val keyboardUp by remember(density, keyboardTarget) { derivedStateOf { keyboardTarget.getBottom(density) > 0 } }
    var addressOwnsKeyboard by remember { mutableStateOf(false) }
    LaunchedEffect(isEditing, keyboardUp) {
        if (isEditing) addressOwnsKeyboard = true else if (!keyboardUp) addressOwnsKeyboard = false
    }
    val pageHasKeyboard = keyboardUp && !isEditing && !addressOwnsKeyboard

    fun open(url: String) {
        focusManager.clearFocus()
        viewModel.openInActiveTab(url)
    }

    fun submit(text: String) {
        if (text.isBlank()) return
        focusManager.clearFocus()
        viewModel.submit(text)
    }

    fun openTabs() {
        focusManager.clearFocus()
        if (!showHome && !isCrashed) captureThumbnail(holder.view, viewModel.activeTab)
        screen = Screen.TABS
    }

    WindowEffects(isFullScreen = isFullScreen, isPrivate = tab.isPrivate)

    // Later handlers take priority over earlier ones.
    BackHandler(enabled = canGoBack) { viewModel.goBack() }
    BackHandler(enabled = isFinding) { viewModel.closeFind() }
    BackHandler(enabled = isFullScreen) { viewModel.exitFullScreen() }
    BackHandler(enabled = isEditing) { focusManager.clearFocus() }
    BackHandler(enabled = screen != Screen.BROWSER) { closeScreen() }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = if (pageHasKeyboard) Modifier.windowInsetsPadding(keyboardTarget) else Modifier,
            topBar = {
                if (!isFullScreen) {
                    TopBar(viewModel, input, focusRequester, onInput = { input = it }, onSubmit = ::submit)
                }
            },
            bottomBar = {
                if (!isFullScreen && !pageHasKeyboard) {
                    BottomBar(viewModel, onTabs = ::openTabs, onMenu = { focusManager.clearFocus(); menuOpen = true })
                }
            },
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
                AndroidView(
                    factory = { context -> GeckoView(context).also { holder.view = it } },
                    update = { view ->
                        if (view.session !== session) {
                            view.releaseSession()
                            view.setSession(session)
                        }
                    },
                    onRelease = {
                        it.releaseSession()
                        if (holder.view === it) holder.view = null
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                if (isCrashed && !showHome) Crashed(onReload = viewModel::reload)
                AnimatedVisibility(visible = showHome, enter = fadeIn(tween(160)), exit = fadeOut(tween(120))) {
                    HomePage(
                        isPrivate = tab.isPrivate,
                        protection = protectionMessage(viewModel),
                        bookmarks = viewModel.bookmarks,
                        onSearch = { focusRequester.requestFocus() },
                        onOpen = ::open,
                        onBookmarks = { screen = Screen.BOOKMARKS },
                        onHistory = { screen = Screen.HISTORY },
                        onPrivateTab = { viewModel.newTab(isPrivate = true) },
                    )
                }
                // Drawn over the page: showing it must not resize and re-lay out the web content.
                LoadingBar(tab, isWaitingForBlocker = viewModel.adBlockState == AdBlockState.LOADING && !showHome)
                AnimatedVisibility(visible = isEditing, enter = fadeIn(tween(120)), exit = fadeOut(tween(90))) {
                    AddressSuggestions(
                        viewModel = viewModel,
                        input = { input },
                        onInput = { input = it },
                        onOpen = ::open,
                        onSubmit = ::submit,
                    )
                }
            }
        }

        ScreenHost(viewModel, screen, closeScreen)
    }

    if (menuOpen) {
        MenuSheet(viewModel, onNavigate = { screen = it }, onDismiss = { menuOpen = false })
    }
    RequestDialogs(viewModel)
}

/** Full screen pages, each entering and leaving with a short transition. */
@Composable
private fun ScreenHost(viewModel: BrowserViewModel, screen: Screen, onClose: () -> Unit) {
    AnimatedContent(
        targetState = screen,
        transitionSpec = {
            val enter = when (targetState) {
                Screen.BROWSER -> EnterTransition.None
                Screen.TABS -> fadeIn(tween(160)) + scaleIn(tween(220), initialScale = 0.92f)
                else -> fadeIn(tween(160)) + slideInHorizontally(tween(240)) { it / 4 }
            }
            val exit = when (initialState) {
                Screen.BROWSER -> ExitTransition.None
                Screen.TABS -> fadeOut(tween(140)) + scaleOut(tween(180), targetScale = 0.95f)
                else -> fadeOut(tween(140)) + slideOutHorizontally(tween(200)) { it / 4 }
            }
            (enter togetherWith exit) using SizeTransform(clip = false)
        },
        label = "screen",
    ) { target ->
        when (target) {
            // Empty and without touch handling, so the browser underneath gets the input.
            Screen.BROWSER -> Box(Modifier.fillMaxSize())
            Screen.TABS -> TabsScreen(viewModel, onClose)
            Screen.BOOKMARKS -> BookmarksScreen(viewModel, onClose)
            Screen.HISTORY -> HistoryScreen(viewModel, onClose)
            Screen.SETTINGS -> SettingsScreen(viewModel, onClose)
        }
    }
}

/** Reads the typed text here, so a keystroke does not recompose the browser screen. */
@Composable
private fun AddressSuggestions(
    viewModel: BrowserViewModel,
    input: () -> AddressInput,
    onInput: (AddressInput) -> Unit,
    onOpen: (String) -> Unit,
    onSubmit: (String) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize().imePadding()) {
        Suggestions(
            viewModel = viewModel,
            query = input().value.text,
            onOpen = onOpen,
            onSubmit = onSubmit,
            onEdit = { onInput(input().copy(value = TextFieldValue(it, TextRange(it.length)))) },
        )
    }
}

private fun protectionMessage(viewModel: BrowserViewModel): Int = when {
    viewModel.adBlockState == AdBlockState.LOADING -> R.string.protection_starting
    viewModel.adBlockState == AdBlockState.FAILED -> R.string.protection_failed
    viewModel.adBlockEnabled -> R.string.protection_on
    else -> R.string.protection_off
}

/** Keeps a small preview of the visible page for the tab switcher. */
private fun captureThumbnail(view: GeckoView?, tab: Tab) {
    if (view == null || tab.isPrivate || view.session !== tab.session) return
    val failed = { error: Throwable? -> Log.w("BrowserScreen", "No preview for this tab", error) }
    // Throws when nothing has been drawn yet; a missing preview is harmless.
    try {
        view.capturePixels().accept(
            { bitmap ->
                if (bitmap != null && bitmap.width > 0) {
                    val height = bitmap.height * THUMBNAIL_WIDTH / bitmap.width
                    tab.thumbnail = Bitmap.createScaledBitmap(bitmap, THUMBNAIL_WIDTH, height.coerceAtLeast(1), true)
                }
            },
            { failed(it) },
        )
    } catch (e: IllegalStateException) {
        failed(e)
    }
}

/** Gradient line whose movement is smoothed; progress updates only redraw it. */
@Composable
private fun LoadingBar(tab: Tab, isWaitingForBlocker: Boolean) {
    val isLoading by remember(tab) { derivedStateOf { tab.state.isLoading && !tab.state.isHome } }
    if (isWaitingForBlocker) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    } else if (isLoading) {
        val progress = remember(tab) { Animatable(0f) }
        LaunchedEffect(tab) {
            snapshotFlow { tab.progress / 100f }.collectLatest {
                if (it < progress.value) progress.snapTo(it) else progress.animateTo(it, tween(250))
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .drawBehind { drawRect(BrandGradient, size = size.copy(width = size.width * progress.value)) },
        )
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
            GradientIcon(R.drawable.ic_refresh, size = 72)
            Text(
                stringResource(R.string.tab_stopped),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(vertical = 16.dp),
            )
            Button(onClick = onReload) { Text(stringResource(R.string.reload)) }
        }
    }
}
