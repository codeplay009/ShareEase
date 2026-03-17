package com.shareease.offline.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shareease.offline.model.EndpointItem
import com.shareease.offline.model.InstalledAppItem
import com.shareease.offline.model.ScreenMode
import com.shareease.offline.model.UiState
import com.shareease.offline.ui.screens.ConnectionScreen
import com.shareease.offline.ui.screens.HomeScreen
import com.shareease.offline.ui.screens.ReceiveScreen
import com.shareease.offline.ui.screens.SendScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareEaseApp(
    state: UiState,
    hasAllPermissions: Boolean,
    onRequestPermissions: () -> Unit,
    onOpenFilePicker: () -> Unit,
    onEnterSendMode: () -> Unit,
    onEnterReceiveMode: () -> Unit,
    onPrepareSendMode: () -> Unit,
    onPrepareReceiveMode: () -> Unit,
    onShowInstalledApps: () -> Unit,
    onHideInstalledApps: () -> Unit,
    onInstalledAppSelected: (InstalledAppItem) -> Unit,
    onEndpointSelected: (EndpointItem) -> Unit,
    onAcceptConnection: () -> Unit,
    onRejectConnection: () -> Unit,
    onAcceptTransfer: () -> Unit,
    onRejectTransfer: () -> Unit,
    onRetry: () -> Unit,
    onDisconnect: () -> Unit,
    onNavigateHome: () -> Unit,
    onInstallApk: () -> Unit,
    onOpenReceivedFile: () -> Unit,
    onClearMessage: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusMessage, state.errorMessage) {
        val message = state.errorMessage ?: state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onClearMessage()
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("ShareEase") }) },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (!hasAllPermissions) {
                PermissionNotice(onRequestPermissions)
            }

            when (state.screenMode) {
                ScreenMode.HOME -> {
                    HomeScreen(
                        state = state,
                        onSendClick = {
                            if (hasAllPermissions) {
                                onEnterSendMode()
                            } else {
                                onPrepareSendMode()
                                onRequestPermissions()
                            }
                        },
                        onReceiveClick = {
                            if (hasAllPermissions) {
                                onEnterReceiveMode()
                            } else {
                                onPrepareReceiveMode()
                                onRequestPermissions()
                            }
                        },
                    )
                }

                ScreenMode.SEND -> {
                    ConnectionScreen(
                        title = "Send",
                        subtitle = state.connectedEndpointName ?: "Choose a nearby receiver",
                        state = state,
                        onEndpointSelected = onEndpointSelected,
                        onAcceptConnection = onAcceptConnection,
                        onRejectConnection = onRejectConnection,
                        onRetry = onRetry,
                        onDisconnect = onDisconnect,
                        onNavigateHome = onNavigateHome,
                    )
                    SendScreen(
                        state = state,
                        onOpenFilePicker = onOpenFilePicker,
                        onShowInstalledApps = onShowInstalledApps,
                        onHideInstalledApps = onHideInstalledApps,
                        onInstalledAppSelected = onInstalledAppSelected,
                    )
                }

                ScreenMode.RECEIVE -> {
                    ConnectionScreen(
                        title = "Receive",
                        subtitle = state.connectedEndpointName ?: "Waiting for a sender",
                        state = state,
                        onEndpointSelected = onEndpointSelected,
                        onAcceptConnection = onAcceptConnection,
                        onRejectConnection = onRejectConnection,
                        onRetry = onRetry,
                        onDisconnect = onDisconnect,
                        onNavigateHome = onNavigateHome,
                    )
                    ReceiveScreen(
                        state = state,
                        onAcceptTransfer = onAcceptTransfer,
                        onRejectTransfer = onRejectTransfer,
                        onInstallApk = onInstallApk,
                        onOpenReceivedFile = onOpenReceivedFile,
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionNotice(onRequestPermissions: () -> Unit) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Nearby permissions are needed before advertising or discovery can begin.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(onClick = onRequestPermissions) {
                Text("Grant permissions")
            }
        }
    }
}
