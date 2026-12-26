package io.github.honghoaibao.pribrowser.engine

import android.content.Context
import androidx.annotation.MainThread
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings
import org.mozilla.geckoview.StorageController

/**
 * Owns the single [GeckoRuntime] of the app process and its privacy defaults.
 *
 * The runtime is created lazily, not in Application.onCreate, because Gecko's
 * child processes also run the Application class.
 */
object BrowserEngine {
    private var runtime: GeckoRuntime? = null

    @MainThread
    fun runtime(context: Context, httpsOnly: Boolean): GeckoRuntime =
        runtime ?: GeckoRuntime.create(context.applicationContext, settings(httpsOnly)).also { runtime = it }

    @MainThread
    fun setHttpsOnly(enabled: Boolean) {
        runtime?.settings?.setAllowInsecureConnections(connectionLevel(enabled))
    }

    /** Removes cookies, caches, site storage and HTTP logins. Extension data is kept. */
    @MainThread
    fun clearSiteData() {
        val flags = StorageController.ClearFlags.COOKIES or
            StorageController.ClearFlags.NETWORK_CACHE or
            StorageController.ClearFlags.IMAGE_CACHE or
            StorageController.ClearFlags.DOM_STORAGES or
            StorageController.ClearFlags.AUTH_SESSIONS
        runtime?.storageController?.clearData(flags)
    }

    private fun connectionLevel(httpsOnly: Boolean) =
        if (httpsOnly) GeckoRuntimeSettings.HTTPS_ONLY else GeckoRuntimeSettings.ALLOW_ALL

    private fun settings(httpsOnly: Boolean): GeckoRuntimeSettings {
        val contentBlocking = ContentBlocking.Settings.Builder()
            .antiTracking(ContentBlocking.AntiTracking.STRICT)
            .safeBrowsing(ContentBlocking.SafeBrowsing.DEFAULT)
            .cookieBehavior(ContentBlocking.CookieBehavior.ACCEPT_FIRST_PARTY_AND_ISOLATE_OTHERS)
            .enhancedTrackingProtectionLevel(ContentBlocking.EtpLevel.STRICT)
            .build()

        return GeckoRuntimeSettings.Builder()
            .contentBlocking(contentBlocking)
            .allowInsecureConnections(connectionLevel(httpsOnly))
            .globalPrivacyControlEnabled(true)
            .aboutConfigEnabled(false)
            .remoteDebuggingEnabled(false)
            .consoleOutput(false)
            .build()
    }
}
