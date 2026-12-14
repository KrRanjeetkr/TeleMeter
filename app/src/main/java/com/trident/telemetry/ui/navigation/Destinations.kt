package com.trident.telemetry.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * The five bottom-navigation destinations of the launcher.
 */
enum class TelemetryDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME("home", "Home", Icons.Outlined.Dashboard),
    LOGS("logs", "All Logs", Icons.Outlined.ReceiptLong),
    DRAWER("drawer", "App Drawer", Icons.Outlined.Apps),
    STORAGE("storage", "Storage", Icons.Outlined.CleaningServices),
    ANALYTICS("analytics", "Analytics", Icons.Outlined.Insights);

    companion object {
        fun fromRoute(route: String?): TelemetryDestination =
            entries.firstOrNull { it.route == route } ?: HOME
    }
}
