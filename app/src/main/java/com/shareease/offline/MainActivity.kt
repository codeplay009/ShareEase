package com.shareease.offline

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shareease.offline.permissions.NearbyPermissions
import com.shareease.offline.storage.FilePickerHelper
import com.shareease.offline.theme.ShareEaseTheme
import com.shareease.offline.ui.AppViewModel
import com.shareease.offline.ui.ShareEaseApp

class MainActivity : ComponentActivity() {

    private val viewModel by viewModels<AppViewModel> {
        AppViewModel.factory(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState = viewModel.uiState.collectAsStateWithLifecycle().value
            val requiredPermissions = NearbyPermissions.requiredPermissions()

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions(),
            ) { results ->
                viewModel.onPermissionsResult(results.values.all { it })
            }

            val filePickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument(),
            ) { uri: Uri? ->
                if (uri != null) {
                    runCatching {
                        contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION,
                        )
                    }
                    viewModel.onFileSelected(
                        uri = uri,
                        descriptor = FilePickerHelper.describeUri(contentResolver, uri),
                    )
                }
            }

                ShareEaseTheme {
                    ShareEaseApp(
                        state = uiState,
                        hasAllPermissions = NearbyPermissions.hasAllPermissions(this),
                        onRequestPermissions = { permissionLauncher.launch(requiredPermissions) },
                        onOpenFilePicker = { filePickerLauncher.launch(arrayOf("*/*")) },
                        onEnterSendMode = viewModel::enterSendMode,
                        onEnterReceiveMode = viewModel::enterReceiveMode,
                        onPrepareSendMode = viewModel::prepareSendMode,
                        onPrepareReceiveMode = viewModel::prepareReceiveMode,
                        onShowInstalledApps = viewModel::showInstalledApps,
                        onHideInstalledApps = viewModel::hideInstalledApps,
                        onInstalledAppSelected = viewModel::shareInstalledApp,
                        onEndpointSelected = viewModel::connectToEndpoint,
                        onAcceptConnection = viewModel::acceptIncomingConnection,
                        onRejectConnection = viewModel::rejectIncomingConnection,
                    onAcceptTransfer = viewModel::acceptIncomingTransfer,
                    onRejectTransfer = viewModel::rejectIncomingTransfer,
                    onRetry = viewModel::retryLastAction,
                        onDisconnect = viewModel::disconnect,
                        onNavigateHome = viewModel::goHome,
                        onInstallApk = viewModel::installReceivedApk,
                        onOpenReceivedFile = viewModel::openReceivedFile,
                        onClearMessage = viewModel::clearMessage,
                )
            }
        }
    }
}
