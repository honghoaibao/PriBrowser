package io.github.honghoaibao.pribrowser.browser

import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.WebResponse

/** A page dialog waiting for the user. It is answered at most once. */
class ActivePrompt(
    val prompt: GeckoSession.PromptDelegate.BasePrompt,
    private val result: GeckoResult<GeckoSession.PromptDelegate.PromptResponse>,
) {
    fun respond(response: GeckoSession.PromptDelegate.PromptResponse) {
        result.complete(response)
    }
}

enum class SitePermission { LOCATION, CAMERA, MICROPHONE, CAMERA_AND_MICROPHONE }

/** A website asking for a sensitive capability. */
class SiteRequest(
    val host: String,
    val permission: SitePermission,
    val allow: () -> Unit,
    val deny: () -> Unit,
)

/** Android runtime permissions the app needs before it can continue. */
class AndroidPermissionRequest(
    val permissions: List<String>,
    val onResult: (granted: Boolean) -> Unit,
)

class PendingDownload(val fileName: String, val response: WebResponse)
