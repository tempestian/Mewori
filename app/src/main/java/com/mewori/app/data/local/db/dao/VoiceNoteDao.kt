package com.mewori.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.mewori.app.data.local.db.entity.VoiceNoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VoiceNoteDao {

    @Query("SELECT * FROM voice_notes ORDER BY epoch_day DESC, created_at_millis DESC")
    fun observeAll(): Flow<List<VoiceNoteEntity>>

    @Query("SELECT * FROM voice_notes WHERE epoch_day = :epochDay ORDER BY created_at_millis DESC")
    fun observeByEpochDay(epochDay: Long): Flow<List<VoiceNoteEntity>>

    @Query(
        """
        SELECT DISTINCT epoch_day FROM voice_notes
        WHERE epoch_day BETWEEN :startEpochDay AND :endEpochDay
        """
    )
    fun observeEpochDaysWithVoiceNotes(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<Long>>

    @Insert
    suspend fun insert(entity: VoiceNoteEntity): Long

    @Query("DELETE FROM voice_notes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM voice_notes WHERE epoch_day = :epochDay AND page_index = :pageIndex")
    suspend fun getByPage(epochDay: Long, pageIndex: Int): List<VoiceNoteEntity>

    @Query("DELETE FROM voice_notes WHERE epoch_day = :epochDay AND page_index = :pageIndex")
    suspend fun deleteByPage(epochDay: Long, pageIndex: Int)
}
