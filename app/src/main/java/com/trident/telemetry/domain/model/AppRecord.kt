package com.trident.telemetry.domain.model

/**
 * One row of the "ALL APP RECORDS" master list: usage + network + cache merged per app.
 */
data class AppRecord(
    val packageName: String,
    val appName: String,
    val category: AppCategory,
    val foregroundTimeMs: Long,
    val wifiBytes: Long,
    val mobileBytes: Long,
    val cacheBytes: Long,
    val launchCount: Int,
    val lastUsedMillis: Long,
    /** 24 hourly foreground buckets, for the per-app detail sheet. */
    val hourlyUsageMs: LongArray,
    val sessions: List<UsageSession>
) {
    val totalDataBytes: Long get() = wifiBytes + mobileBytes

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AppRecord) return false
        return packageName == other.packageName &&
            foregroundTimeMs == other.foregroundTimeMs &&
            totalDataBytes == other.totalDataBytes &&
            cacheBytes == other.cacheBytes &&
            launchCount == other.launchCount
    }

    override fun hashCode(): Int {
        var result = packageName.hashCode()
        result = 31 * result + foregroundTimeMs.hashCode()
        result = 31 * result + cacheBytes.hashCode()
        return result
    }
}

/** Sort chips for the master app list. */
enum class AppSortOption(val label: String) {
    USE_TIME("Use Time"),
    DATA_USED("Data Used"),
    CACHE_SIZE("Cache Size"),
    LAUNCH_COUNT("Launch Count"),
    LAST_USED("Last Used")
}
