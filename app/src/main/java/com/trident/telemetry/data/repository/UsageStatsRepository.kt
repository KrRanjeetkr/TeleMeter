package com.trident.telemetry.data.repository

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import android.provider.Settings
import com.trident.telemetry.core.util.DateKeys
import com.trident.telemetry.domain.model.AppUsageInfo
import com.trident.telemetry.domain.model.ScreenTimeSummary
import com.trident.telemetry.domain.model.UsageSession
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * Reads raw [UsageEvents] from [UsageStatsManager] and reconstructs, per package:
 *  - exact foreground duration (RESUMED/FOREGROUND paired with PAUSED/BACKGROUND)
 *  - launch count, last-used timestamp
 *  - 24 hourly buckets of foreground time
 *  - chronological open/close session records
 *
 * Also counts KEYGUARD_HIDDEN (unlocks) and computes the 7-day rolling-average trend.
 *
 * Requires the PACKAGE_USAGE_STATS special access (see [hasUsageAccess]).
 */
@Singleton
class UsageStatsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val installedAppsProvider: InstalledAppsProvider,
    private val ioDispatcher: CoroutineDispatcher
) {
    private val usageStatsManager: UsageStatsManager =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    private val appOpsManager: AppOpsManager =
        context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager

    /** Whether the user has granted the special "Usage access" permission to this app. */
    fun hasUsageAccess(): Boolean {
        return try {
            val mode = appOpsManager.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
            if (mode == AppOpsManager.MODE_DEFAULT) {
                context.checkCallingOrSelfPermission(
                    android.Manifest.permission.PACKAGE_USAGE_STATS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            } else {
                mode == AppOpsManager.MODE_ALLOWED
            }
        } catch (e: Exception) {
            false
        }
    }

    /** Intent to open the system Usage-access settings screen. */
    fun usageAccessSettingsAction(): String = Settings.ACTION_USAGE_ACCESS_SETTINGS

    /**
     * Full screen-time summary for today (00:00 -> now), including per-app breakdown,
     * unlock count, hourly buckets, and the +/-% trend vs the 7-day average.
     */
    suspend fun getTodayScreenTime(): ScreenTimeSummary = withContext(ioDispatcher) {
        if (!hasUsageAccess()) return@withContext ScreenTimeSummary.EMPTY

        val startOfDay = DateKeys.startOfDayMillis()
        val now = System.currentTimeMillis()

        val perApp = aggregateUsage(startOfDay, now)
        val totalForeground = perApp.sumOf { it.foregroundTimeMs }

        val hourly = LongArray(24)
        perApp.forEach { app ->
            for (h in 0 until 24) hourly[h] += app.hourlyUsageMs[h]
        }

        val unlocks = countUnlocks(startOfDay, now)
        val sevenDayAvg = sevenDayAverageScreenTime()
        val trend = computeTrendPercent(totalForeground, sevenDayAvg)

        ScreenTimeSummary(
            totalForegroundMs = totalForeground,
            unlockCount = unlocks,
            sevenDayAverageMs = sevenDayAvg,
            trendPercent = trend,
            hourlyScreenTimeMs = hourly,
            perApp = perApp.sortedByDescending { it.foregroundTimeMs }
        )
    }

    /**
     * Reconstruct per-package usage by pairing foreground/background events in time order.
     */
    private suspend fun aggregateUsage(startTime: Long, endTime: Long): List<AppUsageInfo> {
        val apps = installedAppsProvider.getAll()

        // Mutable accumulators keyed by package.
        data class Acc(
            var foregroundMs: Long = 0L,
            var launches: Int = 0,
            var lastUsed: Long = 0L,
            var resumeAt: Long = 0L,
            val hourly: LongArray = LongArray(24),
            val sessions: MutableList<UsageSession> = mutableListOf()
        )

        val accs = HashMap<String, Acc>()
        val events = usageStatsManager.queryEvents(startTime, endTime)
        val event = UsageEvents.Event()

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue

            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED,
                UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                    val acc = accs.getOrPut(pkg) { Acc() }
                    acc.resumeAt = event.timeStamp
                    acc.launches += 1
                    if (event.timeStamp > acc.lastUsed) acc.lastUsed = event.timeStamp
                }

                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.MOVE_TO_BACKGROUND,
                UsageEvents.Event.ACTIVITY_STOPPED -> {
                    val acc = accs[pkg] ?: continue
                    if (acc.resumeAt in 1 until event.timeStamp) {
                        val sessionStart = acc.resumeAt
                        val sessionEnd = event.timeStamp
                        val duration = sessionEnd - sessionStart
                        acc.foregroundMs += duration
                        acc.lastUsed = maxOf(acc.lastUsed, sessionEnd)
                        distributeIntoHourlyBuckets(acc.hourly, sessionStart, sessionEnd)
                        val label = apps[pkg]?.appName ?: pkg
                        acc.sessions.add(
                            UsageSession(pkg, label, sessionStart, sessionEnd)
                        )
                        acc.resumeAt = 0L
                    }
                }
            }
        }

        // Close any still-open session at end-of-window (app currently in foreground).
        accs.forEach { (pkg, acc) ->
            if (acc.resumeAt in 1 until endTime) {
                val duration = endTime - acc.resumeAt
                acc.foregroundMs += duration
                acc.lastUsed = maxOf(acc.lastUsed, endTime)
                distributeIntoHourlyBuckets(acc.hourly, acc.resumeAt, endTime)
                val label = apps[pkg]?.appName ?: pkg
                acc.sessions.add(UsageSession(pkg, label, acc.resumeAt, endTime))
                acc.resumeAt = 0L
            }
        }

        return accs.mapNotNull { (pkg, acc) ->
            if (acc.foregroundMs <= 0L) return@mapNotNull null
            val label = apps[pkg]?.appName ?: pkg
            AppUsageInfo(
                packageName = pkg,
                appName = label,
                foregroundTimeMs = acc.foregroundMs,
                launchCount = acc.launches,
                lastUsedMillis = acc.lastUsed,
                hourlyUsageMs = acc.hourly,
                sessions = acc.sessions.sortedBy { it.startTimeMillis }
            )
        }
    }

    /** Split a session across the hour-of-day buckets it spans. */
    private fun distributeIntoHourlyBuckets(buckets: LongArray, start: Long, end: Long) {
        var cursor = start
        while (cursor < end) {
            val hour = DateKeys.hourOfDay(cursor)
            // End of the current clock hour.
            val nextHourBoundary = startOfNextHour(cursor)
            val sliceEnd = minOf(nextHourBoundary, end)
            buckets[hour] += (sliceEnd - cursor).coerceAtLeast(0L)
            cursor = sliceEnd
        }
    }

    private fun startOfNextHour(whenMillis: Long): Long {
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = whenMillis
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        cal.add(java.util.Calendar.HOUR_OF_DAY, 1)
        return cal.timeInMillis
    }

    /** Count KEYGUARD_HIDDEN events (daily unlocks). */
    private fun countUnlocks(startTime: Long, endTime: Long): Int {
        var count = 0
        val events = usageStatsManager.queryEvents(startTime, endTime)
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.KEYGUARD_HIDDEN) count++
        }
        return count
    }

    /** Total foreground time between two timestamps (used for trend math). */
    private fun totalForegroundBetween(startTime: Long, endTime: Long): Long {
        val resumeAt = HashMap<String, Long>()
        var total = 0L
        val events = usageStatsManager.queryEvents(startTime, endTime)
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED,
                UsageEvents.Event.MOVE_TO_FOREGROUND -> resumeAt[pkg] = event.timeStamp

                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.MOVE_TO_BACKGROUND,
                UsageEvents.Event.ACTIVITY_STOPPED -> {
                    val start = resumeAt.remove(pkg) ?: continue
                    if (start in 1 until event.timeStamp) total += event.timeStamp - start
                }
            }
        }
        return total
    }

    /** 7-day rolling average of daily total screen time (excluding today). */
    private fun sevenDayAverageScreenTime(): Long {
        var sum = 0L
        var days = 0
        for (dayOffset in 1..7) {
            val dayStart = DateKeys.startOfDayMillisDaysAgo(dayOffset)
            val dayEnd = DateKeys.startOfDayMillisDaysAgo(dayOffset - 1)
            val total = totalForegroundBetween(dayStart, dayEnd)
            sum += total
            days++
        }
        return if (days > 0) sum / days else 0L
    }

    private fun computeTrendPercent(todayMs: Long, averageMs: Long): Int {
        if (averageMs <= 0L) return 0
        val delta = (todayMs - averageMs).toDouble() / averageMs.toDouble() * 100.0
        return delta.roundToInt()
    }
}
