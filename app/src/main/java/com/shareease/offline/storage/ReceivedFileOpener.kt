package com.shareease.offline.storage

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

object ReceivedFileOpener {

    fun open(context: Context, uri: Uri, mimeType: String): Result<Unit> {
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
        }.recoverCatching { error ->
            if (error is ActivityNotFoundException) {
                throw IllegalStateException("No app was found to open this file type.")
            } else {
                throw error
            }
        }
    }
}
