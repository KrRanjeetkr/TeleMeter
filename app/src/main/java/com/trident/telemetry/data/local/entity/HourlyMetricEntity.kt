package com.trident.telemetry.data.local.entity

import androidx.room.Entity
import androidx.room.Index

/**
 * Hourly rollup of screen time + average temperature. One row per (day, hour).
 */
@Entity(
    tableName = "hourly_metric",
    primaryKeys = ["dateKey", "hour"],
    indices = [Index(value = ["dateKey"])]
)
data class HourlyMetricEntity(
    val dateKey: String,         // YYYY-MM-DD
    val hour: Int,               // 0..23
    val screenTimeMs: Long,
    val avgTempCelsius: Float
)
