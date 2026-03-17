package com.shareease.offline.model

import android.net.Uri

enum class ScreenMode {
    HOME,
    SEND,
    RECEIVE,
}

enum class TransferStage {
    Idle,
    RequestingPermissions,
    Advertising,
    Discovering,
    Connecting,
    Connected,
    WaitingForFile,
    ReceivingMetadata,
    AwaitingReceiverDecision,
    Transferring,
    Completed,
    Failed,
}

data class EndpointItem(
    val id: String,
    val name: String,
)

data class ConnectionRequest(
    val endpointId: String,
    val endpointName: String,
)

data class TransferMetadata(
    val fileName: String,
    val mimeType: String,
    val fileSize: Long,
)

data class SavedFile(
    val uri: Uri,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
)

data class UiState(
    val screenMode: ScreenMode = ScreenMode.HOME,
    val stage: TransferStage = TransferStage.Idle,
    val discoveredEndpoints: List<EndpointItem> = emptyList(),
    val installedApps: List<InstalledAppItem> = emptyList(),
    val recentTransfers: List<TransferHistoryItem> = emptyList(),
    val showingInstalledApps: Boolean = false,
    val connectedEndpointName: String? = null,
    val incomingConnectionRequest: ConnectionRequest? = null,
    val pendingIncomingMetadata: TransferMetadata? = null,
    val selectedFile: TransferMetadata? = null,
    val lastSavedFile: SavedFile? = null,
    val transferProgress: Int = 0,
    val transferBytes: Long = 0L,
    val transferTotalBytes: Long = 0L,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)
