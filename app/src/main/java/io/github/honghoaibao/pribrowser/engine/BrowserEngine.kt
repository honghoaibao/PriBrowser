package io.github.honghoaibao.pribrowser.engine

import android.content.Context
import androidx.annotation.MainThread
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings

/**
 * Owns the single [GeckoRuntime] of the app process and its privacy defaults.
 *
 * The runtime is created lazily, not in Application.onCreate, because Gecko's
 * child processes also run the Application class.
 */
object BrowserEngine {
    private var runtime: GeckoRuntime? = null

    @MainThread
    fun runtime(context: Context): GeckoRuntime =
        runtime ?: GeckoRuntime.create(context.applicationContext, settings()).also { runtime = it }

    private fun settings(): GeckoRuntimeSettings {
        val contentBlocking = ContentBlocking.Settings.Builder()
            .antiTracking(ContentBlocking.AntiTracking.STRICT)
            .safeBrowsing(ContentBlocking.SafeBrowsing.DEFAULT)
            .cookieBehavior(ContentBlocking.CookieBehavior.ACCEPT_FIRST_PARTY_AND_ISOLATE_OTHERS)
            .enhancedTrackingProtectionLevel(ContentBlocking.EtpLevel.STRICT)
            .build()

        return GeckoRuntimeSettings.Builder()
            .contentBlocking(contentBlocking)
            .allowInsecureConnections(GeckoRuntimeSettings.HTTPS_ONLY)
            .globalPrivacyControlEnabled(true)
            .aboutConfigEnabled(false)
            .remoteDebuggingEnabled(false)
            .consoleOutput(false)
            .build()
    }
}
