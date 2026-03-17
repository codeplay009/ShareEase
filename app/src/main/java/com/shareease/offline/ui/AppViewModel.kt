package com.shareease.offline.ui

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.shareease.offline.installer.ApkInstaller
import com.shareease.offline.model.ConnectionRequest
import com.shareease.offline.model.EndpointItem
import com.shareease.offline.model.InstalledAppItem
import com.shareease.offline.model.ScreenMode
import com.shareease.offline.model.TransferDirection
import com.shareease.offline.model.TransferHistoryItem
import com.shareease.offline.model.TransferMetadata
import com.shareease.offline.model.TransferStage
import com.shareease.offline.model.UiState
import com.shareease.offline.nearby.NearbyEventListener
import com.shareease.offline.nearby.NearbyManager
import com.shareease.offline.storage.InstalledAppShareHelper
import com.shareease.offline.storage.PickedFileDescriptor
import com.shareease.offline.storage.ReceivedFileOpener
import com.shareease.offline.storage.ReceivedFileSaver
import com.shareease.offline.storage.TransferHistoryStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class AppViewModel(
    private val appContext: Context,
) : ViewModel(), NearbyEventListener {

    private val nearbyManager = NearbyManager(appContext, this)
    private val fileSaver = ReceivedFileSaver(appContext)
    private val installedAppShareHelper = InstalledAppShareHelper(appContext)
    private val transferHistoryStore = TransferHistoryStore(appContext)

    private val _uiState = MutableStateFlow(
        UiState(recentTransfers = transferHistoryStore.load()),
    )
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var pendingFileUri: Uri? = null
    private var pendingOutgoingMetadata: TransferMetadata? = null
    private var lastModeAction: (() -> Unit)? = null

    fun prepareSendMode() {
        lastModeAction = ::enterSendMode
        _uiState.update {
            it.copy(
                screenMode = ScreenMode.HOME,
                stage = TransferStage.RequestingPermissions,
                errorMessage = null,
                statusMessage = "Grant permissions to start sender mode",
            )
        }
    }

    fun prepareReceiveMode() {
        lastModeAction = ::enterReceiveMode
        _uiState.update {
            it.copy(
                screenMode = ScreenMode.HOME,
                stage = TransferStage.RequestingPermissions,
                errorMessage = null,
                statusMessage = "Grant permissions to start receiver mode",
            )
        }
    }

    fun enterSendMode() {
        lastModeAction = ::enterSendMode
        _uiState.update {
            it.copy(
                screenMode = ScreenMode.SEND,
                stage = TransferStage.Discovering,
                discoveredEndpoints = emptyList(),
                showingInstalledApps = false,
                recentTransfers = uiState.value.recentTransfers,
                connectedEndpointName = null,
                incomingConnectionRequest = null,
                selectedFile = null,
                pendingIncomingMetadata = null,
                lastSavedFile = null,
                transferProgress = 0,
                transferBytes = 0L,
                transferTotalBytes = 0L,
                statusMessage = "Looking for nearby receivers",
                errorMessage = null,
            )
        }
        nearbyManager.startDiscovery()
    }

    fun enterReceiveMode() {
        lastModeAction = ::enterReceiveMode
        _uiState.update {
            it.copy(
                screenMode = ScreenMode.RECEIVE,
                stage = TransferStage.Advertising,
                discoveredEndpoints = emptyList(),
                showingInstalledApps = false,
                recentTransfers = uiState.value.recentTransfers,
                connectedEndpointName = null,
                incomingConnectionRequest = null,
                selectedFile = null,
                pendingIncomingMetadata = null,
                lastSavedFile = null,
                transferProgress = 0,
                transferBytes = 0L,
                transferTotalBytes = 0L,
                statusMessage = "Waiting for a sender",
                errorMessage = null,
            )
        }
        nearbyManager.startAdvertising()
    }

    fun onPermissionsResult(granted: Boolean) {
        if (granted) {
            lastModeAction?.invoke()
        } else {
            _uiState.update {
                it.copy(
                    stage = TransferStage.Failed,
                    errorMessage = "Nearby permissions are required before discovery or advertising can start.",
                )
            }
        }
    }

    fun connectToEndpoint(endpoint: EndpointItem) {
        _uiState.update {
            it.copy(
                stage = TransferStage.Connecting,
                connectedEndpointName = endpoint.name,
                statusMessage = "Connecting to ${endpoint.name}",
                errorMessage = null,
            )
        }
        nearbyManager.requestConnection(endpoint.id, endpoint.name)
    }

    fun acceptIncomingConnection() {
        val request = uiState.value.incomingConnectionRequest ?: return
        _uiState.update {
            it.copy(
                stage = TransferStage.Connecting,
                statusMessage = "Accepting ${request.endpointName}",
                errorMessage = null,
            )
        }
        nearbyManager.acceptConnection(request.endpointId, request.endpointName)
    }

    fun rejectIncomingConnection() {
        val request = uiState.value.incomingConnectionRequest ?: return
        nearbyManager.rejectConnection(request.endpointId)
        _uiState.update {
            it.copy(
                incomingConnectionRequest = null,
                stage = TransferStage.Advertising,
                statusMessage = "Connection rejected",
            )
        }
    }

    fun onFileSelected(uri: Uri, descriptor: PickedFileDescriptor) {
        _uiState.update { it.copy(showingInstalledApps = false) }
        pendingFileUri = uri
        val metadata = TransferMetadata(
            fileName = descriptor.displayName,
            mimeType = descriptor.mimeType,
            fileSize = descriptor.sizeBytes,
        )
        pendingOutgoingMetadata = metadata
        _uiState.update {
            it.copy(
                selectedFile = metadata,
                stage = TransferStage.AwaitingReceiverDecision,
                transferProgress = 0,
                transferBytes = 0L,
                transferTotalBytes = metadata.fileSize,
                statusMessage = "Waiting for receiver approval",
                errorMessage = null,
            )
        }
        nearbyManager.sendMetadata(metadata)
    }

    fun showInstalledApps() {
        _uiState.update {
            it.copy(
                installedApps = installedAppShareHelper.listShareableApps(),
                showingInstalledApps = true,
                errorMessage = null,
                statusMessage = "Choose an installed app to share",
            )
        }
    }

    fun hideInstalledApps() {
        _uiState.update { it.copy(showingInstalledApps = false) }
    }

    fun shareInstalledApp(app: InstalledAppItem) {
        runCatching {
            installedAppShareHelper.buildShareableApk(app)
        }.onSuccess { sharedApp ->
            val warning = if (app.hasSplitApks) {
                "Sharing base APK only. Some apps installed with split APKs may not reinstall fully."
            } else {
                null
            }
            _uiState.update { state ->
                state.copy(
                    errorMessage = warning,
                    statusMessage = if (warning == null) "Prepared ${app.appName} for sharing" else null,
                )
            }
            onFileSelected(sharedApp.uri, sharedApp.descriptor)
        }.onFailure { error ->
            _uiState.update {
                it.copy(errorMessage = error.message ?: "Could not prepare the installed app for sharing")
            }
        }
    }

    fun acceptIncomingTransfer() {
        nearbyManager.sendTransferDecision(accepted = true)
        _uiState.update {
            val metadata = it.pendingIncomingMetadata
            it.copy(
                stage = TransferStage.Transferring,
                transferProgress = 0,
                transferBytes = 0L,
                transferTotalBytes = metadata?.fileSize ?: 0L,
                statusMessage = "Receiving file",
                errorMessage = null,
            )
        }
    }

    fun rejectIncomingTransfer() {
        nearbyManager.sendTransferDecision(accepted = false)
        _uiState.update {
            it.copy(
                pendingIncomingMetadata = null,
                stage = TransferStage.Connected,
                statusMessage = "Transfer rejected",
                errorMessage = null,
            )
        }
    }

    fun retryLastAction() {
        when (uiState.value.screenMode) {
            ScreenMode.SEND -> enterSendMode()
            ScreenMode.RECEIVE -> enterReceiveMode()
            ScreenMode.HOME -> goHome()
        }
    }

    fun disconnect() {
        nearbyManager.disconnect()
        clearTransferSession()
        _uiState.update {
            it.copy(
                connectedEndpointName = null,
                discoveredEndpoints = emptyList(),
                showingInstalledApps = false,
                incomingConnectionRequest = null,
                stage = TransferStage.Idle,
                statusMessage = "Disconnected",
                errorMessage = null,
            )
        }
    }

    fun goHome() {
        nearbyManager.cleanup()
        clearTransferSession()
        _uiState.value = UiState(recentTransfers = transferHistoryStore.load())
    }

    fun installReceivedApk() {
        val savedFile = uiState.value.lastSavedFile ?: return
        ApkInstaller.install(appContext, savedFile.uri).onFailure { error ->
            _uiState.update {
                it.copy(errorMessage = error.message ?: "Could not launch package installer")
            }
        }
    }

    fun openReceivedFile() {
        val savedFile = uiState.value.lastSavedFile ?: return
        ReceivedFileOpener.open(appContext, savedFile.uri, savedFile.mimeType).onFailure { error ->
            _uiState.update {
                it.copy(errorMessage = error.message ?: "Could not open received file")
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    override fun onStatus(message: String) {
        _uiState.update { it.copy(statusMessage = message, errorMessage = null) }
    }

    override fun onError(message: String) {
        _uiState.update {
            it.copy(
                stage = TransferStage.Failed,
                errorMessage = message,
            )
        }
    }

    override fun onEndpointFound(endpoint: EndpointItem) {
        _uiState.update {
            if (it.discoveredEndpoints.any { existing -> existing.id == endpoint.id }) {
                it
            } else {
                it.copy(discoveredEndpoints = it.discoveredEndpoints + endpoint)
            }
        }
    }

    override fun onEndpointLost(endpointId: String) {
        _uiState.update {
            it.copy(discoveredEndpoints = it.discoveredEndpoints.filterNot { endpoint -> endpoint.id == endpointId })
        }
    }

    override fun onConnectionRequested(endpointId: String, endpointName: String) {
        if (uiState.value.screenMode == ScreenMode.SEND) {
            nearbyManager.acceptConnection(endpointId, endpointName)
            return
        }

        _uiState.update {
            it.copy(
                incomingConnectionRequest = ConnectionRequest(endpointId, endpointName),
                statusMessage = "$endpointName wants to connect",
                errorMessage = null,
            )
        }
    }

    override fun onConnected(endpointId: String, endpointName: String) {
        _uiState.update {
            it.copy(
                connectedEndpointName = endpointName,
                incomingConnectionRequest = null,
                stage = TransferStage.Connected,
                statusMessage = "Connected to $endpointName",
                errorMessage = null,
            )
        }
    }

    override fun onDisconnected() {
        clearTransferSession()
        _uiState.update {
            it.copy(
                connectedEndpointName = null,
                pendingIncomingMetadata = null,
                stage = TransferStage.Failed,
                errorMessage = "Connection lost",
            )
        }
    }

    override fun onMetadataReceived(metadata: TransferMetadata) {
        _uiState.update {
            it.copy(
                pendingIncomingMetadata = metadata,
                transferProgress = 0,
                transferBytes = 0L,
                transferTotalBytes = metadata.fileSize,
                stage = TransferStage.ReceivingMetadata,
                statusMessage = "Incoming file offer received",
                errorMessage = null,
            )
        }
    }

    override fun onTransferDecisionReceived(accepted: Boolean) {
        if (accepted) {
            val fileUri = pendingFileUri ?: return
            _uiState.update {
                it.copy(
                    stage = TransferStage.Transferring,
                    transferProgress = 0,
                    transferBytes = 0L,
                    transferTotalBytes = pendingOutgoingMetadata?.fileSize ?: 0L,
                    statusMessage = "Receiver accepted. Sending file",
                    errorMessage = null,
                )
            }
            runCatching {
                nearbyManager.sendFilePayload(appContext.contentResolver, fileUri)
            }.onFailure { error ->
                onError(error.message ?: "Could not open selected file")
            }
        } else {
            _uiState.update {
                it.copy(
                    stage = TransferStage.Connected,
                    statusMessage = "Receiver rejected the transfer",
                    errorMessage = null,
                )
            }
        }
    }

    override fun onIncomingFilePayload(payloadId: Long) = Unit

    override fun onPayloadProgress(payloadId: Long, bytesTransferred: Long, totalBytes: Long) {
        if (totalBytes <= 0) return
        _uiState.update {
            it.copy(
                stage = TransferStage.Transferring,
                transferBytes = bytesTransferred,
                transferTotalBytes = totalBytes,
                transferProgress = ((bytesTransferred * 100) / totalBytes).toInt().coerceIn(0, 100),
            )
        }
    }

    override fun onPayloadCompleted(payloadId: Long, payloadUri: Uri?) {
        if (uiState.value.screenMode == ScreenMode.RECEIVE) {
            val metadata = uiState.value.pendingIncomingMetadata
            if (metadata == null || payloadUri == null) {
                onError("Received file payload without metadata")
                return
            }

            runCatching {
                fileSaver.saveIncomingFile(
                    sourceUri = payloadUri,
                    descriptor = PickedFileDescriptor(
                        displayName = metadata.fileName,
                        mimeType = metadata.mimeType,
                        sizeBytes = metadata.fileSize,
                    ),
                )
            }.onSuccess { savedFile ->
                recordTransfer(
                    direction = TransferDirection.Received,
                    fileName = metadata.fileName,
                    mimeType = metadata.mimeType,
                    sizeBytes = metadata.fileSize,
                    peerName = uiState.value.connectedEndpointName,
                    localUri = savedFile.uri.toString(),
                )
                _uiState.update {
                    it.copy(
                        stage = TransferStage.Completed,
                        pendingIncomingMetadata = null,
                        lastSavedFile = savedFile,
                        transferProgress = 100,
                        transferBytes = metadata.fileSize,
                        transferTotalBytes = metadata.fileSize,
                        statusMessage = "File saved successfully",
                        errorMessage = null,
                    )
                }
            }.onFailure { error ->
                onError(error.message ?: "Could not save received file")
            }
        } else {
            val totalSize = pendingOutgoingMetadata?.fileSize ?: uiState.value.transferTotalBytes
            val metadata = pendingOutgoingMetadata
            if (metadata != null) {
                recordTransfer(
                    direction = TransferDirection.Sent,
                    fileName = metadata.fileName,
                    mimeType = metadata.mimeType,
                    sizeBytes = metadata.fileSize,
                    peerName = uiState.value.connectedEndpointName,
                    localUri = null,
                )
            }
            _uiState.update {
                it.copy(
                    stage = TransferStage.Completed,
                    transferProgress = 100,
                    transferBytes = totalSize,
                    transferTotalBytes = totalSize,
                    statusMessage = "Transfer completed",
                    errorMessage = null,
                )
            }
        }
    }

    override fun onPayloadFailed(payloadId: Long) {
        onError("File transfer failed")
    }

    override fun onCleared() {
        nearbyManager.cleanup()
        super.onCleared()
    }

    private fun clearTransferSession() {
        pendingFileUri = null
        pendingOutgoingMetadata = null
    }

    private fun recordTransfer(
        direction: TransferDirection,
        fileName: String,
        mimeType: String,
        sizeBytes: Long,
        peerName: String?,
        localUri: String?,
    ) {
        val updatedHistory = listOf(
            TransferHistoryItem(
                id = SystemClock.elapsedRealtimeNanos(),
                direction = direction,
                fileName = fileName,
                mimeType = mimeType,
                sizeBytes = sizeBytes,
                timestamp = System.currentTimeMillis(),
                peerName = peerName,
                localUri = localUri,
            ),
        ) + uiState.value.recentTransfers
        transferHistoryStore.save(updatedHistory)
        _uiState.update { it.copy(recentTransfers = updatedHistory.take(20)) }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AppViewModel(context) as T
                }
            }
        }
    }
}
