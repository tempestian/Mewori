package com.mewori.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.mewori.app.data.local.db.entity.HabitLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitLogDao {

    @Query("SELECT * FROM habit_logs WHERE epoch_day = :epochDay")
    fun observeForDay(epochDay: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE epoch_day = :epochDay")
    suspend fun getForDay(epochDay: Long): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs WHERE habit_id = :habitId ORDER BY epoch_day ASC")
    fun observeForHabit(habitId: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habit_id = :habitId ORDER BY epoch_day ASC")
    suspend fun getForHabit(habitId: Long): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs WHERE epoch_day >= :fromEpochDay")
    fun observeFromDay(fromEpochDay: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE epoch_day >= :fromEpochDay")
    suspend fun getFromDay(fromEpochDay: Long): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs WHERE epoch_day BETWEEN :startEpochDay AND :endEpochDay")
    fun observeForRange(startEpochDay: Long, endEpochDay: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habit_id = :habitId AND epoch_day = :epochDay LIMIT 1")
    suspend fun getForHabitAndDay(habitId: Long, epochDay: Long): HabitLogEntity?

    @Upsert
    suspend fun upsert(log: HabitLogEntity)

    @Upsert
    suspend fun upsertAll(logs: List<HabitLogEntity>)

    @Query("DELETE FROM habit_logs WHERE habit_id = :habitId AND epoch_day = :epochDay")
    suspend fun deleteForDay(habitId: Long, epochDay: Long)

    @Query("DELETE FROM habit_logs WHERE habit_id = :habitId")
    suspend fun deleteForHabit(habitId: Long)
}
