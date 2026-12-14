package com.trident.telemetry.domain.model

/**
 * One chronological foreground session for a package (resume -> pause).
 */
data class UsageSession(
    val packageName: String,
    val appName: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long
) {
    val durationMs: Long get() = (endTimeMillis - startTimeMillis).coerceAtLeast(0L)
}

/**
 * Per-app usage aggregated for the current day.
 */
data class AppUsageInfo(
    val packageName: String,
    val appName: String,
    val foregroundTimeMs: Long,
    val launchCount: Int,
    val lastUsedMillis: Long,
    /** 24 buckets (index 0 == 00:00, index 23 == 23:00) of foreground ms. */
    val hourlyUsageMs: LongArray,
    val sessions: List<UsageSession>
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AppUsageInfo) return false
        return packageName == other.packageName &&
            foregroundTimeMs == other.foregroundTimeMs &&
            launchCount == other.launchCount &&
            lastUsedMillis == other.lastUsedMillis
    }

    override fun hashCode(): Int {
        var result = packageName.hashCode()
        result = 31 * result + foregroundTimeMs.hashCode()
        result = 31 * result + launchCount
        result = 31 * result + lastUsedMillis.hashCode()
        return result
    }
}

/**
 * Device-wide screen-time summary for today.
 *
 * @param trendPercent signed percentage vs the 7-day rolling average (e.g. +12 or -5).
 */
data class ScreenTimeSummary(
    val totalForegroundMs: Long,
    val unlockCount: Int,
    val sevenDayAverageMs: Long,
    val trendPercent: Int,
    /** 24 buckets of total screen time (ms) per hour-of-day. */
    val hourlyScreenTimeMs: LongArray,
    val perApp: List<AppUsageInfo>
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ScreenTimeSummary) return false
        return totalForegroundMs == other.totalForegroundMs &&
            unlockCount == other.unlockCount &&
            trendPercent == other.trendPercent
    }

    override fun hashCode(): Int {
        var result = totalForegroundMs.hashCode()
        result = 31 * result + unlockCount
        result = 31 * result + trendPercent
        return result
    }

    companion object {
        val EMPTY = ScreenTimeSummary(
            totalForegroundMs = 0L,
            unlockCount = 0,
            sevenDayAverageMs = 0L,
            trendPercent = 0,
            hourlyScreenTimeMs = LongArray(24),
            perApp = emptyList()
        )
    }
}

/**
 * Aggregated share of screen time per [AppCategory] for the donut chart.
 */
data class CategoryUsage(
    val category: AppCategory,
    val totalForegroundMs: Long,
    val percentShare: Float
)
