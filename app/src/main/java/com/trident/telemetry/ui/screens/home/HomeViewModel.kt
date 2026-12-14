package com.trident.telemetry.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trident.telemetry.core.util.DateKeys
import com.trident.telemetry.data.local.dao.HourlyMetricDao
import com.trident.telemetry.data.repository.DeviceHealthRepository
import com.trident.telemetry.data.repository.InstalledAppsProvider
import com.trident.telemetry.data.repository.LauncherRepository
import com.trident.telemetry.data.repository.NetworkStatsRepository
import com.trident.telemetry.data.repository.StorageCacheRepository
import com.trident.telemetry.data.repository.UsageStatsRepository
import com.trident.telemetry.domain.model.AppCategory
import com.trident.telemetry.domain.model.AppRecord
import com.trident.telemetry.domain.model.AppSortOption
import com.trident.telemetry.domain.model.CategoryUsage
import com.trident.telemetry.domain.model.DeviceHealth
import com.trident.telemetry.domain.model.NetworkSummary
import com.trident.telemetry.domain.model.ScreenTimeSummary
import com.trident.telemetry.domain.model.StorageSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val loading: Boolean = true,
    val screenTime: ScreenTimeSummary = ScreenTimeSummary.EMPTY,
    val network: NetworkSummary = NetworkSummary.EMPTY,
    val storage: StorageSummary = StorageSummary.EMPTY,
    val health: DeviceHealth = DeviceHealth.UNKNOWN,
    val categories: List<CategoryUsage> = emptyList(),
    val hourlyScreenTimeMs: List<Long> = List(24) { 0L },
    val hourlyTempC: List<Float> = List(24) { 0f },
    val records: List<AppRecord> = emptyList(),
    val trackedAppCount: Int = 0,
    val sort: AppSortOption = AppSortOption.USE_TIME,
    val query: String = "",
    val sparkline: List<Float> = emptyList()
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val usageStatsRepository: UsageStatsRepository,
    private val networkStatsRepository: NetworkStatsRepository,
    private val storageCacheRepository: StorageCacheRepository,
    private val deviceHealthRepository: DeviceHealthRepository,
    private val installedAppsProvider: InstalledAppsProvider,
    private val launcherRepository: LauncherRepository,
    private val hourlyMetricDao: HourlyMetricDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    /** Full, unfiltered record set; the displayed [HomeUiState.records] is a view over this. */
    private var backingRecords: List<AppRecord> = emptyList()

    init {
        observeHealth()
        refresh()
    }

    private fun observeHealth() {
        viewModelScope.launch {
            deviceHealthRepository.observeDeviceHealth().collect { health ->
                _uiState.update { it.copy(health = health) }
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true) }

            installedAppsProvider.refresh()
            val installed = installedAppsProvider.getAll()

            val screenTime = usageStatsRepository.getTodayScreenTime()
            val network = networkStatsRepository.getTodayNetworkUsage()
            val storage = storageCacheRepository.getStorageSummary()
            val hourlyTemps = loadHourlyTemps()

            val cacheByPkg = storage.perApp.associateBy { it.packageName }
            val networkByPkg = network.perApp.associateBy { it.packageName }
            val usageByPkg = screenTime.perApp.associateBy { it.packageName }

            val packages = buildSet {
                addAll(usageByPkg.keys)
                addAll(networkByPkg.keys)
            }

            val records = packages.map { pkg ->
                val usage = usageByPkg[pkg]
                val net = networkByPkg[pkg]
                val cache = cacheByPkg[pkg]
                val app = installed[pkg]
                AppRecord(
                    packageName = pkg,
                    appName = app?.appName ?: usage?.appName ?: pkg,
                    category = app?.category ?: AppCategory.UNCATEGORIZED,
                    foregroundTimeMs = usage?.foregroundTimeMs ?: 0L,
                    wifiBytes = net?.wifiBytes ?: 0L,
                    mobileBytes = net?.mobileBytes ?: 0L,
                    cacheBytes = cache?.cacheBytes ?: 0L,
                    launchCount = usage?.launchCount ?: 0,
                    lastUsedMillis = usage?.lastUsedMillis ?: 0L,
                    hourlyUsageMs = usage?.hourlyUsageMs ?: LongArray(24),
                    sessions = usage?.sessions ?: emptyList()
                )
            }
            backingRecords = records

            val categories = buildCategories(records)
            val sparkline = screenTime.hourlyScreenTimeMs.map { it.toFloat() }

            _uiState.update { state ->
                state.copy(
                    loading = false,
                    screenTime = screenTime,
                    network = network,
                    storage = storage,
                    categories = categories,
                    hourlyScreenTimeMs = screenTime.hourlyScreenTimeMs.toList(),
                    hourlyTempC = hourlyTemps,
                    sparkline = sparkline,
                    trackedAppCount = records.size,
                    records = applyFilterSort(records, state.query, state.sort)
                )
            }
        }
    }

    private suspend fun loadHourlyTemps(): List<Float> {
        val today = DateKeys.dateKey()
        val metrics = hourlyMetricDao.getForDay(today)
        val arr = FloatArray(24)
        metrics.forEach { if (it.hour in 0..23) arr[it.hour] = it.avgTempCelsius }
        // Fill the current hour with the live reading if Room has no snapshot for it yet.
        val currentHour = DateKeys.hourOfDay(System.currentTimeMillis())
        if (arr[currentHour] <= 0f) arr[currentHour] = _uiState.value.health.temperatureCelsius
        return arr.toList()
    }

    /** Aggregate screen time by category directly from the merged records. */
    private fun buildCategories(records: List<AppRecord>): List<CategoryUsage> {
        val byCategory = HashMap<AppCategory, Long>()
        records.forEach { r ->
            if (r.foregroundTimeMs <= 0L) return@forEach
            byCategory[r.category] = (byCategory[r.category] ?: 0L) + r.foregroundTimeMs
        }
        if (byCategory.isEmpty()) return emptyList()
        val total = byCategory.values.sum().coerceAtLeast(1L)
        return byCategory.entries
            .map { (cat, ms) -> CategoryUsage(cat, ms, ms.toFloat() / total.toFloat()) }
            .sortedByDescending { it.totalForegroundMs }
    }

    /** Opens the system "App info" screen for a tapped record row. */
    fun openAppInfo(packageName: String) {
        launcherRepository.openAppInfo(packageName)
    }

    fun onQueryChange(query: String) {
        _uiState.update { it.copy(query = query, records = applyFilterSort(backingRecords, query, it.sort)) }
    }

    fun onSortChange(sort: AppSortOption) {
        _uiState.update { it.copy(sort = sort, records = applyFilterSort(backingRecords, it.query, sort)) }
    }

    private fun applyFilterSort(
        records: List<AppRecord>,
        query: String,
        sort: AppSortOption
    ): List<AppRecord> {
        val filtered = if (query.isBlank()) {
            records
        } else {
            records.filter {
                it.appName.contains(query, ignoreCase = true) ||
                    it.packageName.contains(query, ignoreCase = true)
            }
        }
        return when (sort) {
            AppSortOption.USE_TIME -> filtered.sortedByDescending { it.foregroundTimeMs }
            AppSortOption.DATA_USED -> filtered.sortedByDescending { it.totalDataBytes }
            AppSortOption.CACHE_SIZE -> filtered.sortedByDescending { it.cacheBytes }
            AppSortOption.LAUNCH_COUNT -> filtered.sortedByDescending { it.launchCount }
            AppSortOption.LAST_USED -> filtered.sortedByDescending { it.lastUsedMillis }
        }
    }
}
