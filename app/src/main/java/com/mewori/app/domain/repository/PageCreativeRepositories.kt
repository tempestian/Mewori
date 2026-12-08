package com.mewori.app.domain.repository

import com.mewori.app.domain.model.DrawingStroke
import com.mewori.app.domain.model.ExtraPage
import com.mewori.app.domain.model.MediaAttachment
import com.mewori.app.domain.model.PlacedSticker
import com.mewori.app.domain.model.StickerSurfaceType
import com.mewori.app.domain.model.VoiceNoteItem
import kotlinx.coroutines.flow.Flow

interface PageDrawingRepository {
    fun observeStrokes(epochDay: Long): Flow<List<DrawingStroke>>
    suspend fun saveStrokes(epochDay: Long, strokes: List<DrawingStroke>)
}

interface StickerRepository {
    fun observeStickers(
        epochDay: Long,
        surfaceType: StickerSurfaceType = StickerSurfaceType.DAILY_PAGE,
    ): Flow<List<PlacedSticker>>
    suspend fun saveSticker(sticker: PlacedSticker): Long
    suspend fun deleteSticker(id: Long)
    suspend fun deleteStickersForPage(
        epochDay: Long,
        pageIndex: Int,
        surfaceType: StickerSurfaceType = StickerSurfaceType.DAILY_PAGE,
    )
}

interface VoiceNoteRepository {
    fun observeAllVoiceNotes(): Flow<List<VoiceNoteItem>>
    fun observeVoiceNotes(epochDay: Long): Flow<List<VoiceNoteItem>>
    suspend fun addVoiceNote(item: VoiceNoteItem): Long
    suspend fun deleteVoiceNote(item: VoiceNoteItem)
    suspend fun deleteVoiceNotesForPage(epochDay: Long, pageIndex: Int)
}

interface ExtraPageRepository {
    fun observeExtraPages(epochDay: Long): Flow<List<ExtraPage>>
    suspend fun addNewPage(epochDay: Long): Int
    suspend fun updateNoteText(epochDay: Long, pageIndex: Int, noteText: String)
    suspend fun saveStrokes(epochDay: Long, pageIndex: Int, strokes: List<DrawingStroke>)
    suspend fun deletePage(epochDay: Long, pageIndex: Int)
}

interface MediaAttachmentRepository {
    fun observeAllAttachments(): Flow<List<MediaAttachment>>
    fun observeAttachments(epochDay: Long): Flow<List<MediaAttachment>>
    suspend fun addAttachment(item: MediaAttachment): Long
    suspend fun updateCaption(id: Long, caption: String)
    suspend fun deleteAttachment(item: MediaAttachment)
    suspend fun deleteAttachmentsForPage(epochDay: Long, pageIndex: Int)
}
