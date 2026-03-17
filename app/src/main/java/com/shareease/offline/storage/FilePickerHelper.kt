package com.shareease.offline.storage

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import java.text.DecimalFormat

data class PickedFileDescriptor(
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
)

object FilePickerHelper {

    fun describeUri(contentResolver: ContentResolver, uri: Uri): PickedFileDescriptor {
        var name = "shared_file"
        var size = 0L

        contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIndex >= 0) name = cursor.getString(nameIndex) ?: name
                if (sizeIndex >= 0) size = cursor.getLong(sizeIndex)
            }
        }

        return PickedFileDescriptor(
            displayName = name,
            mimeType = contentResolver.getType(uri) ?: "application/octet-stream",
            sizeBytes = size,
        )
    }

    fun formatSize(sizeBytes: Long): String {
        if (sizeBytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB")
        var value = sizeBytes.toDouble()
        var index = 0
        while (value >= 1024 && index < units.lastIndex) {
            value /= 1024
            index++
        }
        return "${DecimalFormat("#,##0.#").format(value)} ${units[index]}"
    }
}
