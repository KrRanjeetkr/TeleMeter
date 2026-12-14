package com.trident.telemetry.core.util

import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Pure formatting helpers for telemetry values. No Android dependencies so they can be unit-tested
 * and reused freely in Compose.
 */
object Formatters {

    /** "4h 26m", "26m", "48s", "0m". */
    fun duration(ms: Long): String {
        if (ms <= 0L) return "0m"
        val hours = TimeUnit.MILLISECONDS.toHours(ms)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(ms) % 60
        val seconds = TimeUnit.MILLISECONDS.toSeconds(ms) % 60
        return when {
            hours > 0 -> "${hours}h ${minutes}m"
            minutes > 0 -> "${minutes}m"
            else -> "${seconds}s"
        }
    }

    /** Short duration for dense rows: "1h 12m", "3m". */
    fun durationShort(ms: Long): String = duration(ms)

    /** Byte count as a human string: "2.64 GB", "532 MB", "812 KB", "0 B". */
    fun bytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = 1024.0
        val mb = kb * 1024
        val gb = mb * 1024
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.0f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    /** Byte count in GB with 2 decimals, always: "4.82 GB". */
    fun gigabytes(bytes: Long): String {
        val gb = bytes / (1024.0 * 1024 * 1024)
        return String.format(Locale.US, "%.2f GB", gb)
    }

    /** Temperature: "32.5°C". */
    fun temperature(celsius: Float): String =
        String.format(Locale.US, "%.1f°C", celsius)

    /** Signed percentage trend: "+12% vs avg", "-5% vs avg", "— vs avg". */
    fun trend(percent: Int): String = when {
        percent > 0 -> "+$percent% vs avg"
        percent < 0 -> "$percent% vs avg"
        else -> "— vs avg"
    }

    /** "just now", "3m ago", "2h ago", "4d ago". */
    fun relativeTime(epochMillis: Long, now: Long = System.currentTimeMillis()): String {
        if (epochMillis <= 0L) return "never"
        val delta = (now - epochMillis).coerceAtLeast(0L)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(delta)
        val hours = TimeUnit.MILLISECONDS.toHours(delta)
        val days = TimeUnit.MILLISECONDS.toDays(delta)
        return when {
            minutes < 1 -> "just now"
            minutes < 60 -> "${minutes}m ago"
            hours < 24 -> "${hours}h ago"
            else -> "${days}d ago"
        }
    }

    /** Clock label for an epoch time: "14:05". */
    fun clock(epochMillis: Long): String {
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = epochMillis
        return String.format(
            Locale.US, "%02d:%02d",
            cal.get(java.util.Calendar.HOUR_OF_DAY),
            cal.get(java.util.Calendar.MINUTE)
        )
    }

    /** Two-digit hour-of-day label: "08", "22". */
    fun hourLabel(hour: Int): String = String.format(Locale.US, "%02d", hour)
}
