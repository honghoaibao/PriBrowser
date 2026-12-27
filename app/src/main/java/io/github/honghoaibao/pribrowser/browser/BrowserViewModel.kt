package io.github.honghoaibao.pribrowser.browser

import android.Manifest
import android.app.Application
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.honghoaibao.pribrowser.R
import io.github.honghoaibao.pribrowser.data.BrowserDatabase
import io.github.honghoaibao.pribrowser.data.BrowserDatabase.Table
import io.github.honghoaibao.pribrowser.data.PageEntry
import io.github.honghoaibao.pribrowser.data.SavedTabs
import io.github.honghoaibao.pribrowser.data.SearchEngine
import io.github.honghoaibao.pribrowser.data.SettingsStore
import io.github.honghoaibao.pribrowser.downloads.Downloader
import io.github.honghoaibao.pribrowser.engine.AdBlocker
import io.github.honghoaibao.pribrowser.engine.BrowserEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.WebRequestError
import org.mozilla.geckoview.WebResponse

enum class AdBlockState { LOADING, READY, FAILED }

data class FindState(val query: String = "", val current: Int = 0, val total: Int = 0)

/** Browser state: tabs, library and pending user decisions. Main thread only. */
class BrowserViewModel(application: Application) : AndroidViewModel(application) {
    private val settings = SettingsStore(application)
    private val runtime = BrowserEngine.runtime(application, settings.httpsOnly)
    private val database = BrowserDatabase(application)

    // One thread keeps history writes in the order they happened.
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val databaseDispatcher = Dispatchers.IO.limitedParallelism(1)

    private val promptHandler = PromptHandler(this)
    private val permissionHandler = PermissionHandler(this)
    private var nextTabId = 0L

    val tabs = mutableStateListOf<Tab>()
    var activeTab by mutableStateOf(restoreTabs())
        private set

    var adBlockState by mutableStateOf(AdBlockState.LOADING)
        private set
    var dashboardUrl by mutableStateOf<String?>(null)
        private set
    var adBlockEnabled by mutableStateOf(settings.adBlockEnabled)
        private set

    var searchEngine by mutableStateOf(settings.searchEngine)
        private set
    var httpsOnly by mutableStateOf(settings.httpsOnly)
        private set

    var bookmarks by mutableStateOf(emptyList<PageEntry>())
        private set
    var history by mutableStateOf(emptyList<PageEntry>())
        private set
    private val bookmarkedUrls by derivedStateOf { bookmarks.mapTo(HashSet()) { it.url } }

    var prompt by mutableStateOf<ActivePrompt?>(null)
        private set
    var siteRequest by mutableStateOf<SiteRequest?>(null)
        private set
    var androidRequest by mutableStateOf<AndroidPermissionRequest?>(null)
        private set
    var pendingDownload by mutableStateOf<PendingDownload?>(null)
        private set
    var linkMenu by mutableStateOf<String?>(null)
        private set
    var find by mutableStateOf<FindState?>(null)
        private set

    init {
        show(activeTab)
        refreshBookmarks()
        AdBlocker.install(
            runtime,
            enabled = adBlockEnabled,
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

    // Navigation

    fun submit(input: String) {
        UrlResolver.resolve(input, searchEngine.queryUrl)?.let { load(activeTab, it) }
    }

    fun openInActiveTab(url: String) = load(activeTab, url)

    /** True when Back has something to do inside the browser. */
    val canGoBack: Boolean
        get() = activeTab.state.isHome || activeTab.state.canGoBack || parentOf(activeTab) != null

    fun goBack() {
        val tab = activeTab
        val parent = parentOf(tab)
        when {
            tab.state.isHome -> tab.state = tab.state.copy(isHome = false)
            tab.state.canGoBack -> tab.session.goBack()
            // Back from a tab that a link opened returns to the page it came from.
            parent != null -> {
                select(parent)
                closeTab(tab)
            }
        }
    }

    fun goForward() = activeTab.session.goForward()

    fun goHome() {
        val tab = activeTab
        if (tab.state.url.isEmpty()) return
        closeFind()
        tab.state = tab.state.copy(isHome = true)
    }

    private fun parentOf(tab: Tab) = tabs.firstOrNull { it.id == tab.parentId }

    suspend fun suggest(text: String): List<PageEntry> {
        val query = text.trim()
        if (query.isEmpty()) return emptyList()
        return withContext(databaseDispatcher) { database.search(query, limit = 6) }
    }

    fun stop() = activeTab.session.stop()

    fun reload() {
        val tab = activeTab
        if (tab.state.isCrashed) load(tab, tab.state.url) else tab.session.reload()
    }

    fun exitFullScreen() = activeTab.session.exitFullScreen()

    fun toggleDesktopMode() {
        val tab = activeTab
        val desktop = !tab.state.isDesktopMode
        tab.session.settings.userAgentMode = if (desktop) {
            GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
        } else {
            GeckoSessionSettings.USER_AGENT_MODE_MOBILE
        }
        tab.session.settings.viewportMode = if (desktop) {
            GeckoSessionSettings.VIEWPORT_MODE_DESKTOP
        } else {
            GeckoSessionSettings.VIEWPORT_MODE_MOBILE
        }
        tab.state = tab.state.copy(isDesktopMode = desktop)
        tab.session.reload()
    }

    /** Holds navigation until the blocker is active, so no page loads unfiltered. */
    private fun load(tab: Tab, url: String) {
        if (url.isEmpty()) return
        tab.state = tab.state.copy(url = url, isCrashed = false, isHome = false)
        if (adBlockState == AdBlockState.LOADING || !tab.session.isOpen) {
            tab.pendingUrl = url
        } else {
            tab.session.loadUri(url)
        }
        saveTabs()
    }

    private fun onBlockerResolved(state: AdBlockState) {
        adBlockState = state
        loadPending(activeTab)
    }

    private fun loadPending(tab: Tab) {
        if (adBlockState == AdBlockState.LOADING) return
        tab.pendingUrl?.let { tab.session.loadUri(it) }
        tab.pendingUrl = null
    }

    // Tabs

    fun newTab(isPrivate: Boolean = false, url: String? = null) {
        val tab = createTab(isPrivate)
        tabs.add(tab)
        select(tab)
        if (url != null) load(tab, url)
    }

    fun openDashboard() {
        dashboardUrl?.let { newTab(url = it) }
    }

    fun select(tab: Tab) {
        if (tab !== activeTab) {
            dismissRequests()
            closeFind()
            activeTab.session.exitFullScreen()
            if (activeTab.session.isOpen) activeTab.session.setActive(false)
            activeTab = tab
        }
        show(tab)
        saveTabs()
    }

    fun closeTab(tab: Tab) {
        val index = tabs.indexOf(tab)
        if (index < 0) return
        if (tab === activeTab) {
            val next = tabs.getOrNull(index + 1) ?: tabs.getOrNull(index - 1)
            if (next != null) select(next) else newTab()
        }
        tabs.remove(tab)
        tab.session.close()
        saveTabs()
    }

    fun closeTabs(isPrivate: Boolean) {
        val closing = tabs.filter { it.isPrivate == isPrivate }.toSet()
        if (activeTab in closing) {
            val next = tabs.lastOrNull { it !in closing }
            if (next != null) select(next) else newTab()
        }
        tabs.removeAll(closing)
        closing.forEach { it.session.close() }
        saveTabs()
    }

    /** Creates the tab for a link or window a page opens. The engine opens its session. */
    fun openChildTab(parent: Tab): GeckoSession {
        val tab = createTab(parent.isPrivate, parent.id)
        tabs.add(tabs.indexOf(parent) + 1, tab)
        dismissRequests()
        closeFind()
        if (activeTab.session.isOpen) activeTab.session.setActive(false)
        activeTab = tab
        return tab.session
    }

    /** Child sessions are opened by the engine, so they are activated once they load. */
    fun onPageStarted(tab: Tab, session: GeckoSession) {
        if (tab === activeTab && session === tab.session) session.setActive(true)
    }

    /** A crashed or killed session cannot be reused. The user decides when to reload. */
    fun replaceDeadSession(tab: Tab, dead: GeckoSession) {
        if (dead !== tab.session || tab !in tabs) return
        if (tab === activeTab) dismissRequests()
        val url = tab.state.url
        tab.session = createSession(tab)
        tab.state = TabState(url = url, title = tab.state.title, isCrashed = url.isNotEmpty())
        if (tab === activeTab) show(tab)
    }

    private fun show(tab: Tab) {
        if (!tab.session.isOpen) tab.session.open(runtime)
        tab.session.setActive(true)
        loadPending(tab)
    }

    private fun createTab(isPrivate: Boolean, parentId: Long? = null): Tab {
        val settings = GeckoSessionSettings.Builder()
            .usePrivateMode(isPrivate)
            .useTrackingProtection(true)
            .build()
        val tab = Tab(nextTabId++, isPrivate, GeckoSession(settings), parentId)
        attach(tab, tab.session)
        return tab
    }

    private fun createSession(tab: Tab): GeckoSession {
        val settings = GeckoSessionSettings.Builder()
            .usePrivateMode(tab.isPrivate)
            .useTrackingProtection(true)
            .build()
        return GeckoSession(settings).also { attach(tab, it) }
    }

    private fun attach(tab: Tab, session: GeckoSession) {
        val delegates = SessionDelegates(tab, this)
        session.navigationDelegate = delegates
        session.progressDelegate = delegates
        session.contentDelegate = delegates
        session.promptDelegate = promptHandler
        session.permissionDelegate = permissionHandler
    }

    private fun restoreTabs(): Tab {
        val saved = settings.savedTabs
        saved.urls.forEach { url ->
            tabs.add(
                createTab(isPrivate = false).also {
                    it.state = TabState(url = url)
                    it.pendingUrl = url.ifEmpty { null }
                },
            )
        }
        if (tabs.isEmpty()) tabs.add(createTab(isPrivate = false))
        return tabs.getOrElse(saved.activeIndex) { tabs.first() }
    }

    private fun saveTabs() {
        val normal = tabs.filterNot { it.isPrivate }
        settings.savedTabs = SavedTabs(
            urls = normal.map { it.state.url.takeIf(UrlResolver::isWebUrl).orEmpty() },
            activeIndex = normal.indexOf(activeTab).coerceAtLeast(0),
        )
    }

    // History and bookmarks

    fun onVisited(tab: Tab, url: String) {
        saveTabs()
        if (tab.isPrivate || !UrlResolver.isWebUrl(url)) return
        writeDatabase { put(Table.HISTORY, PageEntry(url, url)) }
    }

    fun onTitle(tab: Tab, title: String) {
        val url = tab.state.url
        if (tab.isPrivate || title.isEmpty() || !UrlResolver.isWebUrl(url)) return
        writeDatabase { updateTitle(url, title) }
    }

    fun isBookmarked(url: String) = url in bookmarkedUrls

    fun toggleBookmark() {
        val state = activeTab.state
        if (!UrlResolver.isWebUrl(state.url)) return
        if (isBookmarked(state.url)) {
            removeBookmark(state.url)
        } else {
            writeDatabase { put(Table.BOOKMARKS, PageEntry(state.url, state.title.ifEmpty { state.url })) }
            refreshBookmarks()
        }
    }

    fun removeBookmark(url: String) {
        writeDatabase { remove(Table.BOOKMARKS, url) }
        refreshBookmarks()
    }

    fun refreshBookmarks() {
        viewModelScope.launch {
            bookmarks = withContext(databaseDispatcher) { database.list(Table.BOOKMARKS, limit = 5000) }
        }
    }

    fun refreshHistory() {
        viewModelScope.launch {
            history = withContext(databaseDispatcher) { database.list(Table.HISTORY) }
        }
    }

    fun removeHistory(url: String) {
        writeDatabase { remove(Table.HISTORY, url) }
        refreshHistory()
    }

    fun clearBrowsingData() {
        writeDatabase { clear(Table.HISTORY) }
        BrowserEngine.clearSiteData()
        refreshHistory()
        toast(R.string.data_cleared)
    }

    private fun writeDatabase(block: BrowserDatabase.() -> Unit) {
        viewModelScope.launch(databaseDispatcher) { database.block() }
    }

    // Settings

    fun chooseAdBlock(enabled: Boolean) {
        if (adBlockState != AdBlockState.READY) return
        adBlockEnabled = enabled
        AdBlocker.setEnabled(
            runtime,
            enabled,
            onDone = {
                settings.adBlockEnabled = enabled
                dashboardUrl = AdBlocker.dashboardUrl
                if (UrlResolver.isWebUrl(activeTab.state.url)) activeTab.session.reload()
            },
            onError = {
                adBlockEnabled = !enabled
                toast(R.string.adblock_change_failed)
            },
        )
    }

    fun chooseSearchEngine(engine: SearchEngine) {
        settings.searchEngine = engine
        searchEngine = engine
    }

    fun chooseHttpsOnly(enabled: Boolean) {
        settings.httpsOnly = enabled
        httpsOnly = enabled
        BrowserEngine.setHttpsOnly(enabled)
    }

    // Find in page

    fun openFind() {
        find = FindState()
    }

    fun findInPage(query: String, backwards: Boolean = false) {
        find = find?.copy(query = query) ?: return
        val finder = activeTab.session.finder
        if (query.isEmpty()) {
            finder.clear()
            find = FindState()
            return
        }
        val flags = if (backwards) GeckoSession.FINDER_FIND_BACKWARDS else 0
        finder.find(query, flags).accept { result ->
            if (result != null && find?.query == query) {
                find = FindState(query, result.current, result.total)
            }
        }
    }

    fun closeFind() {
        if (find == null) return
        activeTab.session.finder.clear()
        find = null
    }

    // Requests from the page

    fun showPrompt(
        session: GeckoSession,
        request: GeckoSession.PromptDelegate.BasePrompt,
    ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
        // Background tabs and stacked dialogs are dismissed, not queued.
        if (session !== activeTab.session || prompt != null) return GeckoResult.fromValue(request.dismiss())
        val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
        request.delegate = object : GeckoSession.PromptDelegate.PromptInstanceDelegate {
            override fun onPromptDismiss(prompt: GeckoSession.PromptDelegate.BasePrompt) {
                if (this@BrowserViewModel.prompt?.prompt === prompt) this@BrowserViewModel.prompt = null
            }
        }
        prompt = ActivePrompt(request, result)
        return result
    }

    /**
     * [response] is built only if the dialog is still open: the engine throws when a
     * prompt is confirmed or dismissed twice, for example by a double tap.
     */
    fun answerPrompt(active: ActivePrompt, response: () -> GeckoSession.PromptDelegate.PromptResponse) {
        if (prompt !== active) return
        prompt = null
        active.respond(response())
    }

    fun requestSitePermission(session: GeckoSession, request: SiteRequest) {
        if (session !== activeTab.session || siteRequest != null) request.deny() else siteRequest = request
    }

    fun answerSiteRequest(request: SiteRequest, allowed: Boolean) {
        if (siteRequest !== request) return
        siteRequest = null
        if (allowed) request.allow() else request.deny()
    }

    fun requestAndroidPermissions(permissions: List<String>, onResult: (Boolean) -> Unit) {
        if (androidRequest != null || permissions.isEmpty()) {
            onResult(false)
        } else {
            androidRequest = AndroidPermissionRequest(permissions, onResult)
        }
    }

    fun answerAndroidRequest(granted: Boolean) {
        val request = androidRequest ?: return
        androidRequest = null
        request.onResult(granted)
    }

    fun offerDownload(response: WebResponse) {
        if (pendingDownload != null) {
            response.body?.close()
        } else {
            pendingDownload = PendingDownload(Downloader.fileName(response), response)
        }
    }

    fun confirmDownload() {
        val download = pendingDownload ?: return
        pendingDownload = null
        val app = getApplication<Application>()
        val storage = Manifest.permission.WRITE_EXTERNAL_STORAGE
        val needsPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            app.checkSelfPermission(storage) != PackageManager.PERMISSION_GRANTED
        val save = {
            toast(R.string.download_started)
            Downloader.save(app, download.response) { saved ->
                toast(if (saved) R.string.download_saved else R.string.download_failed)
            }
        }
        if (needsPermission) {
            requestAndroidPermissions(listOf(storage)) { granted ->
                if (granted) save() else download.response.body?.close()
            }
        } else {
            save()
        }
    }

    fun cancelDownload() {
        pendingDownload?.response?.body?.close()
        pendingDownload = null
    }

    fun showLinkMenu(url: String) {
        linkMenu = url
    }

    fun closeLinkMenu() {
        linkMenu = null
    }

    fun openExternally(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addCategory(Intent.CATEGORY_BROWSABLE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            getApplication<Application>().startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            toast(R.string.no_app_for_link)
        }
    }

    /** Static markup only: nothing from the failing address is inserted into it. */
    fun errorPage(error: WebRequestError): String {
        val app = getApplication<Application>()
        val isHttpsOnly = error.code == WebRequestError.ERROR_HTTPS_ONLY
        val isUnsafe = error.category == WebRequestError.ERROR_CATEGORY_SECURITY ||
            error.category == WebRequestError.ERROR_CATEGORY_SAFEBROWSING
        val message = app.getString(
            when {
                isHttpsOnly -> R.string.error_https_only
                isUnsafe -> R.string.error_unsafe
                else -> R.string.page_load_error
            },
        )
        // Only HTTPS-only can be bypassed, once, by an explicit tap. Certificate errors cannot.
        val action = if (isHttpsOnly) {
            "<button onclick='document.reloadWithHttpsOnlyException()' style='padding:12px 20px'>" +
                app.getString(R.string.error_continue_http) + "</button>"
        } else {
            ""
        }
        val html = "<!doctype html><meta charset=utf-8>" +
            "<meta name=viewport content='width=device-width'><meta name=color-scheme content='light dark'>" +
            "<body style='font-family:sans-serif;padding:32px'><h3>$message</h3>$action"
        return "data:text/html;charset=utf-8," + Uri.encode(html)
    }

    private fun dismissRequests() {
        prompt?.let {
            prompt = null
            it.respond(it.prompt.dismiss())
        }
        siteRequest?.let {
            siteRequest = null
            it.deny()
        }
        cancelDownload()
        linkMenu = null
    }

    private fun toast(@StringRes message: Int) {
        Toast.makeText(getApplication<Application>(), message, Toast.LENGTH_SHORT).show()
    }

    override fun onCleared() {
        dismissRequests()
        tabs.forEach { it.session.close() }
    }

    private companion object {
        const val BLOCKER_TIMEOUT_MS = 20_000L
    }
}
