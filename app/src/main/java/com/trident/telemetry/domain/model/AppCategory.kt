package com.trident.telemetry.domain.model

/**
 * Clean, display-friendly app categories derived from [android.content.pm.ApplicationInfo.category]
 * with keyword fallback for legacy apps that never declared a category.
 *
 * [accentHex] feeds the donut chart + category pills so colors stay consistent app-wide.
 */
enum class AppCategory(
    val displayName: String,
    val accentHex: Long
) {
    SOCIAL("Social", 0xFF38BDF8),
    VIDEO_MEDIA("Video & Media", 0xFFA855F7),
    PRODUCTIVITY("Productivity", 0xFF22C55E),
    GAMING("Gaming", 0xFFF97316),
    AUDIO("Audio & Music", 0xFFEC4899),
    NEWS("News", 0xFF14B8A6),
    MAPS("Maps & Travel", 0xFFEAB308),
    BROWSER("Browser", 0xFF60A5FA),
    UTILITIES("Utilities / Tools", 0xFF94A3B8),
    UNCATEGORIZED("Uncategorized", 0xFF64748B);

    companion object {
        /** Resolve by stored name safely (defaults to [UNCATEGORIZED] for unknown/legacy values). */
        fun fromStoredName(value: String?): AppCategory =
            entries.firstOrNull { it.name == value } ?: UNCATEGORIZED
    }
}
