package com.trident.telemetry.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.trident.telemetry.data.local.entity.SystemEventLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SystemEventLogDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(event: SystemEventLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(events: List<SystemEventLogEntity>)

    @Query("SELECT * FROM system_event_log ORDER BY timestampMillis DESC LIMIT :limit")
    fun observeRecent(limit: Int = 500): Flow<List<SystemEventLogEntity>>

    @Query(
        """
        SELECT * FROM system_event_log
        WHERE eventType IN (:eventTypes)
        ORDER BY timestampMillis DESC
        LIMIT :limit
        """
    )
    fun observeByTypes(eventTypes: List<String>, limit: Int = 500): Flow<List<SystemEventLogEntity>>

    @Query(
        """
        SELECT COUNT(*) FROM system_event_log
        WHERE eventType = :eventType AND timestampMillis BETWEEN :startMillis AND :endMillis
        """
    )
    suspend fun countOfTypeBetween(eventType: String, startMillis: Long, endMillis: Long): Int

    @Query("DELETE FROM system_event_log WHERE timestampMillis < :beforeMillis")
    suspend fun purgeBefore(beforeMillis: Long)
}
