package com.shareease.offline.storage

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TransferHistoryFormatter {
    private val formatter = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())

    fun formatTimestamp(timestamp: Long): String {
        return formatter.format(Date(timestamp))
    }
}
