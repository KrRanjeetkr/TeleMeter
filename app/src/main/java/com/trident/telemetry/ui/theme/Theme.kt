package com.trident.telemetry.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

/**
 * Always-dark telemetry theme. The app is a system launcher, so it stays on the deep-slate
 * palette regardless of the system light/dark setting.
 */
private val TelemetryColorScheme = darkColorScheme(
    primary = AccentCyan,
    onPrimary = DeepSlate,
    secondary = AccentPurple,
    onSecondary = DeepSlate,
    tertiary = AccentEmerald,
    onTertiary = DeepSlate,
    background = DeepSlate,
    onBackground = TextPrimary,
    surface = ElevatedCard,
    onSurface = TextPrimary,
    surfaceVariant = CardElevated2,
    onSurfaceVariant = TextSecondary,
    outline = SubtleBorder,
    error = StatusDanger,
    onError = TextPrimary
)

@Composable
fun TelemetryTheme(
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TelemetryColorScheme,
        typography = TelemetryTypography,
        content = content
    )
}
