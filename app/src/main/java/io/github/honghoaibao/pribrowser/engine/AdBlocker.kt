package io.github.honghoaibao.pribrowser.engine

import android.util.Log
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.WebExtensionController

/** Installs and switches the uBlock Origin copy that the build bundles into the APK assets. */
object AdBlocker {
    private const val TAG = "AdBlocker"
    private const val EXTENSION_ID = "uBlock0@raymondhill.net"
    private const val EXTENSION_URI = "resource://android/assets/ublock/"

    private var extension: WebExtension? = null

    /** Page where filter lists are managed. */
    val dashboardUrl: String?
        get() = extension?.metaData?.optionsPageUrl

    /**
     * Installs or upgrades the extension, lets it run in private tabs and applies the
     * user's choice. Callbacks run on the calling (main) thread.
     */
    fun install(
        runtime: GeckoRuntime,
        enabled: Boolean,
        onReady: (dashboardUrl: String?) -> Unit,
        onError: () -> Unit,
    ) {
        val fail = { error: Throwable? ->
            Log.e(TAG, "Failed to set up uBlock Origin", error)
            onError()
        }
        val controller = runtime.webExtensionController
        controller.ensureBuiltIn(EXTENSION_URI, EXTENSION_ID).accept(
            { installed ->
                if (installed == null) {
                    fail(null)
                } else {
                    controller.setAllowedInPrivateBrowsing(installed, true).accept(
                        { updated ->
                            extension = updated ?: installed
                            setEnabled(runtime, enabled, onDone = { onReady(dashboardUrl) }, onError = onError)
                        },
                        { fail(it) },
                    )
                }
            },
            { fail(it) },
        )
    }

    fun setEnabled(runtime: GeckoRuntime, enabled: Boolean, onDone: () -> Unit, onError: () -> Unit) {
        val current = extension
        if (current == null) {
            onError()
            return
        }
        val controller = runtime.webExtensionController
        val source = WebExtensionController.EnableSource.APP
        val result = if (enabled) controller.enable(current, source) else controller.disable(current, source)
        result.accept(
            { updated ->
                extension = updated ?: current
                onDone()
            },
            { error ->
                Log.e(TAG, "Failed to switch uBlock Origin", error)
                onError()
            },
        )
    }
}
