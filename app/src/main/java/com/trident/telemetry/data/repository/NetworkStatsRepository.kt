package com.trident.telemetry.data.repository

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.net.ConnectivityManager
import com.trident.telemetry.core.util.DateKeys
import com.trident.telemetry.domain.model.AppNetworkInfo
import com.trident.telemetry.domain.model.NetworkSummary
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Per-app + device-wide network consumption via [NetworkStatsManager].
 *
 * For each installed app's uid we sum rx+tx bytes across Wi-Fi and mobile transports for today.
 * Requires PACKAGE_USAGE_STATS access (same grant as usage stats).
 */
@Singleton
class NetworkStatsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val installedAppsProvider: InstalledAppsProvider,
    private val usageStatsRepository: UsageStatsRepository,
    private val ioDispatcher: CoroutineDispatcher
) {
    private val networkStatsManager: NetworkStatsManager =
        context.getSystemService(Context.NETWORK_STATS_SERVICE) as NetworkStatsManager

    /**
     * Network usage for today (00:00 -> now) grouped per app, plus device totals.
     * Multiple apps may share a uid (e.g. Android system) — bytes are attributed per uid and
     * summed into the first app owning that uid to avoid double counting.
     */
    suspend fun getTodayNetworkUsage(): NetworkSummary = withContext(ioDispatcher) {
        if (!usageStatsRepository.hasUsageAccess()) return@withContext NetworkSummary.EMPTY

        val startTime = DateKeys.startOfDayMillis()
        val endTime = System.currentTimeMillis()

        val apps = installedAppsProvider.getAll().values
        // Collapse by uid so shared-uid apps don't duplicate byte totals.
        val uidToApp = apps.associateBy { it.uid }

        val perApp = ArrayList<AppNetworkInfo>(uidToApp.size)
        var totalWifi = 0L
        var totalMobile = 0L

        for ((uid, app) in uidToApp) {
            val wifi = queryBytesForUid(ConnectivityManager.TYPE_WIFI, uid, startTime, endTime)
            val mobile = queryBytesForUid(ConnectivityManager.TYPE_MOBILE, uid, startTime, endTime)
            if (wifi == 0L && mobile == 0L) continue

            totalWifi += wifi
            totalMobile += mobile
            perApp.add(
                AppNetworkInfo(
                    packageName = app.packageName,
                    uid = uid,
                    wifiBytes = wifi,
                    mobileBytes = mobile
                )
            )
        }

        NetworkSummary(
            totalWifiBytes = totalWifi,
            totalMobileBytes = totalMobile,
            perApp = perApp.sortedByDescending { it.totalBytes }
        )
    }

    /** Device-wide Wi-Fi + mobile totals only (cheaper; no per-uid loop). */
    suspend fun getDeviceTotals(): Pair<Long, Long> = withContext(ioDispatcher) {
        val startTime = DateKeys.startOfDayMillis()
        val endTime = System.currentTimeMillis()
        val wifi = queryDeviceSummary(ConnectivityManager.TYPE_WIFI, startTime, endTime)
        val mobile = queryDeviceSummary(ConnectivityManager.TYPE_MOBILE, startTime, endTime)
        wifi to mobile
    }

    @Suppress("DEPRECATION")
    private fun queryBytesForUid(
        networkType: Int,
        uid: Int,
        startTime: Long,
        endTime: Long
    ): Long {
        return try {
            val stats = networkStatsManager.queryDetailsForUid(
                networkType,
                /* subscriberId = */ null,
                startTime,
                endTime,
                uid
            )
            sumBytes(stats)
        } catch (e: SecurityException) {
            0L
        } catch (e: Exception) {
            0L
        }
    }

    @Suppress("DEPRECATION")
    private fun queryDeviceSummary(networkType: Int, startTime: Long, endTime: Long): Long {
        return try {
            val bucket = networkStatsManager.querySummaryForDevice(
                networkType,
                null,
                startTime,
                endTime
            )
            (bucket?.rxBytes ?: 0L) + (bucket?.txBytes ?: 0L)
        } catch (e: Exception) {
            0L
        }
    }

    private fun sumBytes(stats: NetworkStats?): Long {
        if (stats == null) return 0L
        var total = 0L
        val bucket = NetworkStats.Bucket()
        try {
            while (stats.hasNextBucket()) {
                stats.getNextBucket(bucket)
                total += bucket.rxBytes + bucket.txBytes
            }
        } finally {
            stats.close()
        }
        return total
    }
}
