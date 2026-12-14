package com.trident.telemetry.data.repository

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import com.trident.telemetry.domain.model.BatteryHealth
import com.trident.telemetry.domain.model.DeviceHealth
import com.trident.telemetry.domain.model.ThermalStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Streams live device health from the sticky ACTION_BATTERY_CHANGED broadcast:
 * temperature (°C), battery %, charging state, and battery-health status.
 * Thermal status is read from [PowerManager.getCurrentThermalStatus] (API 29+).
 */
@Singleton
class DeviceHealthRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val powerManager: PowerManager =
        context.getSystemService(Context.POWER_SERVICE) as PowerManager

    /**
     * Cold [Flow] that emits a fresh [DeviceHealth] whenever the battery broadcast fires.
     * The sticky broadcast delivers an immediate initial value on registration.
     */
    fun observeDeviceHealth(): Flow<DeviceHealth> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent == null) return
                trySend(intent.toDeviceHealth())
            }
        }

        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        // registerReceiver with a sticky intent returns the current battery state synchronously.
        val sticky = context.registerReceiver(receiver, filter)
        if (sticky != null) {
            trySend(sticky.toDeviceHealth())
        }

        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }.distinctUntilChanged()

    /** One-shot snapshot (used by the sync worker and quick reads). */
    fun currentDeviceHealth(): DeviceHealth {
        val sticky = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        return sticky?.toDeviceHealth() ?: DeviceHealth.UNKNOWN
    }

    private fun Intent.toDeviceHealth(): DeviceHealth {
        val tempTenthsC = getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
        val temperatureCelsius = tempTenthsC / 10f

        val level = getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val batteryPercent = if (level >= 0 && scale > 0) {
            (level * 100 / scale)
        } else 0

        val status = getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val health = when (getIntExtra(BatteryManager.EXTRA_HEALTH, -1)) {
            BatteryManager.BATTERY_HEALTH_GOOD -> BatteryHealth.GOOD
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> BatteryHealth.OVERHEAT
            BatteryManager.BATTERY_HEALTH_COLD -> BatteryHealth.COLD
            BatteryManager.BATTERY_HEALTH_DEAD -> BatteryHealth.DEAD
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> BatteryHealth.OVER_VOLTAGE
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> BatteryHealth.FAILURE
            else -> BatteryHealth.UNKNOWN
        }

        return DeviceHealth(
            temperatureCelsius = temperatureCelsius,
            batteryPercent = batteryPercent,
            isCharging = isCharging,
            batteryHealth = health,
            thermalStatus = currentThermalStatus()
        )
    }

    private fun currentThermalStatus(): ThermalStatus {
        return when (powerManager.currentThermalStatus) {
            PowerManager.THERMAL_STATUS_NONE -> ThermalStatus.OPTIMAL
            PowerManager.THERMAL_STATUS_LIGHT -> ThermalStatus.NORMAL
            PowerManager.THERMAL_STATUS_MODERATE -> ThermalStatus.WARM
            PowerManager.THERMAL_STATUS_SEVERE,
            PowerManager.THERMAL_STATUS_CRITICAL,
            PowerManager.THERMAL_STATUS_EMERGENCY,
            PowerManager.THERMAL_STATUS_SHUTDOWN -> ThermalStatus.THROTTLING
            else -> ThermalStatus.OPTIMAL
        }
    }
}
