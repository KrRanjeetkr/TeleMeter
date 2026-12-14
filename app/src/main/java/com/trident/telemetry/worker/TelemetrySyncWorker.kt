package com.trident.telemetry.worker

import android.content.Context
import com.trident.telemetry.core.util.DateKeys
import com.trident.telemetry.data.local.dao.AppDailyStatDao
import com.trident.telemetry.data.local.dao.AppSessionLogDao
import com.trident.telemetry.data.local.dao.HourlyMetricDao
import com.trident.telemetry.data.local.entity.AppDailyStatEntity
import com.trident.telemetry.data.local.entity.AppSessionLogEntity
import com.trident.telemetry.data.local.entity.HourlyMetricEntity
import com.trident.telemetry.data.repository.DeviceHealthRepository
import com.trident.telemetry.data.repository.InstalledAppsProvider
import com.trident.telemetry.data.repository.NetworkStatsRepository
import com.trident.telemetry.data.repository.StorageCacheRepository
import com.trident.telemetry.data.repository.UsageStatsRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/**
 * Periodic (every 30 min) + on-demand snapshot of live system telemetry into Room, so that
 * historical records survive Android's ~7-day UsageStats purge window.
 *
 * Each run:
 *  - refreshes the installed-app cache,
 *  - merges today's usage + network + cache into one [AppDailyStatEntity] per app,
 *  - records the current hour's screen time + device temperature as an [HourlyMetricEntity],
 *  - appends any newly-observed foreground sessions (deduplicated).
 */
@HiltWorker
class TelemetrySyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val usageStatsRepository: UsageStatsRepository,
    private val networkStatsRepository: NetworkStatsRepository,
    private val storageCacheRepository: StorageCacheRepository,
    private val deviceHealthRepository: DeviceHealthRepository,
    private val installedAppsProvider: InstalledAppsProvider,
    private val appDailyStatDao: AppDailyStatDao,
    private val hourlyMetricDao: HourlyMetricDao,
    private val appSessionLogDao: AppSessionLogDao
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        // Nothing to snapshot until the user grants Usage access.
        if (!usageStatsRepository.hasUsageAccess()) {
            return Result.success()
        }

        return try {
            installedAppsProvider.refresh()

            val dateKey = DateKeys.dateKey()
            val installed = installedAppsProvider.getAll()

            val screenTime = usageStatsRepository.getTodayScreenTime()
            val network = networkStatsRepository.getTodayNetworkUsage()
            val storage = storageCacheRepository.getStorageSummary()
            val health = deviceHealthRepository.currentDeviceHealth()

            val usageByPkg = screenTime.perApp.associateBy { it.packageName }
            val networkByPkg = network.perApp.associateBy { it.packageName }
            val cacheByPkg = storage.perApp.associateBy { it.packageName }

            // Union of every package that produced any signal today.
            val packages = buildSet {
                addAll(usageByPkg.keys)
                addAll(networkByPkg.keys)
            }

            val dailyStats = packages.mapNotNull { pkg ->
                val app = installed[pkg]
                val usage = usageByPkg[pkg]
                val net = networkByPkg[pkg]
                val cache = cacheByPkg[pkg]
                // Skip truly-empty rows (e.g. a uid with network but no resolvable app).
                if (usage == null && net == null) return@mapNotNull null

                AppDailyStatEntity(
                    dateKey = dateKey,
                    packageName = pkg,
                    appName = app?.appName ?: usage?.appName ?: pkg,
                    category = (app?.category ?: com.trident.telemetry.domain.model.AppCategory.UNCATEGORIZED).name,
                    foregroundTimeMs = usage?.foregroundTimeMs ?: 0L,
                    wifiBytes = net?.wifiBytes ?: 0L,
                    mobileBytes = net?.mobileBytes ?: 0L,
                    cacheBytes = cache?.cacheBytes ?: 0L,
                    launchCount = usage?.launchCount ?: 0,
                    lastUsedMillis = usage?.lastUsedMillis ?: 0L
                )
            }
            if (dailyStats.isNotEmpty()) {
                appDailyStatDao.upsertAll(dailyStats)
            }

            // Current hour rollup: update only this hour's row so earlier hours keep their
            // previously-captured temperature readings.
            val now = System.currentTimeMillis()
            val currentHour = DateKeys.hourOfDay(now)
            hourlyMetricDao.upsert(
                HourlyMetricEntity(
                    dateKey = dateKey,
                    hour = currentHour,
                    screenTimeMs = screenTime.hourlyScreenTimeMs.getOrElse(currentHour) { 0L },
                    avgTempCelsius = health.temperatureCelsius
                )
            )

            persistNewSessions(screenTime, dateKey)

            Result.success()
        } catch (e: Exception) {
            // Transient system/service hiccup — let WorkManager retry with backoff.
            Result.retry()
        }
    }

    /** Append foreground sessions not already stored for today (dedup by start+end). */
    private suspend fun persistNewSessions(
        screenTime: com.trident.telemetry.domain.model.ScreenTimeSummary,
        @Suppress("UNUSED_PARAMETER") dateKey: String
    ) {
        val startOfDay = DateKeys.startOfDayMillis()
        val newRows = ArrayList<AppSessionLogEntity>()

        for (app in screenTime.perApp) {
            if (app.sessions.isEmpty()) continue
            val existing = appSessionLogDao
                .getForPackageSince(app.packageName, startOfDay)
                .map { it.startTimeMillis to it.endTimeMillis }
                .toHashSet()

            for (session in app.sessions) {
                val key = session.startTimeMillis to session.endTimeMillis
                if (key in existing) continue
                newRows.add(
                    AppSessionLogEntity(
                        packageName = session.packageName,
                        appName = session.appName,
                        startTimeMillis = session.startTimeMillis,
                        endTimeMillis = session.endTimeMillis,
                        durationMs = session.durationMs
                    )
                )
            }
        }

        if (newRows.isNotEmpty()) {
            appSessionLogDao.insertAll(newRows)
        }
    }
}
