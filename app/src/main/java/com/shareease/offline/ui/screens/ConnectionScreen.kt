package com.shareease.offline.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shareease.offline.model.EndpointItem
import com.shareease.offline.model.TransferStage
import com.shareease.offline.model.UiState
import com.shareease.offline.ui.components.TransferProgressSection

@Composable
fun ConnectionScreen(
    title: String,
    subtitle: String,
    state: UiState,
    onEndpointSelected: (EndpointItem) -> Unit,
    onAcceptConnection: () -> Unit,
    onRejectConnection: () -> Unit,
    onRetry: () -> Unit,
    onDisconnect: () -> Unit,
    onNavigateHome: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text = title, style = MaterialTheme.typography.headlineSmall)
        Text(text = subtitle, style = MaterialTheme.typography.bodyMedium)

        state.incomingConnectionRequest?.let { request ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("${request.endpointName} wants to connect.")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onAcceptConnection) { Text("Accept") }
                        OutlinedButton(onClick = onRejectConnection) { Text("Reject") }
                    }
                }
            }
        }

        if (state.discoveredEndpoints.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.discoveredEndpoints.forEach { endpoint ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEndpointSelected(endpoint) },
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(endpoint.name, style = MaterialTheme.typography.titleMedium)
                            Text("Tap to connect", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        if (state.stage == TransferStage.Transferring || state.stage == TransferStage.Completed) {
            TransferProgressSection(
                progress = state.transferProgress,
                bytesTransferred = state.transferBytes,
                totalBytes = state.transferTotalBytes,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onRetry) { Text("Retry") }
            OutlinedButton(onClick = onDisconnect) { Text("Disconnect") }
            OutlinedButton(onClick = onNavigateHome) { Text("Home") }
        }
    }
}
