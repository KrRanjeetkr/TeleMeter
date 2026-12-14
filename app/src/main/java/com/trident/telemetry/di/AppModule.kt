package com.trident.telemetry.di

import android.content.Context
import com.trident.telemetry.data.local.TelemetryDatabase
import com.trident.telemetry.data.local.dao.AppDailyStatDao
import com.trident.telemetry.data.local.dao.AppSessionLogDao
import com.trident.telemetry.data.local.dao.HourlyMetricDao
import com.trident.telemetry.data.local.dao.SystemEventLogDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import javax.inject.Singleton

/**
 * Application-wide Hilt bindings: the Room database + its DAOs, and the IO dispatcher
 * that every telemetry repository runs its framework queries on.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideTelemetryDatabase(
        @ApplicationContext context: Context
    ): TelemetryDatabase = TelemetryDatabase.getInstance(context)

    @Provides
    fun provideAppDailyStatDao(db: TelemetryDatabase): AppDailyStatDao = db.appDailyStatDao()

    @Provides
    fun provideAppSessionLogDao(db: TelemetryDatabase): AppSessionLogDao = db.appSessionLogDao()

    @Provides
    fun provideHourlyMetricDao(db: TelemetryDatabase): HourlyMetricDao = db.hourlyMetricDao()

    @Provides
    fun provideSystemEventLogDao(db: TelemetryDatabase): SystemEventLogDao = db.systemEventLogDao()

    /**
     * Unqualified IO dispatcher used by the telemetry repositories. Kept simple (single
     * dispatcher) because every repository offloads blocking framework calls to IO.
     */
    @Provides
    @Singleton
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO
}
