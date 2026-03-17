package com.shareease.offline.installer

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

object ApkInstaller {

    fun install(context: Context, uri: Uri): Result<Unit> {
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
        }.recoverCatching { error ->
            if (error is ActivityNotFoundException) {
                throw IllegalStateException("No package installer was found on this device.")
            } else {
                throw error
            }
        }
    }
}
