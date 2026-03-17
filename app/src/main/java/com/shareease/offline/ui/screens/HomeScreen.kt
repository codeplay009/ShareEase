package com.shareease.offline.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shareease.offline.model.TransferDirection
import com.shareease.offline.model.UiState
import com.shareease.offline.storage.FilePickerHelper
import com.shareease.offline.storage.TransferHistoryFormatter

@Composable
fun HomeScreen(
    state: UiState,
    onSendClick: () -> Unit,
    onReceiveClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("ShareEase", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Dark, simple offline file sharing for nearby Android devices.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onSendClick,
                modifier = Modifier
                    .weight(1f)
                    .height(72.dp),
            ) {
                Text("Send")
            }

            OutlinedButton(
                onClick = onReceiveClick,
                modifier = Modifier
                    .weight(1f)
                    .height(72.dp),
            ) {
                Text("Receive")
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Recent transfers", style = MaterialTheme.typography.titleMedium)
                if (state.recentTransfers.isEmpty()) {
                    Text(
                        "Your recent sent and received files will appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    state.recentTransfers.forEach { item ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                val badgeText = if (item.direction == TransferDirection.Received) "Received" else "Sent"
                                Text(badgeText, style = MaterialTheme.typography.labelLarge)
                                Text(item.fileName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${FilePickerHelper.formatSize(item.sizeBytes)} • ${item.mimeType}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                val peerLine = item.peerName?.let { peer ->
                                    if (item.direction == TransferDirection.Received) "From $peer" else "To $peer"
                                } ?: "Nearby device"
                                Text(
                                    "$peerLine • ${TransferHistoryFormatter.formatTimestamp(item.timestamp)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
