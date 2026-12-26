package io.github.honghoaibao.pribrowser.browser

import android.app.Application
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.honghoaibao.pribrowser.R
import io.github.honghoaibao.pribrowser.engine.AdBlocker
import io.github.honghoaibao.pribrowser.engine.BrowserEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.WebResponse

enum class AdBlockState { LOADING, READY, FAILED }

data class TabState(
    val url: String = "",
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val isSecure: Boolean = false,
    val isCrashed: Boolean = false,
)

/** State of the single tab. All members are used from the main thread only. */
class BrowserViewModel(application: Application) : AndroidViewModel(application) {
    private val runtime = BrowserEngine.runtime(application)

    // The delegates must be declared before `session`, which attaches them.
    private val navigationDelegate = object : GeckoSession.NavigationDelegate {
        override fun onLocationChange(
            session: GeckoSession,
            url: String?,
            perms: List<GeckoSession.PermissionDelegate.ContentPermission>,
            hasUserGesture: Boolean,
        ) {
            // A new session reports about:blank, which must not erase the address
            // that is pending or waiting to be reloaded after a crash.
            if (url == null || url == BLANK_PAGE) return
            updateTab(session) { it.copy(url = url) }
        }

        override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) =
            updateTab(session) { it.copy(canGoBack = canGoBack) }

        override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) =
            updateTab(session) { it.copy(canGoForward = canGoForward) }

        override fun onLoadRequest(
            session: GeckoSession,
            request: GeckoSession.NavigationDelegate.LoadRequest,
        ): GeckoResult<AllowOrDeny>? {
            if (request.target != GeckoSession.NavigationDelegate.TARGET_WINDOW_NEW) return null
            // Single tab: open user-initiated web links here and drop popups. The scheme
            // check stops pages from reaching local URLs through an app-initiated load.
            if (request.hasUserGesture && UrlResolver.isWebUrl(request.uri)) {
                session.loadUri(request.uri)
            }
            return GeckoResult.fromValue(AllowOrDeny.DENY)
        }
    }

    private val progressDelegate = object : GeckoSession.ProgressDelegate {
        override fun onPageStart(session: GeckoSession, url: String) =
            updateTab(session) { it.copy(isLoading = true, progress = 0, isSecure = false) }

        override fun onPageStop(session: GeckoSession, success: Boolean) =
            updateTab(session) { it.copy(isLoading = false) }

        override fun onProgressChange(session: GeckoSession, progress: Int) =
            updateTab(session) { it.copy(progress = progress) }

        override fun onSecurityChange(
            session: GeckoSession,
            securityInfo: GeckoSession.ProgressDelegate.SecurityInformation,
        ) = updateTab(session) { it.copy(isSecure = securityInfo.isSecure) }
    }

    private val contentDelegate = object : GeckoSession.ContentDelegate {
        override fun onCrash(session: GeckoSession) = replaceDeadSession(session)

        override fun onKill(session: GeckoSession) = replaceDeadSession(session)

        override fun onExternalResponse(session: GeckoSession, response: WebResponse) {
            // Downloads are not supported yet; close the stream so it does not leak.
            response.body?.close()
            Toast.makeText(getApplication<Application>(), R.string.download_unsupported, Toast.LENGTH_SHORT).show()
        }
    }

    var session by mutableStateOf(createSession())
        private set
    var tab by mutableStateOf(TabState())
        private set
    var adBlockState by mutableStateOf(AdBlockState.LOADING)
        private set
    var dashboardUrl by mutableStateOf<String?>(null)
        private set

    /** Navigation requested while the blocker was still starting. */
    private var pendingUrl: String? = null

    init {
        AdBlocker.install(
            runtime,
            onReady = { url ->
                dashboardUrl = url
                onBlockerResolved(AdBlockState.READY)
            },
            onError = { onBlockerResolved(AdBlockState.FAILED) },
        )
        // Do not leave the browser unusable if the engine never answers.
        viewModelScope.launch {
            delay(BLOCKER_TIMEOUT_MS)
            if (adBlockState == AdBlockState.LOADING) onBlockerResolved(AdBlockState.FAILED)
        }
    }

    fun submit(input: String) {
        UrlResolver.resolve(input)?.let(::load)
    }

    fun openDashboard() {
        dashboardUrl?.let(::load)
    }

    fun goBack() = session.goBack()

    fun goForward() = session.goForward()

    fun stop() = session.stop()

    fun reload() {
        if (tab.isCrashed) load(tab.url) else session.reload()
    }

    /** Holds the first navigation until the blocker is active, so no page loads unfiltered. */
    private fun load(url: String) {
        tab = tab.copy(url = url, isCrashed = false)
        if (adBlockState == AdBlockState.LOADING) {
            pendingUrl = url
        } else if (url.isNotEmpty()) {
            session.loadUri(url)
        }
    }

    private fun onBlockerResolved(state: AdBlockState) {
        adBlockState = state
        pendingUrl?.let { session.loadUri(it) }
        pendingUrl = null
    }

    private fun createSession(): GeckoSession {
        val settings = GeckoSessionSettings.Builder()
            .useTrackingProtection(true)
            .build()
        return GeckoSession(settings).also {
            it.navigationDelegate = navigationDelegate
            it.progressDelegate = progressDelegate
            it.contentDelegate = contentDelegate
            it.open(runtime)
        }
    }

    /** A crashed or killed session cannot be reused. The user decides when to reload. */
    private fun replaceDeadSession(dead: GeckoSession) {
        if (dead !== session) return
        val url = tab.url
        session = createSession()
        tab = TabState(url = url, isCrashed = true)
    }

    private inline fun updateTab(source: GeckoSession, change: (TabState) -> TabState) {
        if (source === session) tab = change(tab)
    }

    override fun onCleared() {
        session.close()
    }

    private companion object {
        const val BLANK_PAGE = "about:blank"
        const val BLOCKER_TIMEOUT_MS = 20_000L
    }
}
