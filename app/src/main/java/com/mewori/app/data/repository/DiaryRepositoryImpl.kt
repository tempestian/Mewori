package com.mewori.app.data.repository

import androidx.room.withTransaction
import com.mewori.app.data.local.db.MeworiDatabase
import com.mewori.app.data.local.db.dao.DiaryEntryDao
import com.mewori.app.data.local.db.dao.DiaryReferenceDao
import com.mewori.app.data.local.db.entity.DiaryEntryEntity
import com.mewori.app.data.local.db.entity.DiaryReferenceEntity
import com.mewori.app.domain.model.DailyMood
import com.mewori.app.domain.model.DiaryEntry
import com.mewori.app.domain.model.DiaryReference
import com.mewori.app.domain.repository.DailyPageRepository
import com.mewori.app.domain.repository.DiaryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DiaryRepositoryImpl @Inject constructor(
    private val database: MeworiDatabase,
    private val diaryEntryDao: DiaryEntryDao,
    private val diaryReferenceDao: DiaryReferenceDao,
    private val dailyPageRepository: DailyPageRepository,
) : DiaryRepository {

    override fun observeAllEntries(): Flow<List<DiaryEntry>> {
        return diaryEntryDao.observeAll().distinctUntilChanged().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun observeEntry(epochDay: Long): Flow<DiaryEntry?> {
        return diaryEntryDao.observeByEpochDay(epochDay).map { it?.toDomain() }
    }

    override fun observeOutgoingReferences(epochDay: Long): Flow<List<DiaryReference>> {
        return diaryReferenceDao.observeOutgoing(epochDay).map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun observeIncomingReferences(epochDay: Long): Flow<List<DiaryReference>> {
        return diaryReferenceDao.observeIncoming(epochDay).map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun addReference(
        sourceEpochDay: Long,
        targetEpochDay: Long,
        note: String,
    ): Long {
        if (sourceEpochDay == targetEpochDay) return -1L
        return diaryReferenceDao.insert(
            DiaryReferenceEntity(
                sourceEpochDay = sourceEpochDay,
                targetEpochDay = targetEpochDay,
                note = note.trim(),
            ),
        )
    }

    override suspend fun deleteReference(id: Long) {
        diaryReferenceDao.deleteById(id)
    }

    override suspend fun saveEntry(entry: DiaryEntry) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            if (entry.isBlank) {
                diaryEntryDao.deleteByEpochDay(entry.epochDay)
                dailyPageRepository.updateMood(entry.epochDay, null)
                return@withTransaction
            }
            val existing = diaryEntryDao.getByEpochDay(entry.epochDay)
            diaryEntryDao.upsert(
                DiaryEntryEntity(
                    epochDay = entry.epochDay,
                    title = entry.title,
                    content = entry.content,
                    mood = entry.mood?.id,
                    createdAtMillis = existing?.createdAtMillis ?: now,
                    updatedAtMillis = now,
                ),
            )
            dailyPageRepository.updateMood(entry.epochDay, entry.mood?.id)
        }
    }

    override suspend fun deleteEntry(epochDay: Long) {
        database.withTransaction {
            diaryEntryDao.deleteByEpochDay(epochDay)
            diaryReferenceDao.deleteForDay(epochDay)
            dailyPageRepository.updateMood(epochDay, null)
        }
    }

    private fun DiaryEntryEntity.toDomain(): DiaryEntry {
        return DiaryEntry(
            epochDay = epochDay,
            title = title,
            content = content,
            mood = DailyMood.fromId(mood),
            createdAtMillis = createdAtMillis,
            updatedAtMillis = updatedAtMillis,
        )
    }

    private fun DiaryReferenceEntity.toDomain(): DiaryReference {
        return DiaryReference(
            id = id,
            sourceEpochDay = sourceEpochDay,
            targetEpochDay = targetEpochDay,
            note = note,
            createdAtMillis = createdAtMillis,
        )
    }
}
