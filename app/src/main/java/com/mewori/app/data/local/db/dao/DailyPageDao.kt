package com.mewori.app.data.local.db.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.mewori.app.data.local.db.entity.DailyPageEntity
import kotlinx.coroutines.flow.Flow

data class DayMoodTuple(
    @ColumnInfo(name = "epoch_day")
    val epochDay: Long,
    @ColumnInfo(name = "mood")
    val mood: String,
)

@Dao
interface DailyPageDao {

    @Query("SELECT * FROM daily_pages WHERE epoch_day = :epochDay LIMIT 1")
    fun observeByEpochDay(epochDay: Long): Flow<DailyPageEntity?>

    @Query("SELECT * FROM daily_pages WHERE epoch_day = :epochDay LIMIT 1")
    suspend fun getByEpochDay(epochDay: Long): DailyPageEntity?

    @Query("SELECT * FROM daily_pages ORDER BY epoch_day DESC")
    fun observeAll(): Flow<List<DailyPageEntity>>

    @Query(
        """
        SELECT epoch_day FROM daily_pages
        WHERE epoch_day BETWEEN :startEpochDay AND :endEpochDay
          AND (TRIM(note_text, ' ' || char(9) || char(10) || char(13)) != '' OR background_image_uri IS NOT NULL OR mood IS NOT NULL)
        """
    )
    fun observeEpochDaysWithNotes(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<Long>>

    @Query(
        """
        SELECT epoch_day, mood FROM daily_pages
        WHERE epoch_day BETWEEN :startEpochDay AND :endEpochDay
          AND mood IS NOT NULL
        """
    )
    fun observeMoodsInRange(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<DayMoodTuple>>

    @Query(
        """
        SELECT epoch_day, mood FROM daily_pages
        WHERE epoch_day BETWEEN :startEpochDay AND :endEpochDay
          AND mood IS NOT NULL
        """
    )
    suspend fun getMoodsInRange(
        startEpochDay: Long,
        endEpochDay: Long,
    ): List<DayMoodTuple>

    @Upsert
    suspend fun upsert(page: DailyPageEntity)

    @Query("UPDATE daily_pages SET mood = NULL, updated_at_millis = :updatedAtMillis WHERE epoch_day = :epochDay AND mood IS NOT NULL")
    suspend fun clearMoodIfPresent(epochDay: Long, updatedAtMillis: Long)

    @Query("DELETE FROM daily_pages WHERE epoch_day = :epochDay")
    suspend fun deleteByEpochDay(epochDay: Long)
}
