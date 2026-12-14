package com.trident.telemetry

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.trident.telemetry.worker.TelemetryWorkScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Application entry point.
 *
 * - Bootstraps Hilt dependency injection graph ([HiltAndroidApp]).
 * - Provides a custom [Configuration] so WorkManager can inject dependencies into
 *   [com.trident.telemetry.worker.TelemetrySyncWorker] via [HiltWorkerFactory].
 * - Enqueues the periodic telemetry sync on first process start.
 */
@HiltAndroidApp
class TelemetryApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var workScheduler: TelemetryWorkScheduler

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .build()

    override fun onCreate() {
        super.onCreate()
        // Ensure periodic + one-time (on-launch) telemetry snapshots are scheduled.
        workScheduler.ensurePeriodicSyncScheduled()
        workScheduler.triggerImmediateSync()
    }
}
