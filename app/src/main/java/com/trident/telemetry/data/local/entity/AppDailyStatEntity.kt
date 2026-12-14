package com.trident.telemetry.data.local.entity

import androidx.room.Entity
import androidx.room.Index

/**
 * Daily per-app aggregated telemetry snapshot. One row per (day, package).
 *
 * Persisted by [com.trident.telemetry.worker.TelemetrySyncWorker] so history survives
 * Android's ~7-day UsageStats purge window.
 */
@Entity(
    tableName = "app_daily_stat",
    primaryKeys = ["dateKey", "packageName"],
    indices = [Index(value = ["dateKey"]), Index(value = ["category"])]
)
data class AppDailyStatEntity(
    val dateKey: String,            // YYYY-MM-DD (device local time)
    val packageName: String,
    val appName: String,
    val category: String,           // AppCategory.name
    val foregroundTimeMs: Long,
    val wifiBytes: Long,
    val mobileBytes: Long,
    val cacheBytes: Long,
    val launchCount: Int,
    val lastUsedMillis: Long
)
