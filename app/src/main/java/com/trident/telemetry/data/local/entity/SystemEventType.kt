package com.trident.telemetry.data.local.entity

/**
 * Type tag persisted in [SystemEventLogEntity.eventType].
 */
enum class SystemEventType(val label: String) {
    INSTALL("Installed"),
    UPDATE("Updated"),
    UNINSTALL("Uninstalled"),
    UNLOCK("Unlocked");

    companion object {
        fun fromName(value: String?): SystemEventType? = entries.firstOrNull { it.name == value }
    }
}
