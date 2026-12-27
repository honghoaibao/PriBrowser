package io.github.honghoaibao.pribrowser

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import io.github.honghoaibao.pribrowser.browser.BrowserViewModel
import io.github.honghoaibao.pribrowser.browser.UrlResolver
import io.github.honghoaibao.pribrowser.ui.BrowserScreen
import io.github.honghoaibao.pribrowser.ui.PriBrowserTheme

class MainActivity : ComponentActivity() {
    private val viewModel: BrowserViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PriBrowserTheme {
                BrowserScreen(viewModel)
            }
        }
        if (savedInstanceState == null) openFromIntent(intent)
    }

    // Dark mode changes are handled without recreating the activity, so the system
    // bar icon colors have to be refreshed here.
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        enableEdgeToEdge()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openFromIntent(intent)
    }

    /** Opens links sent by other apps. The activity is exported, so only web URLs are accepted. */
    private fun openFromIntent(intent: Intent) {
        if (intent.action != Intent.ACTION_VIEW) return
        // Reopening from recents must not load the same link again.
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        val url = intent.dataString ?: return
        if (UrlResolver.isWebUrl(url)) viewModel.newTab(url = url)
    }
}
