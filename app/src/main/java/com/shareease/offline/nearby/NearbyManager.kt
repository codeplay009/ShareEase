package com.shareease.offline.nearby

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsClient
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import com.shareease.offline.model.EndpointItem
import com.shareease.offline.model.TransferMetadata
import com.shareease.offline.transfer.IncomingMessage
import com.shareease.offline.transfer.TransferProtocol
import java.io.FileNotFoundException

class NearbyManager(
    context: Context,
    private val listener: NearbyEventListener,
) {
    private val appContext = context.applicationContext
    private val connectionsClient: ConnectionsClient = Nearby.getConnectionsClient(appContext)
    private val serviceId = appContext.packageName
    private val localEndpointName = android.os.Build.MODEL ?: "Android Device"

    private var connectedEndpointId: String? = null
    private var connectedEndpointName: String? = null
    private val incomingFilePayloads = mutableMapOf<Long, Payload>()
    private var openFileDescriptor: ParcelFileDescriptor? = null

    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, connectionInfo: ConnectionInfo) {
            listener.onConnectionRequested(endpointId, connectionInfo.endpointName)
        }

        override fun onConnectionResult(
            endpointId: String,
            resolution: ConnectionResolution,
        ) {
            if (resolution.status.isSuccess) {
                connectedEndpointId = endpointId
                stopAdvertising()
                stopDiscovery()
                listener.onConnected(endpointId, connectedEndpointName ?: endpointId)
            } else {
                listener.onError(resolution.status.statusMessage ?: "Connection failed")
            }
        }

        override fun onDisconnected(endpointId: String) {
            connectedEndpointId = null
            connectedEndpointName = null
            listener.onDisconnected()
        }
    }

    private val discoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            listener.onEndpointFound(EndpointItem(endpointId, info.endpointName))
        }

        override fun onEndpointLost(endpointId: String) {
            listener.onEndpointLost(endpointId)
        }
    }

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            when (payload.type) {
                Payload.Type.BYTES -> {
                    val bytes = payload.asBytes() ?: return
                    when (val incoming = TransferProtocol.parseBytes(bytes)) {
                        is IncomingMessage.Control -> {
                            listener.onTransferDecisionReceived(incoming.action == TransferProtocol.ACTION_ACCEPT)
                        }

                        is IncomingMessage.Metadata -> {
                            listener.onMetadataReceived(incoming.metadata)
                        }

                        null -> listener.onError("Unknown control message received")
                    }
                }

                Payload.Type.FILE -> {
                    incomingFilePayloads[payload.id] = payload
                    listener.onIncomingFilePayload(payload.id)
                }
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            when (update.status) {
                PayloadTransferUpdate.Status.IN_PROGRESS -> listener.onPayloadProgress(
                    payloadId = update.payloadId,
                    bytesTransferred = update.bytesTransferred,
                    totalBytes = update.totalBytes,
                )

                PayloadTransferUpdate.Status.SUCCESS -> {
                    val payload = incomingFilePayloads.remove(update.payloadId)
                    openFileDescriptor?.close()
                    openFileDescriptor = null
                    listener.onPayloadCompleted(update.payloadId, payload?.asFile()?.asUri())
                }

                PayloadTransferUpdate.Status.FAILURE,
                PayloadTransferUpdate.Status.CANCELED -> {
                    openFileDescriptor?.close()
                    openFileDescriptor = null
                    listener.onPayloadFailed(update.payloadId)
                }
            }
        }
    }

    fun startAdvertising() {
        stopDiscovery()
        connectionsClient.startAdvertising(
            localEndpointName,
            serviceId,
            connectionLifecycleCallback,
            AdvertisingOptions.Builder().setStrategy(Strategy.P2P_POINT_TO_POINT).build(),
        ).addOnSuccessListener {
            listener.onStatus("Advertising for nearby senders")
        }.addOnFailureListener { throwable ->
            listener.onError(throwable.readableMessage())
        }
    }

    fun startDiscovery() {
        stopAdvertising()
        connectionsClient.startDiscovery(
            serviceId,
            discoveryCallback,
            DiscoveryOptions.Builder().setStrategy(Strategy.P2P_POINT_TO_POINT).build(),
        ).addOnSuccessListener {
            listener.onStatus("Discovering nearby receivers")
        }.addOnFailureListener { throwable ->
            listener.onError(throwable.readableMessage())
        }
    }

    fun stopAdvertising() {
        connectionsClient.stopAdvertising()
    }

    fun stopDiscovery() {
        connectionsClient.stopDiscovery()
    }

    fun requestConnection(endpointId: String, endpointName: String) {
        connectedEndpointName = endpointName
        connectionsClient.requestConnection(
            localEndpointName,
            endpointId,
            connectionLifecycleCallback,
        ).addOnFailureListener { throwable ->
            listener.onError(throwable.readableMessage())
        }
    }

    fun acceptConnection(endpointId: String, endpointName: String) {
        connectedEndpointName = endpointName
        connectionsClient.acceptConnection(endpointId, payloadCallback)
            .addOnFailureListener { throwable -> listener.onError(throwable.readableMessage()) }
    }

    fun resolveConnection(endpointId: String, resolution: ConnectionResolution) {
        // No-op for this implementation
    }

    fun rejectConnection(endpointId: String) {
        connectionsClient.rejectConnection(endpointId)
            .addOnFailureListener { throwable -> listener.onError(throwable.readableMessage()) }
    }

    fun sendMetadata(metadata: TransferMetadata) {
        val endpointId = connectedEndpointId ?: return
        connectionsClient.sendPayload(
            endpointId,
            Payload.fromBytes(TransferProtocol.metadataToBytes(metadata)),
        ).addOnFailureListener { throwable ->
            listener.onError(throwable.readableMessage())
        }
    }

    fun sendTransferDecision(accepted: Boolean) {
        val endpointId = connectedEndpointId ?: return
        val action = if (accepted) TransferProtocol.ACTION_ACCEPT else TransferProtocol.ACTION_REJECT
        connectionsClient.sendPayload(
            endpointId,
            Payload.fromBytes(TransferProtocol.controlToBytes(action)),
        ).addOnFailureListener { throwable ->
            listener.onError(throwable.readableMessage())
        }
    }

    fun sendFilePayload(contentResolver: ContentResolver, fileUri: Uri) {
        val endpointId = connectedEndpointId ?: return
        val descriptor = contentResolver.openFileDescriptor(fileUri, "r")
            ?: throw FileNotFoundException("Cannot open selected file")
        openFileDescriptor = descriptor

        connectionsClient.sendPayload(
            endpointId,
            Payload.fromFile(descriptor),
        ).addOnFailureListener { throwable ->
            listener.onError(throwable.readableMessage())
            descriptor.close()
            openFileDescriptor = null
        }
    }

    fun disconnect() {
        connectedEndpointId?.let(connectionsClient::disconnectFromEndpoint)
        connectedEndpointId = null
        connectedEndpointName = null
        stopAdvertising()
        stopDiscovery()
        openFileDescriptor?.close()
        openFileDescriptor = null
    }

    fun cleanup() {
        disconnect()
        connectionsClient.stopAllEndpoints()
    }

    private fun Throwable.readableMessage(): String {
        return when (this) {
            is ApiException -> statusMessage ?: "Nearby API error (${statusCode})"
            else -> message ?: "Unexpected Nearby error"
        }
    }
}
