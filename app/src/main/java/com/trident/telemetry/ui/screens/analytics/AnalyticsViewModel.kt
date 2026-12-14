package com.trident.telemetry.ui.screens.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trident.telemetry.core.util.DateKeys
import com.trident.telemetry.data.local.dao.AppDailyStatDao
import com.trident.telemetry.data.local.dao.DailyDataTotal
import com.trident.telemetry.data.local.dao.DailyTotal
import com.trident.telemetry.data.local.dao.HourlyMetricDao
import com.trident.telemetry.data.local.dao.DailyPeakTemp
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class AnalyticsUiState(
    val dailyScreenTime: List<DailyTotal> = emptyList(),
    val dailyData: List<DailyDataTotal> = emptyList(),
    val peakTemp: List<DailyPeakTemp> = emptyList()
)

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    appDailyStatDao: AppDailyStatDao,
    hourlyMetricDao: HourlyMetricDao
) : ViewModel() {

    // Only look back this many days (e.g. 7 -> today plus the previous 6).
    private val fromDateKey = DateKeys.dateKeyDaysAgo(WINDOW_DAYS - 1)

    // Combine the three daily rollups into one state. Each DAO flow re-emits when its table
    // changes, so the charts stay live.
    val uiState: StateFlow<AnalyticsUiState> = combine(
        appDailyStatDao.observeDailyScreenTimeSince(fromDateKey),
        appDailyStatDao.observeDailyDataSince(fromDateKey),
        hourlyMetricDao.observePeakTempSince(fromDateKey)
    ) { screenTime, data, temp ->
        AnalyticsUiState(
            dailyScreenTime = screenTime,
            dailyData = data,
            peakTemp = temp
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnalyticsUiState())

    companion object {
        const val WINDOW_DAYS = 7
    }
}
