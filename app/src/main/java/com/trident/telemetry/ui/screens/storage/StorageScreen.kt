package com.trident.telemetry.ui.screens.storage

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trident.telemetry.core.util.Formatters
import com.trident.telemetry.domain.model.AppStorageInfo
import com.trident.telemetry.ui.components.AppIcon
import com.trident.telemetry.ui.components.EmptyHint
import com.trident.telemetry.ui.components.SectionHeader
import com.trident.telemetry.ui.components.TelemetryCard
import com.trident.telemetry.ui.theme.AccentAmber
import com.trident.telemetry.ui.theme.AccentEmerald
import com.trident.telemetry.ui.theme.DeepSlate
import com.trident.telemetry.ui.theme.TextMuted
import com.trident.telemetry.ui.theme.TextPrimary
import com.trident.telemetry.ui.theme.TextSecondary

/**
 * Storage overview: a device cache headline, a one-tap "Clear Cache" that wipes only THIS app's
 * cache & temp files (its data/settings are kept and no other app is touched), and a read-only
 * per-app cache breakdown.
 */
@Composable
fun StorageScreen(viewModel: StorageViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val summary = state.summary
    val cacheApps = summary.perApp.filter { it.cacheBytes > 0L }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Storage",
                    color = TextPrimary,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "App cache & storage footprint",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        item {
            TelemetryCard {
                Text(
                    text = "DEVICE APP CACHE",
                    color = TextMuted,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = Formatters.gigabytes(summary.totalCacheBytes),
                    color = AccentAmber,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Row {
                    StatCell("Total cache", Formatters.bytes(summary.totalCacheBytes), Modifier.weight(1f))
                    StatCell("Apps with cache", summary.appsWithSignificantCache.toString(), Modifier.weight(1f))
                    StatCell("App data", Formatters.bytes(summary.totalDataBytes), Modifier.weight(1f))
                }

                Spacer(Modifier.height(14.dp))
                ClearCacheButton(clearing = state.clearing, onClick = { viewModel.clearCache() })

                state.lastFreedBytes?.let { freed ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (freed > 0L)
                            "Freed ${Formatters.bytes(freed)} of this app's cache & temp files."
                        else
                            "This app's cache is already clean.",
                        color = AccentEmerald,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Clears only this app's cache & temp files. Your data and settings are " +
                        "kept, and no other app is opened. The list below is the cache held by each app.",
                    color = TextMuted,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        item {
            SectionHeader(title = "Cache by App", trailing = "${cacheApps.size} apps")
        }

        if (cacheApps.isEmpty()) {
            item {
                EmptyHint(
                    text = if (state.loading) "Scanning storage…" else "No app cache detected."
                )
            }
        } else {
            items(cacheApps, key = { it.packageName }) { app ->
                StorageRow(app = app)
            }
        }
    }
}

/** Full-width primary action that triggers the one-tap cache & temp cleanup. */
@Composable
private fun ClearCacheButton(clearing: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AccentEmerald.copy(alpha = if (clearing) 0.5f else 1f))
            .clickable(enabled = !clearing, onClick = onClick)
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (clearing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = DeepSlate
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = if (clearing) "Clearing…" else "Clear Cache",
                color = DeepSlate,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun StatCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = value,
            color = TextPrimary,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = label,
            color = TextMuted,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun StorageRow(app: AppStorageInfo) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        AppIcon(packageName = app.packageName, appName = app.appName, size = 42.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.appName,
                color = TextPrimary,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${Formatters.bytes(app.cacheBytes)} cache • ${Formatters.bytes(app.totalBytes)} total",
                color = TextMuted,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = Formatters.bytes(app.cacheBytes),
            color = TextSecondary,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}
