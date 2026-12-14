package com.trident.telemetry.ui.screens.analytics

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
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
import com.trident.telemetry.ui.components.BarSeriesChart
import com.trident.telemetry.ui.components.EmptyHint
import com.trident.telemetry.ui.components.GroupedBarChart
import com.trident.telemetry.ui.components.LineSeriesChart
import com.trident.telemetry.ui.components.SectionHeader
import com.trident.telemetry.ui.components.TelemetryCard
import com.trident.telemetry.ui.theme.AccentCyan
import com.trident.telemetry.ui.theme.AccentEmerald
import com.trident.telemetry.ui.theme.StatusDanger
import com.trident.telemetry.ui.theme.TextMuted
import com.trident.telemetry.ui.theme.TextPrimary
import com.trident.telemetry.ui.theme.TextSecondary

/**
 * Multi-day trends: daily screen time, Wi-Fi vs mobile data, and peak temperature history.
 */
@Composable
fun AnalyticsScreen(viewModel: AnalyticsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val hasData = state.dailyScreenTime.isNotEmpty() ||
        state.dailyData.isNotEmpty() ||
        state.peakTemp.isNotEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Analytics",
                    color = TextPrimary,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Last ${AnalyticsViewModel.WINDOW_DAYS} days",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        if (!hasData) {
            item {
                EmptyHint(text = "Not enough history yet — trends appear after a few days of tracking.")
            }
            return@LazyColumn
        }

        item {
            val hours = state.dailyScreenTime.map { it.totalMs / 3_600_000f }
            val totalMs = state.dailyScreenTime.sumOf { it.totalMs }
            TelemetryCard {
                SectionHeader(
                    title = "Daily Screen Time",
                    trailing = Formatters.duration(totalMs)
                )
                Spacer(Modifier.height(14.dp))
                BarSeriesChart(
                    values = hours,
                    color = AccentEmerald,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                )
            }
        }

        item {
            val wifi = state.dailyData.map { it.wifiBytes / 1_048_576f }   // MB
            val mobile = state.dailyData.map { it.mobileBytes / 1_048_576f }
            val totalWifi = state.dailyData.sumOf { it.wifiBytes }
            val totalMobile = state.dailyData.sumOf { it.mobileBytes }
            TelemetryCard {
                SectionHeader(
                    title = "Data Consumption",
                    trailing = Formatters.bytes(totalWifi + totalMobile)
                )
                Spacer(Modifier.height(14.dp))
                GroupedBarChart(
                    seriesA = wifi,
                    seriesB = mobile,
                    colorA = AccentCyan,
                    colorB = AccentEmerald,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                )
                Spacer(Modifier.height(10.dp))
                Row {
                    Legend(AccentCyan, "Wi-Fi ${Formatters.bytes(totalWifi)}")
                    Spacer(Modifier.width(16.dp))
                    Legend(AccentEmerald, "Mobile ${Formatters.bytes(totalMobile)}")
                }
            }
        }

        item {
            val temps = state.peakTemp.map { it.peakTemp }
            val maxTemp = temps.maxOrNull() ?: 0f
            TelemetryCard {
                SectionHeader(
                    title = "Peak Temperature",
                    trailing = if (maxTemp > 0f) Formatters.temperature(maxTemp) else "—"
                )
                Spacer(Modifier.height(14.dp))
                if (temps.size < 2) {
                    EmptyHint(text = "Temperature history needs at least two days of data.")
                } else {
                    LineSeriesChart(
                        values = temps,
                        color = StatusDanger,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(50))
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            color = TextMuted,
            style = MaterialTheme.typography.labelSmall
        )
    }
}
