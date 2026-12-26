package com.mewori.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.mewori.app.data.local.db.entity.PageDrawingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PageDrawingDao {

    @Query("SELECT * FROM page_drawings WHERE epoch_day = :epochDay LIMIT 1")
    fun observeByEpochDay(epochDay: Long): Flow<PageDrawingEntity?>

    @Query(
        """
        SELECT epoch_day FROM page_drawings
        WHERE epoch_day BETWEEN :startEpochDay AND :endEpochDay
          AND TRIM(strokes_json, ' ' || char(9) || char(10) || char(13)) != '[]'
          AND TRIM(strokes_json, ' ' || char(9) || char(10) || char(13)) != ''
        """
    )
    fun observeEpochDaysWithDrawings(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<Long>>

    @Upsert
    suspend fun upsert(entity: PageDrawingEntity)

    @Query("DELETE FROM page_drawings WHERE epoch_day = :epochDay")
    suspend fun deleteByEpochDay(epochDay: Long)
}
