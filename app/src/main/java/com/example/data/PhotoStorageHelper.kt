package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class PhotoStorageHelper(private val context: Context) {

    private val photosDir: File
        get() = File(context.filesDir, "product_photos").apply {
            if (!exists()) mkdirs()
        }

    suspend fun copyPickerUriToInternalStorage(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val destFile = File(photosDir, "footwear_${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            destFile.absolutePath
        }.getOrNull()
    }

    suspend fun deletePhotoFile(path: String?) = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext
        runCatching {
            val file = File(path)
            if (file.exists() && file.parentFile?.absolutePath == photosDir.absolutePath) {
                file.delete()
            }
        }
    }
}
