package com.shareease.offline.model

data class InstalledAppItem(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val hasSplitApks: Boolean,
)
