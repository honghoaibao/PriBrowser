package io.github.honghoaibao.pribrowser.downloads

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.webkit.URLUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.mozilla.geckoview.WebResponse
import java.io.File
import java.io.InputStream

/**
 * Saves engine responses to the public Downloads folder. The scope outlives the
 * activity, but a download still stops if Android kills the whole app process.
 */
object Downloader {
    private const val TAG = "Downloader"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun fileName(response: WebResponse): String = FileNames.sanitize(
        URLUtil.guessFileName(
            response.uri,
            response.header("Content-Disposition"),
            response.header("Content-Type")?.substringBefore(';'),
        ),
    )

    /** Below Android 10 the caller must already hold WRITE_EXTERNAL_STORAGE. */
    fun save(context: Context, response: WebResponse, onFinished: (saved: Boolean) -> Unit) {
        val appContext = context.applicationContext
        val name = fileName(response)
        val mimeType = response.header("Content-Type")?.substringBefore(';')
        scope.launch {
            val saved = try {
                response.body?.use { body ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        saveWithMediaStore(appContext, name, mimeType, body)
                    } else {
                        saveToFile(name, body)
                    }
                    true
                } ?: false
            } catch (e: Exception) {
                Log.e(TAG, "Download failed", e)
                false
            }
            withContext(Dispatchers.Main) { onFinished(saved) }
        }
    }

    private fun WebResponse.header(name: String): String? =
        headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value

    @androidx.annotation.RequiresApi(Build.VERSION_CODES.Q)
    private fun saveWithMediaStore(context: Context, name: String, mimeType: String?, body: InputStream) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, name)
            if (mimeType != null) put(MediaStore.Downloads.MIME_TYPE, mimeType)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = checkNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values))
        try {
            checkNotNull(resolver.openOutputStream(uri)).use { body.copyTo(it) }
            resolver.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
    }

    private fun saveToFile(name: String, body: InputStream) {
        val directory = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        directory.mkdirs()
        var target = File(directory, name)
        var index = 1
        while (target.exists()) {
            target = File(directory, "${index++}-$name")
        }
        try {
            target.outputStream().use { body.copyTo(it) }
        } catch (e: Exception) {
            target.delete()
            throw e
        }
    }
}
