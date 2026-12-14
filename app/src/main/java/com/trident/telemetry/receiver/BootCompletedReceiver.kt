package com.trident.telemetry.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.trident.telemetry.worker.TelemetryWorkScheduler
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Re-establishes the periodic telemetry sync after a reboot and captures an immediate
 * post-boot snapshot so no gap appears in the historical record.
 */
@AndroidEntryPoint
class BootCompletedReceiver : BroadcastReceiver() {

    @Inject
    lateinit var workScheduler: TelemetryWorkScheduler

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED -> {
                workScheduler.ensurePeriodicSyncScheduled()
                workScheduler.triggerImmediateSync()
            }
        }
    }
}
