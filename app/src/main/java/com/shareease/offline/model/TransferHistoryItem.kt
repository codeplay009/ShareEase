package com.shareease.offline.model

enum class TransferDirection {
    Sent,
    Received,
}

data class TransferHistoryItem(
    val id: Long,
    val direction: TransferDirection,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val timestamp: Long,
    val peerName: String?,
    val localUri: String? = null,
)
