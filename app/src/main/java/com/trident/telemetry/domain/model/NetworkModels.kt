package com.trident.telemetry.domain.model

/**
 * Per-app network consumption split by transport, for the current day.
 */
data class AppNetworkInfo(
    val packageName: String,
    val uid: Int,
    val wifiBytes: Long,
    val mobileBytes: Long
) {
    val totalBytes: Long get() = wifiBytes + mobileBytes
}

/**
 * Device-wide network totals plus the per-app breakdown.
 */
data class NetworkSummary(
    val totalWifiBytes: Long,
    val totalMobileBytes: Long,
    val perApp: List<AppNetworkInfo>
) {
    val totalBytes: Long get() = totalWifiBytes + totalMobileBytes

    companion object {
        val EMPTY = NetworkSummary(0L, 0L, emptyList())
    }
}
