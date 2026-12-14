package com.trident.telemetry.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.trident.telemetry.data.local.entity.HourlyMetricEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HourlyMetricDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(metric: HourlyMetricEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(metrics: List<HourlyMetricEntity>)

    @Query("SELECT * FROM hourly_metric WHERE dateKey = :dateKey ORDER BY hour ASC")
    fun observeForDay(dateKey: String): Flow<List<HourlyMetricEntity>>

    @Query("SELECT * FROM hourly_metric WHERE dateKey = :dateKey ORDER BY hour ASC")
    suspend fun getForDay(dateKey: String): List<HourlyMetricEntity>

    /** Peak temperature per day for the Analytics temperature-history chart. */
    @Query(
        """
        SELECT dateKey AS dateKey, MAX(avgTempCelsius) AS peakTemp
        FROM hourly_metric
        WHERE dateKey >= :fromDateKey AND avgTempCelsius > 0
        GROUP BY dateKey
        ORDER BY dateKey ASC
        """
    )
    fun observePeakTempSince(fromDateKey: String): Flow<List<DailyPeakTemp>>

    @Query("DELETE FROM hourly_metric WHERE dateKey < :beforeDateKey")
    suspend fun purgeBefore(beforeDateKey: String)
}

/** Projection: peak temperature for a single day. */
data class DailyPeakTemp(
    val dateKey: String,
    val peakTemp: Float
)
