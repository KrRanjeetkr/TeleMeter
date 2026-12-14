package com.trident.telemetry.ui.screens.logs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trident.telemetry.data.local.dao.AppSessionLogDao
import com.trident.telemetry.data.local.dao.SystemEventLogDao
import com.trident.telemetry.data.local.entity.AppSessionLogEntity
import com.trident.telemetry.data.local.entity.SystemEventLogEntity
import com.trident.telemetry.data.local.entity.SystemEventType
import com.trident.telemetry.core.util.Formatters
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Visual category of a single log row. */
enum class LogKind { INSTALL, UPDATE, UNINSTALL, UNLOCK, SESSION }

/** Top-level filter chips for the All Logs screen. */
enum class LogFilter(val label: String) {
    ALL("All"),
    PACKAGES("Packages"),
    UNLOCKS("Unlocks"),
    SESSIONS("Sessions")
}

/** One row rendered in the chronological log list. */
data class LogRow(
    val id: String,
    val timestampMillis: Long,
    val kind: LogKind,
    val title: String,
    val subtitle: String,
    val packageName: String?
)

@HiltViewModel
class LogsViewModel @Inject constructor(
    systemEventLogDao: SystemEventLogDao,
    appSessionLogDao: AppSessionLogDao
) : ViewModel() {

    private val _filter = MutableStateFlow(LogFilter.ALL)
    val filter: StateFlow<LogFilter> = _filter.asStateFlow()

    // Merge the two log tables and the selected filter into one list. Room pushes a fresh
    // emission whenever either table changes, and changing the filter re-runs this too, so the
    // UI always shows an up-to-date, correctly filtered list without any manual refresh.
    val rows: StateFlow<List<LogRow>> = combine(
        systemEventLogDao.observeRecent(400),
        appSessionLogDao.observeRecent(400),
        _filter
    ) { events, sessions, filter ->
        buildRows(events, sessions, filter)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onFilterChange(filter: LogFilter) {
        _filter.value = filter
    }

    private fun buildRows(
        events: List<SystemEventLogEntity>,
        sessions: List<AppSessionLogEntity>,
        filter: LogFilter
    ): List<LogRow> {
        val eventRows = events.mapNotNull { it.toRow() }
        val sessionRows = sessions.map { it.toRow() }

        val combined = when (filter) {
            LogFilter.ALL -> eventRows + sessionRows
            LogFilter.PACKAGES -> eventRows.filter {
                it.kind == LogKind.INSTALL || it.kind == LogKind.UPDATE || it.kind == LogKind.UNINSTALL
            }
            LogFilter.UNLOCKS -> eventRows.filter { it.kind == LogKind.UNLOCK }
            LogFilter.SESSIONS -> sessionRows
        }
        return combined.sortedByDescending { it.timestampMillis }
    }

    private fun SystemEventLogEntity.toRow(): LogRow? {
        val type = SystemEventType.fromName(eventType) ?: return null
        val kind = when (type) {
            SystemEventType.INSTALL -> LogKind.INSTALL
            SystemEventType.UPDATE -> LogKind.UPDATE
            SystemEventType.UNINSTALL -> LogKind.UNINSTALL
            SystemEventType.UNLOCK -> LogKind.UNLOCK
        }
        return LogRow(
            id = "event-$id",
            timestampMillis = timestampMillis,
            kind = kind,
            title = title,
            subtitle = details,
            packageName = packageName
        )
    }

    private fun AppSessionLogEntity.toRow(): LogRow = LogRow(
        id = "session-$id",
        timestampMillis = startTimeMillis,
        kind = LogKind.SESSION,
        title = appName,
        subtitle = "Foreground session • ${Formatters.duration(durationMs)}",
        packageName = packageName
    )
}
