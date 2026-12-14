package com.trident.telemetry.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.trident.telemetry.core.util.Formatters
import com.trident.telemetry.domain.model.DeviceHealth
import com.trident.telemetry.domain.model.ThermalStatus
import com.trident.telemetry.ui.theme.AccentAmber
import com.trident.telemetry.ui.theme.AccentCyan
import com.trident.telemetry.ui.theme.AccentEmerald
import com.trident.telemetry.ui.theme.ElevatedCard
import com.trident.telemetry.ui.theme.StatusDanger
import com.trident.telemetry.ui.theme.StatusWarn
import com.trident.telemetry.ui.theme.SubtleBorder
import com.trident.telemetry.ui.theme.TextMuted
import com.trident.telemetry.ui.theme.TextPrimary
import com.trident.telemetry.ui.theme.TextSecondary

@Composable
private fun KpiShell(
    title: String,
    accent: Color,
    modifier: Modifier = Modifier,
    content: @Composable ColumnKpi.() -> Unit
) {
    Box(
        modifier = modifier
            .height(132.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ElevatedCard)
            .border(1.dp, SubtleBorder, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(accent)
                )
                Spacer(Modifier.size(6.dp))
                Text(
                    text = title.uppercase(),
                    color = TextMuted,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(6.dp))
            ColumnKpi.content()
        }
    }
}

/** Marker receiver so KPI content reads clearly. */
object ColumnKpi

@Composable
fun ScreenTimeKpi(
    totalMs: Long,
    unlockCount: Int,
    trendPercent: Int,
    sparkline: List<Float>,
    modifier: Modifier = Modifier
) {
    KpiShell("Screen Time", AccentEmerald, modifier) {
        Text(
            text = Formatters.duration(totalMs),
            color = TextPrimary,
            style = MaterialTheme.typography.titleLarge
        )
        Text(text = "Today", color = TextMuted, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(2.dp))
        Text(
            text = "$unlockCount unlocks • ${Formatters.trend(trendPercent)}",
            color = if (trendPercent >= 0) AccentEmerald else StatusWarn,
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(4.dp))
        Sparkline(
            values = sparkline,
            color = AccentEmerald,
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
        )
    }
}

@Composable
fun CacheKpi(
    reclaimableBytes: Long,
    appsWithCache: Int,
    onQuickClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    KpiShell("App Cache", AccentAmber, modifier) {
        Text(
            text = Formatters.gigabytes(reclaimableBytes),
            color = TextPrimary,
            style = MaterialTheme.typography.titleLarge
        )
        Text(text = "Reclaimable", color = TextMuted, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(2.dp))
        Text(
            text = "$appsWithCache apps with cache",
            color = TextSecondary,
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(AccentAmber.copy(alpha = 0.16f))
                .border(1.dp, AccentAmber.copy(alpha = 0.5f), RoundedCornerShape(50))
                .clickable { onQuickClear() }
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = "⚡ Quick Clear",
                color = AccentAmber,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun InternetKpi(
    totalBytes: Long,
    wifiBytes: Long,
    mobileBytes: Long,
    modifier: Modifier = Modifier
) {
    val wifiFraction = if (totalBytes > 0) wifiBytes.toFloat() / totalBytes.toFloat() else 0f
    KpiShell("Internet Usage", AccentCyan, modifier) {
        Text(
            text = Formatters.gigabytes(totalBytes),
            color = TextPrimary,
            style = MaterialTheme.typography.titleLarge
        )
        Text(text = "Total", color = TextMuted, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(2.dp))
        Text(
            text = "${Formatters.bytes(wifiBytes)} Wi-Fi • ${Formatters.bytes(mobileBytes)} Mobile",
            color = TextSecondary,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1
        )
        Spacer(Modifier.height(8.dp))
        DualProgressBar(
            leftFraction = wifiFraction,
            leftColor = AccentCyan,
            rightColor = AccentEmerald
        )
    }
}

@Composable
fun DeviceHealthKpi(
    health: DeviceHealth,
    modifier: Modifier = Modifier
) {
    val thermalColor = when (health.thermalStatus) {
        ThermalStatus.OPTIMAL -> AccentEmerald
        ThermalStatus.NORMAL -> AccentCyan
        ThermalStatus.WARM -> StatusWarn
        ThermalStatus.THROTTLING -> StatusDanger
    }
    // Map ~20°C..45°C to the thermal bar.
    val thermalFraction = ((health.temperatureCelsius - 20f) / 25f).coerceIn(0f, 1f)
    KpiShell("Device Health", thermalColor, modifier) {
        Text(
            text = Formatters.temperature(health.temperatureCelsius),
            color = TextPrimary,
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            text = health.thermalStatus.displayName,
            color = thermalColor,
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(6.dp))
        ProgressBar(fraction = thermalFraction, color = thermalColor)
        Spacer(Modifier.height(6.dp))
        Text(
            text = "${health.batteryPercent}% • ${health.batteryHealth.displayName}",
            color = TextSecondary,
            style = MaterialTheme.typography.bodySmall
        )
    }
}
