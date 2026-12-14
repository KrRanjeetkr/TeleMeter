package com.trident.telemetry.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.trident.telemetry.data.local.dao.AppDailyStatDao
import com.trident.telemetry.data.local.dao.AppSessionLogDao
import com.trident.telemetry.data.local.dao.HourlyMetricDao
import com.trident.telemetry.data.local.dao.SystemEventLogDao
import com.trident.telemetry.data.local.entity.AppDailyStatEntity
import com.trident.telemetry.data.local.entity.AppSessionLogEntity
import com.trident.telemetry.data.local.entity.HourlyMetricEntity
import com.trident.telemetry.data.local.entity.SystemEventLogEntity

@Database(
    entities = [
        AppDailyStatEntity::class,
        AppSessionLogEntity::class,
        HourlyMetricEntity::class,
        SystemEventLogEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class TelemetryDatabase : RoomDatabase() {

    abstract fun appDailyStatDao(): AppDailyStatDao
    abstract fun appSessionLogDao(): AppSessionLogDao
    abstract fun hourlyMetricDao(): HourlyMetricDao
    abstract fun systemEventLogDao(): SystemEventLogDao

    companion object {
        const val DB_NAME = "telemetry.db"

        @Volatile
        private var INSTANCE: TelemetryDatabase? = null

        /**
         * Process-wide singleton accessor. Primarily used by [TelemetryDatabase] consumers that
         * cannot receive the Hilt-provided instance (e.g. a [android.content.BroadcastReceiver]
         * created by the system before the Hilt entry point is convenient).
         */
        fun getInstance(context: Context): TelemetryDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: build(context.applicationContext).also { INSTANCE = it }
            }

        private fun build(context: Context): TelemetryDatabase =
            Room.databaseBuilder(context, TelemetryDatabase::class.java, DB_NAME)
                .fallbackToDestructiveMigration()
                .build()
    }
}
