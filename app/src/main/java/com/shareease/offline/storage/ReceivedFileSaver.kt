package com.shareease.offline.storage

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.shareease.offline.model.SavedFile
import java.io.File

class ReceivedFileSaver(private val context: Context) {

    fun saveIncomingFile(sourceUri: Uri, descriptor: PickedFileDescriptor): SavedFile {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                saveToMediaStore(sourceUri, descriptor)
            }.getOrElse {
                saveToAppExternalDownloads(sourceUri, descriptor)
            }
        } else {
            saveToAppExternalDownloads(sourceUri, descriptor)
        }
    }

    private fun saveToMediaStore(sourceUri: Uri, descriptor: PickedFileDescriptor): SavedFile {
        val resolver = context.contentResolver
        val mimeType = descriptor.mimeType.ifBlank { "application/octet-stream" }
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, descriptor.displayName)
            put(MediaStore.Downloads.MIME_TYPE, mimeType)
            put(MediaStore.Downloads.IS_PENDING, 1)
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + File.separator + "ShareEase")
        }

        val destinationUri = requireNotNull(
            resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values),
        ) { "Could not create a Downloads entry" }

        try {
            resolver.openInputStream(sourceUri).use { input ->
                resolver.openOutputStream(destinationUri).use { output ->
                    requireNotNull(input) { "Could not read incoming file" }
                    requireNotNull(output) { "Could not write destination file" }
                    input.copyTo(output)
                }
            }

            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(destinationUri, values, null, null)
        } catch (error: Throwable) {
            resolver.delete(destinationUri, null, null)
            throw error
        }

        return SavedFile(
            uri = destinationUri,
            displayName = descriptor.displayName,
            mimeType = mimeType,
            sizeBytes = descriptor.sizeBytes,
        )
    }

    private fun saveToAppExternalDownloads(sourceUri: Uri, descriptor: PickedFileDescriptor): SavedFile {
        val downloadsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        val outputFile = File(downloadsDir, descriptor.displayName)
        val mimeType = descriptor.mimeType.ifBlank { "application/octet-stream" }

        context.contentResolver.openInputStream(sourceUri).use { input ->
            outputFile.outputStream().use { output ->
                requireNotNull(input) { "Could not read incoming file" }
                input.copyTo(output)
            }
        }

        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outputFile,
        )

        return SavedFile(
            uri = contentUri,
            displayName = descriptor.displayName,
            mimeType = mimeType,
            sizeBytes = descriptor.sizeBytes,
        )
    }
}
