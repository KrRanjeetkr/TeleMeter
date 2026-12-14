package com.trident.telemetry.domain.model

/**
 * Exact storage footprint for one package from StorageStatsManager.
 */
data class AppStorageInfo(
    val packageName: String,
    val appName: String,
    val appBytes: Long,
    val dataBytes: Long,
    val cacheBytes: Long
) {
    val totalBytes: Long get() = appBytes + dataBytes + cacheBytes
}

/**
 * Device-wide storage/cache summary.
 *
 * @param appsWithSignificantCache number of apps whose cache exceeds 1 MB.
 */
data class StorageSummary(
    val totalAppBytes: Long,
    val totalDataBytes: Long,
    val totalCacheBytes: Long,
    val reclaimableCacheBytes: Long,
    val appsWithSignificantCache: Int,
    val perApp: List<AppStorageInfo>
) {
    companion object {
        const val SIGNIFICANT_CACHE_THRESHOLD_BYTES = 1L * 1024 * 1024 // 1 MB

        val EMPTY = StorageSummary(0L, 0L, 0L, 0L, 0, emptyList())
    }
}

/**
 * Outcome of a "Clear Cache" run that wiped this app's own cache and temp files.
 *
 * @param freedBytes total bytes reclaimed from the app's cache/code-cache/external-cache dirs
 *   and leftover temp files.
 */
data class ClearResult(
    val freedBytes: Long
)
