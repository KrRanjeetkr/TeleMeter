package com.trident.telemetry.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trident.telemetry.core.util.Formatters
import com.trident.telemetry.domain.model.AppRecord
import com.trident.telemetry.ui.theme.TextMuted
import com.trident.telemetry.ui.theme.TextPrimary

/**
 * One row in the ALL APP RECORDS master list: real icon, name, single-line telemetry
 * summary, and a color-coded category pill.
 */
@Composable
fun AppRecordRow(
    record: AppRecord,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(packageName = record.packageName, appName = record.appName, size = 42.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = record.appName,
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(8.dp))
                CategoryPill(record.category)
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = telemetrySummary(record),
                color = TextMuted,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun telemetrySummary(r: AppRecord): String = buildString {
    append(Formatters.duration(r.foregroundTimeMs))
    append(" • ")
    append(Formatters.bytes(r.totalDataBytes))
    append(" Data • ")
    append(Formatters.bytes(r.cacheBytes))
    append(" Cache • ")
    append("${r.launchCount} Launches")
    if (r.lastUsedMillis > 0) {
        append(" • ")
        append(Formatters.relativeTime(r.lastUsedMillis))
    }
}
