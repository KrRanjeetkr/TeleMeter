package com.trident.telemetry.data.repository

import android.app.usage.StorageStatsManager
import android.content.Context
import android.os.Process
import android.os.storage.StorageManager
import com.trident.telemetry.core.util.FileCleaner
import com.trident.telemetry.domain.model.AppStorageInfo
import com.trident.telemetry.domain.model.ClearResult
import com.trident.telemetry.domain.model.StorageSummary
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Exact per-app storage footprint (app/data/cache bytes) via [StorageStatsManager].
 *
 * Counts apps whose cache exceeds 1 MB and computes total reclaimable cache.
 * Querying another package's stats requires PACKAGE_USAGE_STATS access.
 */
@Singleton
class StorageCacheRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val installedAppsProvider: InstalledAppsProvider,
    private val usageStatsRepository: UsageStatsRepository,
    private val ioDispatcher: CoroutineDispatcher
) {
    private val storageStatsManager: StorageStatsManager =
        context.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager

    suspend fun getStorageSummary(): StorageSummary = withContext(ioDispatcher) {
        if (!usageStatsRepository.hasUsageAccess()) return@withContext StorageSummary.EMPTY

        val apps = installedAppsProvider.getAll().values
        val user = Process.myUserHandle()

        val perApp = ArrayList<AppStorageInfo>(apps.size)
        var totalApp = 0L
        var totalData = 0L
        var totalCache = 0L
        var reclaimable = 0L
        var significantCount = 0

        for (app in apps) {
            val stats = runCatching {
                storageStatsManager.queryStatsForPackage(
                    StorageManager.UUID_DEFAULT,
                    app.packageName,
                    user
                )
            }.getOrNull() ?: continue

            val cache = stats.cacheBytes
            val data = stats.dataBytes
            val appBytes = stats.appBytes

            totalApp += appBytes
            totalData += data
            totalCache += cache

            if (cache > StorageSummary.SIGNIFICANT_CACHE_THRESHOLD_BYTES) {
                significantCount++
                reclaimable += cache
            }

            perApp.add(
                AppStorageInfo(
                    packageName = app.packageName,
                    appName = app.appName,
                    appBytes = appBytes,
                    dataBytes = data,
                    cacheBytes = cache
                )
            )
        }

        StorageSummary(
            totalAppBytes = totalApp,
            totalDataBytes = totalData,
            totalCacheBytes = totalCache,
            reclaimableCacheBytes = reclaimable,
            appsWithSignificantCache = significantCount,
            perApp = perApp.sortedByDescending { it.cacheBytes }
        )
    }

    /**
     * Silently deletes THIS app's own reclaimable junk and reports the bytes freed:
     *  • the internal cache dir ([Context.getCacheDir]),
     *  • the code-cache dir ([Context.getCodeCacheDir]),
     *  • every external cache dir ([Context.getExternalCacheDirs]),
     *  • stray `*.tmp` temp files left in the app's files dir.
     *
     * Only this app is touched: its real data — the Room database, DataStore settings and other
     * persistent files — is never deleted, and no other app or system screen is opened. The cache
     * directories themselves are preserved (only their contents are removed) so the app keeps
     * writing to them normally afterwards.
     */
    suspend fun clearOwnCacheAndTemp(): ClearResult = withContext(ioDispatcher) {
        var freed = 0L

        // Internal, code and all external cache dirs. Contents are deleted; the dirs are kept so the
        // app keeps writing to them normally afterwards.
        val cacheDirs = buildList {
            context.cacheDir?.let { add(it) }
            context.codeCacheDir?.let { add(it) }
            addAll(context.externalCacheDirs.filterNotNull())
        }
        for (dir in cacheDirs) {
            freed += FileCleaner.clearContents(dir)
        }

        // Leftover *.tmp temp files written next to the app's persistent files. Only the top level of
        // filesDir is scanned, so the Room database and DataStore (in their own sub-dirs) are safe.
        context.filesDir
            ?.listFiles { f -> f.isFile && f.name.endsWith(".tmp", ignoreCase = true) }
            ?.forEach { freed += FileCleaner.deleteTree(it) }

        ClearResult(freedBytes = freed)
    }
}
