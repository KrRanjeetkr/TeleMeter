package com.trident.telemetry.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import com.trident.telemetry.domain.model.AppCategory
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lightweight description of an installed app used across telemetry repositories.
 */
data class InstalledApp(
    val packageName: String,
    val appName: String,
    val uid: Int,
    val category: AppCategory,
    val isLaunchable: Boolean,
    val isSystemApp: Boolean
)

/**
 * Single source of truth for the installed-app set.
 *
 * Caches package name -> [InstalledApp] so repositories can resolve labels, uids and categories
 * without re-hitting [PackageManager] for every metric. Call [refresh] after package events.
 */
@Singleton
class InstalledAppsProvider @Inject constructor(
    @ApplicationContext private val context: Context,
    private val classifier: AppCategoryClassifier
) {
    private val packageManager: PackageManager = context.packageManager
    private val mutex = Mutex()

    @Volatile
    private var cache: Map<String, InstalledApp> = emptyMap()

    /** Returns the cached map, building it lazily on first access. */
    suspend fun getAll(forceRefresh: Boolean = false): Map<String, InstalledApp> {
        if (cache.isNotEmpty() && !forceRefresh) return cache
        return refresh()
    }

    suspend fun get(packageName: String): InstalledApp? = getAll()[packageName]

    /** Only apps that expose a MAIN/LAUNCHER activity (for the App Drawer). */
    suspend fun getLaunchable(): List<InstalledApp> =
        getAll().values.filter { it.isLaunchable }.sortedBy { it.appName.lowercase() }

    @Suppress("DEPRECATION")
    suspend fun refresh(): Map<String, InstalledApp> = mutex.withLock {
        val launchableSet = resolveLaunchablePackages()

        // Legacy int-flag overload: works on API 29+ (the typed *Flags overloads are API 33+).
        val installed = packageManager.getInstalledApplications(0)

        val map = HashMap<String, InstalledApp>(installed.size)
        for (appInfo in installed) {
            val label = runCatching {
                packageManager.getApplicationLabel(appInfo).toString()
            }.getOrDefault(appInfo.packageName)

            map[appInfo.packageName] = InstalledApp(
                packageName = appInfo.packageName,
                appName = label,
                uid = appInfo.uid,
                category = classifier.classify(appInfo),
                isLaunchable = launchableSet.contains(appInfo.packageName),
                isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            )
        }
        cache = map
        map
    }

    @Suppress("DEPRECATION")
    private fun resolveLaunchablePackages(): Set<String> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        // Legacy int-flag overload for API 29+ compatibility.
        val resolved: List<ResolveInfo> = packageManager.queryIntentActivities(intent, 0)
        return resolved.mapNotNull { it.activityInfo?.packageName }.toHashSet()
    }
}
