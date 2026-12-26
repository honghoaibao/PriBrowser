package io.github.honghoaibao.pribrowser.engine

import android.util.Log
import org.mozilla.geckoview.GeckoRuntime

/** Installs the uBlock Origin copy that the build bundles into the APK assets. */
object AdBlocker {
    private const val TAG = "AdBlocker"
    private const val EXTENSION_ID = "uBlock0@raymondhill.net"
    private const val EXTENSION_URI = "resource://android/assets/ublock/"

    /**
     * Installs or upgrades the extension. [onReady] receives the URL of the
     * extension's dashboard, where filter lists are managed.
     * Callbacks run on the calling (main) thread.
     */
    fun install(
        runtime: GeckoRuntime,
        onReady: (dashboardUrl: String?) -> Unit,
        onError: () -> Unit,
    ) {
        runtime.webExtensionController
            .ensureBuiltIn(EXTENSION_URI, EXTENSION_ID)
            .accept(
                { extension -> onReady(extension?.metaData?.optionsPageUrl) },
                { error ->
                    Log.e(TAG, "Failed to install uBlock Origin", error)
                    onError()
                },
            )
    }
}
