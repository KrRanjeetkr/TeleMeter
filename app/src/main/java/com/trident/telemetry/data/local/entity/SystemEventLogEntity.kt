package com.trident.telemetry.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Audit trail of significant system events: package install/update/uninstall + screen unlocks.
 */
@Entity(
    tableName = "system_event_log",
    indices = [
        Index(value = ["timestampMillis"]),
        Index(value = ["eventType"])
    ]
)
data class SystemEventLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val eventType: String,        // SystemEventType.name: INSTALL, UPDATE, UNINSTALL, UNLOCK
    val packageName: String?,
    val title: String,
    val details: String,
    val timestampMillis: Long
)
