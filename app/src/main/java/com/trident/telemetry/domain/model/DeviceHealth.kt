package com.trident.telemetry.domain.model

/**
 * Live device health snapshot streamed from battery + power manager.
 */
data class DeviceHealth(
    val temperatureCelsius: Float,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val batteryHealth: BatteryHealth,
    val thermalStatus: ThermalStatus
) {
    companion object {
        val UNKNOWN = DeviceHealth(
            temperatureCelsius = 0f,
            batteryPercent = 0,
            isCharging = false,
            batteryHealth = BatteryHealth.UNKNOWN,
            thermalStatus = ThermalStatus.OPTIMAL
        )
    }
}

enum class BatteryHealth(val displayName: String) {
    GOOD("Good"),
    OVERHEAT("Overheat"),
    COLD("Cold"),
    DEAD("Dead"),
    OVER_VOLTAGE("Over Voltage"),
    FAILURE("Failure"),
    UNKNOWN("Unknown")
}

/**
 * Normalized classification of [android.os.PowerManager.getCurrentThermalStatus].
 */
enum class ThermalStatus(val displayName: String) {
    OPTIMAL("Optimal"),
    NORMAL("Normal"),
    WARM("Warm"),
    THROTTLING("Throttling")
}
