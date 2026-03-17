package com.shareease.offline.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shareease.offline.model.InstalledAppItem
import com.shareease.offline.model.TransferStage
import com.shareease.offline.model.UiState
import com.shareease.offline.storage.FilePickerHelper

@Composable
fun SendScreen(
    state: UiState,
    onOpenFilePicker: () -> Unit,
    onShowInstalledApps: () -> Unit,
    onHideInstalledApps: () -> Unit,
    onInstalledAppSelected: (InstalledAppItem) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.connectedEndpointName != null) {
            Button(
                onClick = onOpenFilePicker,
                enabled = state.stage == TransferStage.Connected || state.stage == TransferStage.Completed,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Choose file to send")
            }
            OutlinedButton(
                onClick = if (state.showingInstalledApps) onHideInstalledApps else onShowInstalledApps,
                enabled = state.stage == TransferStage.Connected || state.stage == TransferStage.Completed,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (state.showingInstalledApps) "Hide installed apps" else "Share installed app")
            }
        }

        if (state.showingInstalledApps) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Installed apps", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Tap an app to share its installed APK. Split APK apps may not reinstall fully.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(state.installedApps, key = { it.packageName }) { app ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onInstalledAppSelected(app) },
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(app.appName, style = MaterialTheme.typography.titleSmall)
                                    Text(app.packageName, style = MaterialTheme.typography.bodySmall)
                                    val versionText = if (app.versionName.isBlank()) "Version unavailable" else "Version ${app.versionName}"
                                    Text(versionText, style = MaterialTheme.typography.bodySmall)
                                    if (app.hasSplitApks) {
                                        Text("Split APK app", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        state.selectedFile?.let { metadata ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Selected: ${metadata.fileName}", style = MaterialTheme.typography.titleMedium)
                    Text("Type: ${metadata.mimeType}")
                    Text("Size: ${FilePickerHelper.formatSize(metadata.fileSize)}")
                }
            }
        }
    }
}
