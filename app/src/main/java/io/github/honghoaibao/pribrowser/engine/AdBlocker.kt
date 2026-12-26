package io.github.honghoaibao.pribrowser.engine

import android.util.Log
import org.mozilla.geckoview.GeckoRuntime

/** Installs the uBlock Origin copy that the build bundles into the APK assets. */
object AdBlocker {
    private const val TAG = "AdBlocker"
    private const val EXTENSION_ID = "uBlock0@raymondhill.net"
    private const val EXTENSION_URI = "resource://android/assets/ublock/"

    /**
     * Installs or upgrades the extension and lets it run in private tabs.
     * [onReady] receives the URL of the dashboard where filter lists are managed.
     * Callbacks run on the calling (main) thread.
     */
    fun install(
        runtime: GeckoRuntime,
        onReady: (dashboardUrl: String?) -> Unit,
        onError: () -> Unit,
    ) {
        val fail = { error: Throwable? ->
            Log.e(TAG, "Failed to set up uBlock Origin", error)
            onError()
        }
        val controller = runtime.webExtensionController
        controller.ensureBuiltIn(EXTENSION_URI, EXTENSION_ID).accept(
            { extension ->
                if (extension == null) {
                    fail(null)
                } else {
                    controller.setAllowedInPrivateBrowsing(extension, true).accept(
                        { onReady(extension.metaData?.optionsPageUrl) },
                        { fail(it) },
                    )
                }
            },
            { fail(it) },
        )
    }
}
