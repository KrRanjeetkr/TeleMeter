package com.trident.telemetry.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.trident.telemetry.data.local.entity.AppDailyStatEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDailyStatDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stat: AppDailyStatEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(stats: List<AppDailyStatEntity>)

    @Query("SELECT * FROM app_daily_stat WHERE dateKey = :dateKey ORDER BY foregroundTimeMs DESC")
    fun observeForDay(dateKey: String): Flow<List<AppDailyStatEntity>>

    @Query("SELECT * FROM app_daily_stat WHERE dateKey = :dateKey ORDER BY foregroundTimeMs DESC")
    suspend fun getForDay(dateKey: String): List<AppDailyStatEntity>

    /** Daily total screen time across all apps, for the N-day trend charts. */
    @Query(
        """
        SELECT dateKey AS dateKey, SUM(foregroundTimeMs) AS totalMs
        FROM app_daily_stat
        WHERE dateKey >= :fromDateKey
        GROUP BY dateKey
        ORDER BY dateKey ASC
        """
    )
    fun observeDailyScreenTimeSince(fromDateKey: String): Flow<List<DailyTotal>>

    /** Daily Wi-Fi vs mobile totals for the data-consumption chart. */
    @Query(
        """
        SELECT dateKey AS dateKey,
               SUM(wifiBytes) AS wifiBytes,
               SUM(mobileBytes) AS mobileBytes
        FROM app_daily_stat
        WHERE dateKey >= :fromDateKey
        GROUP BY dateKey
        ORDER BY dateKey ASC
        """
    )
    fun observeDailyDataSince(fromDateKey: String): Flow<List<DailyDataTotal>>

    @Query("SELECT COUNT(DISTINCT packageName) FROM app_daily_stat WHERE dateKey = :dateKey")
    suspend fun trackedAppCount(dateKey: String): Int

    @Query("DELETE FROM app_daily_stat WHERE dateKey < :beforeDateKey")
    suspend fun purgeBefore(beforeDateKey: String)
}

/** Projection: total screen time for a single day. */
data class DailyTotal(
    val dateKey: String,
    val totalMs: Long
)

/** Projection: Wi-Fi vs mobile totals for a single day. */
data class DailyDataTotal(
    val dateKey: String,
    val wifiBytes: Long,
    val mobileBytes: Long
)
