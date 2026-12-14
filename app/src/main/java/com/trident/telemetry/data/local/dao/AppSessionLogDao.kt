package com.trident.telemetry.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.trident.telemetry.data.local.entity.AppSessionLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AppSessionLogDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(session: AppSessionLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(sessions: List<AppSessionLogEntity>)

    @Query("SELECT * FROM app_session_log ORDER BY startTimeMillis DESC LIMIT :limit")
    fun observeRecent(limit: Int = 500): Flow<List<AppSessionLogEntity>>

    @Query(
        """
        SELECT * FROM app_session_log
        WHERE packageName = :packageName AND startTimeMillis >= :sinceMillis
        ORDER BY startTimeMillis DESC
        """
    )
    suspend fun getForPackageSince(packageName: String, sinceMillis: Long): List<AppSessionLogEntity>

    @Query(
        """
        SELECT * FROM app_session_log
        WHERE startTimeMillis BETWEEN :startMillis AND :endMillis
        ORDER BY startTimeMillis DESC
        """
    )
    fun observeBetween(startMillis: Long, endMillis: Long): Flow<List<AppSessionLogEntity>>

    /** Avoid double-logging the same session across sync runs. */
    @Query(
        """
        SELECT COUNT(*) FROM app_session_log
        WHERE packageName = :packageName
          AND startTimeMillis = :startTimeMillis
          AND endTimeMillis = :endTimeMillis
        """
    )
    suspend fun exists(packageName: String, startTimeMillis: Long, endTimeMillis: Long): Int

    @Query("DELETE FROM app_session_log WHERE startTimeMillis < :beforeMillis")
    suspend fun purgeBefore(beforeMillis: Long)
}
