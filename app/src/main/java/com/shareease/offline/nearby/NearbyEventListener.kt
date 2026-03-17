package com.shareease.offline.nearby

import android.net.Uri
import com.shareease.offline.model.EndpointItem
import com.shareease.offline.model.TransferMetadata

interface NearbyEventListener {
    fun onStatus(message: String)
    fun onError(message: String)
    fun onEndpointFound(endpoint: EndpointItem)
    fun onEndpointLost(endpointId: String)
    fun onConnectionRequested(endpointId: String, endpointName: String)
    fun onConnected(endpointId: String, endpointName: String)
    fun onDisconnected()
    fun onMetadataReceived(metadata: TransferMetadata)
    fun onTransferDecisionReceived(accepted: Boolean)
    fun onIncomingFilePayload(payloadId: Long)
    fun onPayloadProgress(payloadId: Long, bytesTransferred: Long, totalBytes: Long)
    fun onPayloadCompleted(payloadId: Long, payloadUri: Uri?)
    fun onPayloadFailed(payloadId: Long)
}
