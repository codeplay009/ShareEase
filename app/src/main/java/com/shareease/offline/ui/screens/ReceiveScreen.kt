package com.shareease.offline.ui.screens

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
import com.shareease.offline.model.UiState
import com.shareease.offline.storage.FilePickerHelper
import com.shareease.offline.storage.SavedFileLabels

@Composable
fun ReceiveScreen(
    state: UiState,
    onAcceptTransfer: () -> Unit,
    onRejectTransfer: () -> Unit,
    onInstallApk: () -> Unit,
    onOpenReceivedFile: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        state.pendingIncomingMetadata?.let { metadata ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Incoming file", style = MaterialTheme.typography.titleMedium)
                    Text("Name: ${metadata.fileName}")
                    Text("Type: ${metadata.mimeType}")
                    Text("Size: ${FilePickerHelper.formatSize(metadata.fileSize)}")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onAcceptTransfer) { Text("Accept") }
                        OutlinedButton(onClick = onRejectTransfer) { Text("Reject") }
                    }
                }
            }
        }

        state.lastSavedFile?.let { savedFile ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Saved file", style = MaterialTheme.typography.titleMedium)
                    Text(savedFile.displayName)
                    Text("Type: ${savedFile.mimeType}")
                    Text(FilePickerHelper.formatSize(savedFile.sizeBytes))
                    Text(SavedFileLabels.storageHint(savedFile))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onOpenReceivedFile) {
                            Text("Open File")
                        }
                        if (savedFile.displayName.endsWith(".apk", ignoreCase = true)) {
                            OutlinedButton(onClick = onInstallApk) {
                            Text("Install APK")
                            }
                        }
                    }
                }
            }
        }
    }
}
