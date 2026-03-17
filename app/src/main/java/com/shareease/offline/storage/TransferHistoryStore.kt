package com.shareease.offline.storage

import android.content.Context
import com.shareease.offline.model.TransferDirection
import com.shareease.offline.model.TransferHistoryItem
import org.json.JSONArray
import org.json.JSONObject

class TransferHistoryStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): List<TransferHistoryItem> {
        val raw = preferences.getString(KEY_HISTORY, null) ?: return emptyList()
        val array = runCatching { JSONArray(raw) }.getOrElse { return emptyList() }
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                add(
                    TransferHistoryItem(
                        id = item.optLong("id"),
                        direction = if (item.optString("direction") == "received") {
                            TransferDirection.Received
                        } else {
                            TransferDirection.Sent
                        },
                        fileName = item.optString("fileName"),
                        mimeType = item.optString("mimeType", "application/octet-stream"),
                        sizeBytes = item.optLong("sizeBytes"),
                        timestamp = item.optLong("timestamp"),
                        peerName = item.optString("peerName").ifBlank { null },
                        localUri = item.optString("localUri").ifBlank { null },
                    ),
                )
            }
        }
    }

    fun save(items: List<TransferHistoryItem>) {
        val array = JSONArray()
        items.take(MAX_ITEMS).forEach { entry ->
            array.put(
                JSONObject()
                    .put("id", entry.id)
                    .put("direction", if (entry.direction == TransferDirection.Received) "received" else "sent")
                    .put("fileName", entry.fileName)
                    .put("mimeType", entry.mimeType)
                    .put("sizeBytes", entry.sizeBytes)
                    .put("timestamp", entry.timestamp)
                    .put("peerName", entry.peerName.orEmpty())
                    .put("localUri", entry.localUri.orEmpty()),
            )
        }
        preferences.edit().putString(KEY_HISTORY, array.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "shareease_transfer_history"
        private const val KEY_HISTORY = "history"
        private const val MAX_ITEMS = 20
    }
}
