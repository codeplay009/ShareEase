package com.shareease.offline.storage

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.FileProvider
import com.shareease.offline.model.InstalledAppItem
import java.io.File

class InstalledAppShareHelper(
    private val context: Context,
) {
    private val packageManager: PackageManager = context.packageManager

    fun listShareableApps(): List<InstalledAppItem> {
        val apps = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
        return apps
            .asSequence()
            .filterNot(::isSystemOnlyApp)
            .map { appInfo ->
                InstalledAppItem(
                    packageName = appInfo.packageName,
                    appName = packageManager.getApplicationLabel(appInfo).toString(),
                    versionName = packageManager.getPackageInfo(appInfo.packageName, 0).versionName.orEmpty(),
                    hasSplitApks = !appInfo.splitSourceDirs.isNullOrEmpty(),
                )
            }
            .sortedBy { it.appName.lowercase() }
            .toList()
    }

    fun buildShareableApk(app: InstalledAppItem): SharedInstalledApp {
        val appInfo = packageManager.getApplicationInfo(app.packageName, 0)
        val sourceFile = File(appInfo.publicSourceDir ?: appInfo.sourceDir)
        require(sourceFile.exists()) { "Could not access the installed app package." }

        val safeName = app.appName.replace(Regex("[^A-Za-z0-9._-]"), "_").trim('_').ifBlank { app.packageName }
        val versionSuffix = app.versionName.ifBlank { "installed" }
        val outputFile = File(shareCacheDir(), "${safeName}_${versionSuffix}.apk")

        sourceFile.inputStream().use { input ->
            outputFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outputFile,
        )

        val descriptor = PickedFileDescriptor(
            displayName = outputFile.name,
            mimeType = "application/vnd.android.package-archive",
            sizeBytes = outputFile.length(),
        )

        return SharedInstalledApp(uri = uri, descriptor = descriptor)
    }

    private fun shareCacheDir(): File {
        return File(context.cacheDir, "shared-installed-apps").apply {
            mkdirs()
        }
    }

    private fun isSystemOnlyApp(appInfo: ApplicationInfo): Boolean {
        val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val isUpdatedSystemApp = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
        return isSystemApp && !isUpdatedSystemApp
    }
}

data class SharedInstalledApp(
    val uri: Uri,
    val descriptor: PickedFileDescriptor,
)
