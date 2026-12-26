package io.github.honghoaibao.pribrowser.browser

import android.net.Uri
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSession.PermissionDelegate

/** Location, camera and microphone are asked each time; other requests are refused. */
class PermissionHandler(private val host: BrowserViewModel) : PermissionDelegate {
    override fun onAndroidPermissionsRequest(
        session: GeckoSession,
        permissions: Array<out String>?,
        callback: PermissionDelegate.Callback,
    ) {
        host.requestAndroidPermissions(permissions.orEmpty().toList()) { granted ->
            if (granted) callback.grant() else callback.reject()
        }
    }

    override fun onContentPermissionRequest(
        session: GeckoSession,
        perm: PermissionDelegate.ContentPermission,
    ): GeckoResult<Int> {
        // Muted autoplay is what animated content relies on; it reveals nothing.
        if (perm.permission == PermissionDelegate.PERMISSION_AUTOPLAY_INAUDIBLE) {
            return GeckoResult.fromValue(PermissionDelegate.ContentPermission.VALUE_ALLOW)
        }
        if (perm.permission != PermissionDelegate.PERMISSION_GEOLOCATION) {
            return GeckoResult.fromValue(PermissionDelegate.ContentPermission.VALUE_DENY)
        }
        val result = GeckoResult<Int>()
        host.requestSitePermission(
            session,
            SiteRequest(
                host = hostOf(perm.uri),
                permission = SitePermission.LOCATION,
                allow = { result.complete(PermissionDelegate.ContentPermission.VALUE_ALLOW) },
                deny = { result.complete(PermissionDelegate.ContentPermission.VALUE_DENY) },
            ),
        )
        return result
    }

    override fun onMediaPermissionRequest(
        session: GeckoSession,
        uri: String,
        video: Array<out PermissionDelegate.MediaSource>?,
        audio: Array<out PermissionDelegate.MediaSource>?,
        callback: PermissionDelegate.MediaCallback,
    ) {
        val camera = video?.firstOrNull()
        val microphone = audio?.firstOrNull()
        val permission = when {
            camera != null && microphone != null -> SitePermission.CAMERA_AND_MICROPHONE
            camera != null -> SitePermission.CAMERA
            microphone != null -> SitePermission.MICROPHONE
            else -> {
                callback.reject()
                return
            }
        }
        host.requestSitePermission(
            session,
            SiteRequest(
                host = hostOf(uri),
                permission = permission,
                allow = { callback.grant(camera, microphone) },
                deny = { callback.reject() },
            ),
        )
    }

    private fun hostOf(uri: String) = Uri.parse(uri).host ?: uri
}
