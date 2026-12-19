package com.example.ui

import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.webkit.MimeTypeMap
import android.widget.Toast
import com.example.R
import java.io.File
import java.io.FileOutputStream

object MyStyleDownloadHelper {

    fun enqueueHttpDownload(
        context: Context,
        url: String,
        mimeType: String?,
        userAgent: String?,
    ) {
        try {
            val fileName = Uri.parse(url).lastPathSegment
                ?.takeIf { it.isNotBlank() }
                ?: "mystyle_${System.currentTimeMillis()}"
            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setMimeType(mimeType)
                if (!userAgent.isNullOrBlank()) {
                    addRequestHeader("User-Agent", userAgent)
                }
                setTitle(fileName)
                setDescription(context.getString(R.string.app_name))
                setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED,
                )
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            }
            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
            manager?.enqueue(request)
            Toast.makeText(context, R.string.download_started, Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(context, R.string.download_failed, Toast.LENGTH_SHORT).show()
        }
    }

    fun saveBase64File(
        context: Context,
        base64Data: String,
        rawFileName: String?,
        mimeType: String?,
    ) {
        try {
            val resolvedMime = mimeType?.takeIf { it.isNotBlank() } ?: "image/png"
            val ext = MimeTypeMap.getSingleton()
                .getExtensionFromMimeType(resolvedMime)
                ?: "png"
            val safeName = sanitizeFileName(rawFileName, ext)
            val pureBase64 = base64Data.substringAfter(",", base64Data)
            val bytes = Base64.decode(pureBase64, Base64.DEFAULT)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                    put(MediaStore.Downloads.MIME_TYPE, resolvedMime)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("Insert failed")
                resolver.openOutputStream(uri)?.use { it.write(bytes) } ?: error("Stream failed")
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } else {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                    ?: context.filesDir
                if (!dir.exists()) dir.mkdirs()
                FileOutputStream(File(dir, safeName)).use { it.write(bytes) }
            }

            Toast.makeText(context, R.string.photo_saved, Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(context, R.string.download_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private fun sanitizeFileName(raw: String?, fallbackExt: String): String {
        val cleaned = raw.orEmpty()
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .trim('_')
        return if (cleaned.isNotBlank()) cleaned else "mystyle_${System.currentTimeMillis()}.$fallbackExt"
    }
}
