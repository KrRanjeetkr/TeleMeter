package com.trident.telemetry.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trident.telemetry.core.util.Formatters
import com.trident.telemetry.domain.model.AppRecord
import com.trident.telemetry.domain.model.AppSortOption
import com.trident.telemetry.domain.model.CategoryUsage
import com.trident.telemetry.ui.components.AppRecordRow
import com.trident.telemetry.ui.components.CacheKpi
import com.trident.telemetry.ui.components.ChipRow
import com.trident.telemetry.ui.components.DeviceHealthKpi
import com.trident.telemetry.ui.components.DonutChart
import com.trident.telemetry.ui.components.EmptyHint
import com.trident.telemetry.ui.components.HourlyScreenTempChart
import com.trident.telemetry.ui.components.InternetKpi
import com.trident.telemetry.ui.components.ScreenTimeKpi
import com.trident.telemetry.ui.components.SearchField
import com.trident.telemetry.ui.components.SectionHeader
import com.trident.telemetry.ui.components.TelemetryCard
import com.trident.telemetry.ui.theme.TextMuted
import com.trident.telemetry.ui.theme.TextPrimary
import com.trident.telemetry.ui.theme.TextSecondary

/**
 * Primary dashboard: KPI cards, hourly screen-time/temperature chart, category breakdown,
 * and the searchable/sortable master list of per-app records.
 */
@Composable
fun HomeScreen(
    onNavigateToStorage: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        // 1. Title header.
        item {
            Column {
                Text(
                    text = "Dashboard",
                    color = TextPrimary,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Today's device telemetry",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        // 2. Four KPI cards in a 2x2 grid.
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ScreenTimeKpi(
                        totalMs = state.screenTime.totalForegroundMs,
                        unlockCount = state.screenTime.unlockCount,
                        trendPercent = state.screenTime.trendPercent,
                        sparkline = state.sparkline,
                        modifier = Modifier.weight(1f)
                    )
                    CacheKpi(
                        reclaimableBytes = state.storage.reclaimableCacheBytes,
                        appsWithCache = state.storage.appsWithSignificantCache,
                        onQuickClear = onNavigateToStorage,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InternetKpi(
                        totalBytes = state.network.totalBytes,
                        wifiBytes = state.network.totalWifiBytes,
                        mobileBytes = state.network.totalMobileBytes,
                        modifier = Modifier.weight(1f)
                    )
                    DeviceHealthKpi(
                        health = state.health,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3. Hourly screen-time bars + temperature curve.
        item {
            TelemetryCard {
                SectionHeader(
                    title = "Screen Time & Temperature",
                    trailing = Formatters.duration(state.screenTime.totalForegroundMs)
                )
                Spacer(Modifier.height(14.dp))
                HourlyScreenTempChart(
                    screenTimeMs = state.hourlyScreenTimeMs,
                    tempCelsius = state.hourlyTempC,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                )
            }
        }

        // 4. Category donut (only when there is usage to show).
        if (state.categories.isNotEmpty()) {
            item { CategoryCard(categories = state.categories) }
        }

        // 5. Search box + sort chips for the records list.
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "All App Records",
                    trailing = "${state.records.size} of ${state.trackedAppCount}"
                )
                SearchField(
                    value = state.query,
                    onValueChange = viewModel::onQueryChange
                )
                ChipRow(
                    options = AppSortOption.entries,
                    selected = state.sort,
                    label = { it.label },
                    onSelect = viewModel::onSortChange
                )
            }
        }

        // 6. One row per app; tapping a row opens that app's system "App info" screen.
        if (state.records.isEmpty()) {
            item {
                EmptyHint(
                    text = if (state.loading) "Loading telemetry…" else "No app activity recorded yet."
                )
            }
        } else {
            items(state.records, key = { it.packageName }) { record ->
                RecordItem(record, onClick = { viewModel.openAppInfo(record.packageName) })
            }
        }
    }
}

@Composable
private fun CategoryCard(categories: List<CategoryUsage>) {
    val top = categories.take(6)
    val slices = top.map { Color(it.category.accentHex) to it.percentShare }
    val totalMs = categories.sumOf { it.totalForegroundMs }

    TelemetryCard {
        SectionHeader(title = "Screen Time by Category")
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            DonutChart(slices = slices) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = Formatters.duration(totalMs),
                        color = TextPrimary,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "total",
                        color = TextMuted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                top.forEach { usage ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(usage.category.accentHex))
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = usage.category.displayName,
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${(usage.percentShare * 100).toInt()}%",
                            color = TextPrimary,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordItem(record: AppRecord, onClick: () -> Unit) {
    AppRecordRow(record = record, onClick = onClick)
}
