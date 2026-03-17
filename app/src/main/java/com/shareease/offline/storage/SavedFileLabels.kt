package com.shareease.offline.storage

import com.shareease.offline.model.SavedFile

object SavedFileLabels {
    fun storageHint(savedFile: SavedFile): String {
        return if (savedFile.uri.scheme == "content") {
            "Saved on this device. Use Open File to view it."
        } else {
            "Saved in app storage on this device."
        }
    }
}
