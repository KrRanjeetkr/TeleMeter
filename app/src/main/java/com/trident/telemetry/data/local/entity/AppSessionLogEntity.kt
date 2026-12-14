package com.trident.telemetry.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One chronological foreground session (open -> close) for a package.
 */
@Entity(
    tableName = "app_session_log",
    indices = [
        Index(value = ["packageName"]),
        Index(value = ["startTimeMillis"])
    ]
)
data class AppSessionLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val packageName: String,
    val appName: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val durationMs: Long
)
