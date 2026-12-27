package io.github.honghoaibao.pribrowser.browser

import android.net.Uri
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.WebRequestError
import org.mozilla.geckoview.WebResponse

/** Forwards the engine's navigation, progress and content events of one tab. */
class SessionDelegates(
    private val tab: Tab,
    private val host: BrowserViewModel,
) : GeckoSession.NavigationDelegate, GeckoSession.ProgressDelegate, GeckoSession.ContentDelegate {

    private inline fun update(session: GeckoSession, change: (TabState) -> TabState) {
        // Events from a replaced session are stale.
        if (session === tab.session) tab.state = change(tab.state)
    }

    override fun onLocationChange(
        session: GeckoSession,
        url: String?,
        perms: List<GeckoSession.PermissionDelegate.ContentPermission>,
        hasUserGesture: Boolean,
    ) {
        // A new session reports about:blank, which must not erase the address
        // that is pending or waiting to be reloaded after a crash.
        if (url == null || url == "about:blank" || url.startsWith("data:") || session !== tab.session) return
        update(session) { it.copy(url = url) }
        host.onVisited(tab, url)
    }

    override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) =
        update(session) { it.copy(canGoBack = canGoBack) }

    override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) =
        update(session) { it.copy(canGoForward = canGoForward) }

    override fun onLoadRequest(
        session: GeckoSession,
        request: GeckoSession.NavigationDelegate.LoadRequest,
    ): GeckoResult<AllowOrDeny>? {
        val scheme = Uri.parse(request.uri).scheme?.lowercase()
        if (scheme !in EXTERNAL_SCHEMES) return null
        // Leave the browser only for a tap, never for a script or redirect on its own.
        if (request.hasUserGesture) host.openExternally(request.uri)
        return GeckoResult.fromValue(AllowOrDeny.DENY)
    }

    // The engine opens the returned session itself, so it must not be opened here.
    override fun onNewSession(session: GeckoSession, uri: String): GeckoResult<GeckoSession> =
        GeckoResult.fromValue(host.openChildTab(tab))

    // Returning null would halt the load and leave the user without an explanation,
    // so every failure gets a page.
    override fun onLoadError(session: GeckoSession, uri: String?, error: WebRequestError): GeckoResult<String> {
        // Show the address that failed, not the page the user came from.
        if (uri != null) update(session) { it.copy(url = uri, isSecure = false) }
        return GeckoResult.fromValue(host.errorPage(error))
    }

    override fun onPageStart(session: GeckoSession, url: String) {
        if (session === tab.session) {
            tab.progress = 0
            // The preview shows the previous page.
            tab.thumbnail = null
        }
        update(session) { it.copy(isLoading = true, isSecure = false) }
        host.onPageStarted(tab, session)
    }

    override fun onPageStop(session: GeckoSession, success: Boolean) =
        update(session) { it.copy(isLoading = false) }

    override fun onProgressChange(session: GeckoSession, progress: Int) {
        if (session === tab.session) tab.progress = progress
    }

    override fun onSecurityChange(
        session: GeckoSession,
        securityInfo: GeckoSession.ProgressDelegate.SecurityInformation,
    ) = update(session) { it.copy(isSecure = securityInfo.isSecure) }

    override fun onTitleChange(session: GeckoSession, title: String?) {
        update(session) { it.copy(title = title.orEmpty()) }
        host.onTitle(tab, title.orEmpty())
    }

    override fun onFullScreen(session: GeckoSession, fullScreen: Boolean) =
        update(session) { it.copy(isFullScreen = fullScreen) }

    override fun onContextMenu(
        session: GeckoSession,
        screenX: Int,
        screenY: Int,
        element: GeckoSession.ContentDelegate.ContextElement,
    ) {
        val link = element.linkUri ?: return
        if (session === tab.session && UrlResolver.isWebUrl(link)) host.showLinkMenu(link)
    }

    override fun onExternalResponse(session: GeckoSession, response: WebResponse) =
        host.offerDownload(response)

    override fun onCloseRequest(session: GeckoSession) = host.closeTab(tab)

    override fun onCrash(session: GeckoSession) = host.replaceDeadSession(tab, session)

    override fun onKill(session: GeckoSession) = host.replaceDeadSession(tab, session)

    private companion object {
        // "intent:" is deliberately absent: it lets pages target arbitrary app components.
        val EXTERNAL_SCHEMES = setOf("tel", "mailto", "sms", "geo", "market")
    }
}
