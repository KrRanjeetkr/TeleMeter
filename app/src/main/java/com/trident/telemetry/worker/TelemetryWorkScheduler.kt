package com.trident.telemetry.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Owns scheduling of [TelemetrySyncWorker]:
 *  - a unique periodic job that runs every 30 minutes (survives reboots once re-registered),
 *  - a unique one-shot job used on app launch / BOOT_COMPLETED for an immediate snapshot.
 */
@Singleton
class TelemetryWorkScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val workManager: WorkManager get() = WorkManager.getInstance(context)

    /** Register the 30-minute periodic sync if it isn't already scheduled. */
    fun ensurePeriodicSyncScheduled() {
        val request = PeriodicWorkRequestBuilder<TelemetrySyncWorker>(
            SYNC_INTERVAL_MINUTES, TimeUnit.MINUTES
        )
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                BACKOFF_SECONDS,
                TimeUnit.SECONDS
            )
            .addTag(TAG)
            .build()

        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            // KEEP: don't reset the schedule each launch; only create it if missing.
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    /** Capture a snapshot right now (coalesced so rapid triggers don't stack up). */
    fun triggerImmediateSync() {
        val request = OneTimeWorkRequestBuilder<TelemetrySyncWorker>()
            .addTag(TAG)
            .build()

        workManager.enqueueUniqueWork(
            ONESHOT_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request
        )
    }

    private companion object {
        const val SYNC_INTERVAL_MINUTES = 30L
        const val BACKOFF_SECONDS = 30L
        const val TAG = "telemetry-sync"
        const val PERIODIC_WORK_NAME = "telemetry-sync-periodic"
        const val ONESHOT_WORK_NAME = "telemetry-sync-oneshot"
    }
}
