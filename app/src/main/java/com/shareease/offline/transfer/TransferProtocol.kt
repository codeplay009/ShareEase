package com.shareease.offline.transfer

import com.shareease.offline.model.TransferMetadata
import org.json.JSONObject

object TransferProtocol {
    private const val TYPE = "type"
    private const val TYPE_METADATA = "metadata"
    private const val TYPE_CONTROL = "control"
    private const val ACTION = "action"
    private const val FILE_NAME = "fileName"
    private const val MIME_TYPE = "mimeType"
    private const val FILE_SIZE = "fileSize"

    const val ACTION_ACCEPT = "accept"
    const val ACTION_REJECT = "reject"

    fun metadataToBytes(metadata: TransferMetadata): ByteArray {
        return JSONObject()
            .put(TYPE, TYPE_METADATA)
            .put(FILE_NAME, metadata.fileName)
            .put(MIME_TYPE, metadata.mimeType)
            .put(FILE_SIZE, metadata.fileSize)
            .toString()
            .encodeToByteArray()
    }

    fun controlToBytes(action: String): ByteArray {
        return JSONObject()
            .put(TYPE, TYPE_CONTROL)
            .put(ACTION, action)
            .toString()
            .encodeToByteArray()
    }

    fun parseBytes(bytes: ByteArray): IncomingMessage? {
        val json = runCatching { JSONObject(bytes.decodeToString()) }.getOrNull() ?: return null
        return when (json.optString(TYPE)) {
            TYPE_METADATA -> IncomingMessage.Metadata(
                TransferMetadata(
                    fileName = json.optString(FILE_NAME),
                    mimeType = json.optString(MIME_TYPE, "application/octet-stream"),
                    fileSize = json.optLong(FILE_SIZE),
                ),
            )

            TYPE_CONTROL -> IncomingMessage.Control(json.optString(ACTION))
            else -> null
        }
    }
}

sealed class IncomingMessage {
    data class Metadata(val metadata: TransferMetadata) : IncomingMessage()
    data class Control(val action: String) : IncomingMessage()
}
