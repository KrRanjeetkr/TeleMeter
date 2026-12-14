package com.trident.telemetry.ui.screens.logs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trident.telemetry.core.util.Formatters
import com.trident.telemetry.ui.components.ChipRow
import com.trident.telemetry.ui.components.EmptyHint
import com.trident.telemetry.ui.theme.AccentAmber
import com.trident.telemetry.ui.theme.AccentCyan
import com.trident.telemetry.ui.theme.AccentEmerald
import com.trident.telemetry.ui.theme.AccentPurple
import com.trident.telemetry.ui.theme.StatusDanger
import com.trident.telemetry.ui.theme.TextMuted
import com.trident.telemetry.ui.theme.TextPrimary
import com.trident.telemetry.ui.theme.TextSecondary

/**
 * Chronological audit trail: package installs/updates/uninstalls, screen unlocks,
 * and recorded foreground sessions, with a type filter.
 */
@Composable
fun AllLogsScreen(viewModel: LogsViewModel = hiltViewModel()) {
    val rows by viewModel.rows.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "All Logs",
                    color = TextPrimary,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "System events & app sessions",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        item {
            ChipRow(
                options = LogFilter.entries,
                selected = filter,
                label = { it.label },
                onSelect = viewModel::onFilterChange
            )
        }

        if (rows.isEmpty()) {
            item { EmptyHint(text = "No log entries recorded yet.") }
        } else {
            items(rows, key = { it.id }) { row -> LogRowItem(row) }
        }
    }
}

@Composable
private fun LogRowItem(row: LogRow) {
    val (icon, accent) = row.kind.visuals()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = row.title,
                color = TextPrimary,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = row.subtitle,
                color = TextMuted,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = Formatters.relativeTime(row.timestampMillis),
            color = TextSecondary,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

private fun LogKind.visuals(): Pair<ImageVector, Color> = when (this) {
    LogKind.INSTALL -> Icons.Outlined.Download to AccentEmerald
    LogKind.UPDATE -> Icons.Outlined.Sync to AccentCyan
    LogKind.UNINSTALL -> Icons.Outlined.Delete to StatusDanger
    LogKind.UNLOCK -> Icons.Outlined.LockOpen to AccentAmber
    LogKind.SESSION -> Icons.Outlined.Schedule to AccentPurple
}
