package io.github.honghoaibao.pribrowser.browser

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.mozilla.geckoview.GeckoSession

data class TabState(
    val url: String = "",
    val title: String = "",
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isLoading: Boolean = false,
    val isSecure: Boolean = false,
    val isCrashed: Boolean = false,
    val isDesktopMode: Boolean = false,
    val isFullScreen: Boolean = false,
    /** The start page covers the loaded page until the user navigates or goes back. */
    val isHome: Boolean = false,
)

/** One browser tab. Its session is opened only when the tab is first shown. */
class Tab(val id: Long, val isPrivate: Boolean, session: GeckoSession, val parentId: Long? = null) {
    var session by mutableStateOf(session)
    var state by mutableStateOf(TabState())

    /** Kept apart from [state]: it changes many times per page load. */
    var progress by mutableIntStateOf(0)

    /** Preview for the tab switcher, kept in memory only and never taken of private tabs. */
    var thumbnail by mutableStateOf<Bitmap?>(null)

    /** Address to load once the tab is shown and the ad blocker is ready. */
    var pendingUrl: String? = null
}
