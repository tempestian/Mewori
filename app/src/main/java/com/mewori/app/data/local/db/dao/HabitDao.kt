package com.mewori.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.mewori.app.data.local.db.entity.HabitEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {

    @Query("SELECT * FROM habits WHERE is_archived = 0 ORDER BY sort_order ASC, created_at_millis ASC")
    fun observeActive(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY is_archived ASC, sort_order ASC, created_at_millis ASC")
    fun observeAll(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE is_archived = 0 ORDER BY sort_order ASC, created_at_millis ASC")
    suspend fun getAllActive(): List<HabitEntity>

    @Query("SELECT * FROM habits ORDER BY sort_order ASC, created_at_millis ASC")
    suspend fun getAll(): List<HabitEntity>

    @Query("SELECT * FROM habits WHERE id = :habitId LIMIT 1")
    suspend fun getById(habitId: Long): HabitEntity?

    @Query(
        """
        SELECT * FROM habits
        WHERE is_archived = 0
          AND alarm_enabled = 1
          AND alarm_hour IS NOT NULL
          AND alarm_minute IS NOT NULL
        """
    )
    suspend fun getAllActiveAlarmHabits(): List<HabitEntity>

    @Query("SELECT COALESCE(MAX(sort_order), -1) FROM habits")
    suspend fun getMaxSortOrder(): Int

    @Upsert
    suspend fun upsert(habit: HabitEntity): Long

    @Query("UPDATE habits SET is_archived = :archived WHERE id = :habitId")
    suspend fun setArchived(habitId: Long, archived: Boolean)

    @Query("UPDATE habits SET sort_order = :sortOrder WHERE id = :habitId")
    suspend fun updateSortOrder(habitId: Long, sortOrder: Int)

    @Query("DELETE FROM habits WHERE id = :habitId")
    suspend fun deleteById(habitId: Long)
}
