package com.mewori.app.core.util

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import com.mewori.app.R
import com.mewori.app.data.local.datastore.CalendarSystem
import com.mewori.app.data.local.datastore.DiaryPaperStyle
import com.mewori.app.domain.model.DailyMood
import com.mewori.app.domain.model.DiaryExtraPage
import com.mewori.app.domain.model.DrawingStroke
import com.mewori.app.domain.model.ExtraPage
import com.mewori.app.domain.model.HabitDayEntry
import com.mewori.app.domain.model.MediaAttachment
import com.mewori.app.domain.model.MediaType
import com.mewori.app.domain.model.PageTemplate
import com.mewori.app.domain.model.PenToolType
import com.mewori.app.domain.model.PlacedSticker
import com.mewori.app.domain.model.StickerCatalog
import com.mewori.app.domain.model.TaskItem
import com.mewori.app.feature.diary.ResolvedDiaryReference
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.time.LocalDate
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class PdfPaperAppearance {
    CREAM_LINED,
    CREAM_DOTTED,
    PASTEL_GRID,
    WARM_GRID,
    SAKURA_BLOSSOM,
    LAVENDER_LINED,
    BLANK_WARM,
}

data class DiaryPdfRequest(
    val date: LocalDate,
    val title: String,
    val content: String,
    val mood: DailyMood?,
    val extraPages: List<DiaryExtraPage>,
    val stickers: List<PlacedSticker>,
    val mediaAttachments: List<MediaAttachment>,
    val outgoingReferences: List<ResolvedDiaryReference>,
    val incomingReferences: List<ResolvedDiaryReference>,
    val diaryPaperStyle: DiaryPaperStyle,
    val fontAssetName: String?,
    val calendarSystem: CalendarSystem,
    val locale: Locale,
)

data class DailyPagePdfRequest(
    val date: LocalDate,
    val noteText: String,
    val mainPageStrokes: List<DrawingStroke>,
    val extraPages: List<ExtraPage>,
    val tasks: List<TaskItem>,
    val habits: List<HabitDayEntry>,
    val stickers: List<PlacedSticker>,
    val mediaAttachments: List<MediaAttachment>,
    val pageTemplate: PageTemplate,
    val fontAssetName: String?,
    val calendarSystem: CalendarSystem,
    val locale: Locale,
)

/**
 * Generates cozy, pastel stationery-styled A4 PDF documents for Mewori Diary entries
 * and Daily Planner pages using Android's native [PdfDocument] API (zero third-party deps).
 */
object MeworiPdfExporter {

    private const val PAGE_WIDTH = 595 // A4 width in PostScript points (72 DPI)
    private const val PAGE_HEIGHT = 842 // A4 height in PostScript points (72 DPI)
    private const val OUTER_MARGIN = 26f
    private const val PAPER_PADDING_H = 38f
    private const val PAPER_PADDING_TOP = 32f
    private const val PAPER_PADDING_BOTTOM = 44f
    private const val LINE_STEP = 24f
    private const val PDF_CACHE_DIR = "pdf_exports"
    private const val STALE_CACHE_AGE_MS = 60L * 60L * 1000L // 1 hour

    // Warm pastel Mewori stationery palette (always light & print-friendly)
    private const val COLOR_OUTER_BG = 0xFFFBF3EE.toInt()
    private const val COLOR_CREAM_PAPER = 0xFFFFFDF9.toInt()
    private const val COLOR_SAKURA_PAPER = 0xFFFFF5F8.toInt()
    private const val COLOR_LAVENDER_PAPER = 0xFFF8F5FF.toInt()
    private const val COLOR_PAPER_BORDER = 0xFFEAD8CF.toInt()
    private const val COLOR_RULE_LINE = 0xFFECDCD3.toInt()
    private const val COLOR_SAKURA_RULE = 0xFFF3D4DE.toInt()
    private const val COLOR_LAVENDER_RULE = 0xFFE0D6F2.toInt()
    private const val COLOR_DOT_GRID = 0xFFD9C0B5.toInt()
    private const val COLOR_MARGIN_PINK = 0xFFF2B8C6.toInt()
    private const val COLOR_MARGIN_LAVENDER = 0xFFC7B5E8.toInt()
    private const val COLOR_ACCENT_SAKURA = 0xFFD67A95.toInt()
    private const val COLOR_ACCENT_SOFT = 0xFFFCE9F0.toInt()
    private const val COLOR_INK_PRIMARY = 0xFF3A2D2C.toInt()
    private const val COLOR_INK_SECONDARY = 0xFF7A6765.toInt()
    private const val COLOR_INK_MUTED = 0xFFA59290.toInt()
    private const val COLOR_CARD_BG = 0xFFFFF9F5.toInt()

    fun buildDiaryPdfFileName(date: LocalDate, title: String): String {
        val safeTitle = sanitizeFileNameSegment(title, maxLength = 32)
        return if (safeTitle.isNotEmpty()) {
            "Mewori_Diary_${date}_${safeTitle}.pdf"
        } else {
            "Mewori_Diary_${date}.pdf"
        }
    }

    fun buildDailyPagePdfFileName(date: LocalDate): String = "Mewori_Page_${date}.pdf"

    fun sanitizeFileNameSegment(raw: String, maxLength: Int = 36): String {
        if (raw.isBlank()) return ""
        val cleaned = buildString {
            var lastWasUnderscore = false
            for (ch in raw.trim()) {
                when {
                    ch.isLetterOrDigit() -> {
                        append(ch)
                        lastWasUnderscore = false
                    }
                    ch == '-' -> {
                        append('-')
                        lastWasUnderscore = false
                    }
                    ch.isWhitespace() || ch == '_' -> {
                        if (isNotEmpty() && !lastWasUnderscore) {
                            append('_')
                            lastWasUnderscore = true
                        }
                    }
                }
                if (length >= maxLength) break
            }
        }
        return cleaned.trim('_', '-')
    }

    /**
     * Pure pagination helper: partitions StaticLayout line bottoms into page slices so no
     * line is ever clipped across a page break and progress is always guaranteed.
     */
    fun computeLineSlices(lineBottoms: List<Int>, maxContentHeight: Int): List<IntRange> {
        if (lineBottoms.isEmpty()) return emptyList()
        val limit = max(1, maxContentHeight)
        val slices = mutableListOf<IntRange>()
        var startLine = 0
        var originY = 0

        while (startLine < lineBottoms.size) {
            var endLine = startLine
            while (endLine + 1 < lineBottoms.size) {
                val nextHeight = lineBottoms[endLine + 1] - originY
                if (nextHeight <= limit) {
                    endLine++
                } else {
                    break
                }
            }
            slices += startLine..endLine
            originY = lineBottoms[endLine]
            startLine = endLine + 1
        }
        return slices
    }

    fun exportDiaryToUri(context: Context, uri: Uri, request: DiaryPdfRequest): Result<Unit> {
        return runCatching {
            val out = context.contentResolver.openOutputStream(uri)
                ?: error("Unable to open output stream for $uri")
            out.use { stream ->
                writeDiaryPdf(context, request, stream)
            }
        }
    }

    fun exportDiaryToShareFile(context: Context, request: DiaryPdfRequest): Result<File> {
        return runCatching {
            val file = prepareCachePdfFile(context, buildDiaryPdfFileName(request.date, request.title))
            FileOutputStream(file).use { stream ->
                writeDiaryPdf(context, request, stream)
            }
            file
        }
    }

    fun exportDailyPageToUri(context: Context, uri: Uri, request: DailyPagePdfRequest): Result<Unit> {
        return runCatching {
            val out = context.contentResolver.openOutputStream(uri)
                ?: error("Unable to open output stream for $uri")
            out.use { stream ->
                writeDailyPagePdf(context, request, stream)
            }
        }
    }

    fun exportDailyPageToShareFile(context: Context, request: DailyPagePdfRequest): Result<File> {
        return runCatching {
            val file = prepareCachePdfFile(context, buildDailyPagePdfFileName(request.date))
            FileOutputStream(file).use { stream ->
                writeDailyPagePdf(context, request, stream)
            }
            file
        }
    }

    fun sharePdfFile(context: Context, file: File, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.nameWithoutExtension)
            clipData = ClipData.newRawUri(file.nameWithoutExtension, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(chooser)
    }

    private fun prepareCachePdfFile(context: Context, fileName: String): File {
        val dir = File(context.cacheDir, PDF_CACHE_DIR).apply { mkdirs() }
        val cutoff = System.currentTimeMillis() - STALE_CACHE_AGE_MS
        dir.listFiles()?.forEach { existing ->
            if (existing.isFile && existing.lastModified() < cutoff) {
                runCatching { existing.delete() }
            }
        }
        return File(dir, fileName)
    }

    private fun writeDiaryPdf(context: Context, request: DiaryPdfRequest, outputStream: OutputStream) {
        val document = PdfDocument()
        try {
            val isRtl = isRtlLocale(request.locale)
            val typeface = AssetFontLoader.resolveTypeface(context, request.fontAssetName)
            val appearance = when (request.diaryPaperStyle) {
                DiaryPaperStyle.LINED -> PdfPaperAppearance.CREAM_LINED
                DiaryPaperStyle.DOTTED -> PdfPaperAppearance.CREAM_DOTTED
                DiaryPaperStyle.GRID -> PdfPaperAppearance.WARM_GRID
                DiaryPaperStyle.PLAIN -> PdfPaperAppearance.BLANK_WARM
                DiaryPaperStyle.SAKURA -> PdfPaperAppearance.SAKURA_BLOSSOM
                DiaryPaperStyle.LAVENDER -> PdfPaperAppearance.LAVENDER_LINED
            }
            val dateLabel = MeworiDateFormatter.formatFullDateWithWeekday(
                request.date,
                request.calendarSystem,
                request.locale,
            )
            val moodLabel = request.mood?.let { context.getString(it.labelRes) }
            val bodyPaint = createBodyTextPaint(typeface)

            var pageNumber = 1
            val contentLeft = OUTER_MARGIN + PAPER_PADDING_H
            val contentRight = PAGE_WIDTH - OUTER_MARGIN - PAPER_PADDING_H
            val contentWidth = (contentRight - contentLeft).roundToInt()

            // Page 1 (+ overflow pages) for main diary entry
            val mainStickers = request.stickers.filter { it.pageIndex == -1 }
            pageNumber = renderTextEntryPages(
                document = document,
                context = context,
                startPageNumber = pageNumber,
                appearance = appearance,
                isRtl = isRtl,
                headerBadge = context.getString(R.string.diary_title),
                dateLabel = dateLabel,
                moodLabel = moodLabel,
                entryTitle = request.title.trim(),
                bodyText = request.content,
                emptyPlaceholder = context.getString(R.string.diary_content_hint),
                bodyPaint = bodyPaint,
                contentLeft = contentLeft,
                contentWidth = contentWidth,
                stickers = mainStickers,
                strokes = emptyList(),
                showHeaderOnFirstPage = true,
            )

            // Extra diary pages
            request.extraPages.sortedBy { it.pageIndex }.forEachIndexed { idx, extra ->
                val stickerPageIdx = -(1 + extra.pageIndex)
                val extraStickers = request.stickers.filter { it.pageIndex == stickerPageIdx }
                if (extra.content.isNotBlank() || extraStickers.isNotEmpty()) {
                    val slotLabel = context.getString(R.string.diary_page_tab, idx + 2)
                    pageNumber = renderTextEntryPages(
                        document = document,
                        context = context,
                        startPageNumber = pageNumber,
                        appearance = appearance,
                        isRtl = isRtl,
                        headerBadge = "${context.getString(R.string.diary_title)} • $slotLabel",
                        dateLabel = dateLabel,
                        moodLabel = null,
                        entryTitle = "",
                        bodyText = extra.content,
                        emptyPlaceholder = "",
                        bodyPaint = bodyPaint,
                        contentLeft = contentLeft,
                        contentWidth = contentWidth,
                        stickers = extraStickers,
                        strokes = emptyList(),
                        showHeaderOnFirstPage = true,
                    )
                }
            }

            // Photos section (Polaroid-style grid)
            val photos = request.mediaAttachments.filter { it.type == MediaType.PHOTO }
            if (photos.isNotEmpty()) {
                pageNumber = renderPhotoGalleryPages(
                    document = document,
                    context = context,
                    startPageNumber = pageNumber,
                    appearance = PdfPaperAppearance.BLANK_WARM,
                    isRtl = isRtl,
                    sectionTitle = context.getString(R.string.gallery_filter_photos),
                    dateLabel = dateLabel,
                    photos = photos,
                )
            }

            // Linked memories / references section
            val allRefs = request.outgoingReferences + request.incomingReferences
            if (allRefs.isNotEmpty()) {
                renderReferencesPage(
                    document = document,
                    context = context,
                    pageNumber = pageNumber,
                    appearance = PdfPaperAppearance.BLANK_WARM,
                    isRtl = isRtl,
                    dateLabel = dateLabel,
                    references = allRefs,
                    calendarSystem = request.calendarSystem,
                    locale = request.locale,
                )
            }

            document.writeTo(outputStream)
            outputStream.flush()
        } finally {
            document.close()
        }
    }

    private fun writeDailyPagePdf(context: Context, request: DailyPagePdfRequest, outputStream: OutputStream) {
        val document = PdfDocument()
        try {
            val isRtl = isRtlLocale(request.locale)
            val typeface = AssetFontLoader.resolveTypeface(context, request.fontAssetName)
            val appearance = when (request.pageTemplate) {
                PageTemplate.CREAM_LINED -> PdfPaperAppearance.CREAM_LINED
                PageTemplate.CREAM_DOTTED -> PdfPaperAppearance.CREAM_DOTTED
                PageTemplate.PASTEL_GRID -> PdfPaperAppearance.PASTEL_GRID
                PageTemplate.BLANK -> PdfPaperAppearance.BLANK_WARM
                PageTemplate.SAKURA_BLOSSOM -> PdfPaperAppearance.SAKURA_BLOSSOM
                PageTemplate.LAVENDER_LINED -> PdfPaperAppearance.LAVENDER_LINED
            }
            val dateLabel = MeworiDateFormatter.formatFullDateWithWeekday(
                request.date,
                request.calendarSystem,
                request.locale,
            )
            val bodyPaint = createBodyTextPaint(typeface)
            val contentLeft = OUTER_MARGIN + PAPER_PADDING_H
            val contentRight = PAGE_WIDTH - OUTER_MARGIN - PAPER_PADDING_H
            val contentWidth = (contentRight - contentLeft).roundToInt()

            var pageNumber = 1
            val mainStickers = request.stickers.filter { it.pageIndex == 0 }

            pageNumber = renderTextEntryPages(
                document = document,
                context = context,
                startPageNumber = pageNumber,
                appearance = appearance,
                isRtl = isRtl,
                headerBadge = context.getString(R.string.app_name),
                dateLabel = dateLabel,
                moodLabel = null,
                entryTitle = "",
                bodyText = request.noteText,
                emptyPlaceholder = "",
                bodyPaint = bodyPaint,
                contentLeft = contentLeft,
                contentWidth = contentWidth,
                stickers = mainStickers,
                strokes = request.mainPageStrokes,
                showHeaderOnFirstPage = true,
            )

            // Extra daily pages
            request.extraPages.sortedBy { it.pageIndex }.forEachIndexed { idx, extra ->
                val extraStickers = request.stickers.filter { it.pageIndex == extra.pageIndex }
                if (extra.noteText.isNotBlank() || extraStickers.isNotEmpty()) {
                    val slotLabel = context.getString(R.string.diary_page_tab, idx + 2)
                    pageNumber = renderTextEntryPages(
                        document = document,
                        context = context,
                        startPageNumber = pageNumber,
                        appearance = appearance,
                        isRtl = isRtl,
                        headerBadge = "${context.getString(R.string.app_name)} • $slotLabel",
                        dateLabel = dateLabel,
                        moodLabel = null,
                        entryTitle = "",
                        bodyText = extra.noteText,
                        emptyPlaceholder = "",
                        bodyPaint = bodyPaint,
                        contentLeft = contentLeft,
                        contentWidth = contentWidth,
                        stickers = extraStickers,
                        strokes = emptyList(),
                        showHeaderOnFirstPage = true,
                    )
                }
            }

            // Tasks & Habits checklist page (if any)
            if (request.tasks.isNotEmpty() || request.habits.isNotEmpty()) {
                pageNumber = renderChecklistPage(
                    document = document,
                    context = context,
                    startPageNumber = pageNumber,
                    appearance = appearance,
                    isRtl = isRtl,
                    dateLabel = dateLabel,
                    tasks = request.tasks,
                    habits = request.habits,
                )
            }

            // Photos gallery
            val photos = request.mediaAttachments.filter { it.type == MediaType.PHOTO }
            if (photos.isNotEmpty()) {
                renderPhotoGalleryPages(
                    document = document,
                    context = context,
                    startPageNumber = pageNumber,
                    appearance = PdfPaperAppearance.BLANK_WARM,
                    isRtl = isRtl,
                    sectionTitle = context.getString(R.string.gallery_filter_photos),
                    dateLabel = dateLabel,
                    photos = photos,
                )
            }

            document.writeTo(outputStream)
            outputStream.flush()
        } finally {
            document.close()
        }
    }

    @Suppress("LongParameterList")
    private fun renderTextEntryPages(
        document: PdfDocument,
        context: Context,
        startPageNumber: Int,
        appearance: PdfPaperAppearance,
        isRtl: Boolean,
        headerBadge: String,
        dateLabel: String,
        moodLabel: String?,
        entryTitle: String,
        bodyText: String,
        emptyPlaceholder: String,
        bodyPaint: TextPaint,
        contentLeft: Float,
        contentWidth: Int,
        stickers: List<PlacedSticker>,
        strokes: List<DrawingStroke>,
        showHeaderOnFirstPage: Boolean,
    ): Int {
        val textToRender = bodyText.ifBlank { emptyPlaceholder }
        val isPlaceholder = bodyText.isBlank() && emptyPlaceholder.isNotBlank()
        val effectivePaint = TextPaint(bodyPaint).apply {
            color = if (isPlaceholder) COLOR_INK_MUTED else COLOR_INK_PRIMARY
        }

        val layout = if (textToRender.isNotEmpty()) {
            buildStaticLayout(textToRender, effectivePaint, contentWidth, isRtl)
        } else {
            null
        }

        val firstPageTopY = if (showHeaderOnFirstPage) {
            OUTER_MARGIN + PAPER_PADDING_TOP + (if (entryTitle.isNotBlank()) 112f else 82f)
        } else {
            OUTER_MARGIN + PAPER_PADDING_TOP + 24f
        }
        val continuationTopY = OUTER_MARGIN + PAPER_PADDING_TOP + 40f
        val bottomY = PAGE_HEIGHT - OUTER_MARGIN - PAPER_PADDING_BOTTOM

        val slices = if (layout != null && layout.lineCount > 0) {
            val bottoms = (0 until layout.lineCount).map { layout.getLineBottom(it) }
            val firstMaxH = (bottomY - firstPageTopY).roundToInt().coerceAtLeast(120)
            val contMaxH = (bottomY - continuationTopY).roundToInt().coerceAtLeast(120)
            partitionSlicesVariableFirstPage(bottoms, firstMaxH, contMaxH)
        } else {
            listOf<IntRange?>(null)
        }

        var currentPageNum = startPageNumber
        slices.forEachIndexed { sliceIdx, lineRange ->
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, currentPageNum).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            val isFirstSlice = sliceIdx == 0
            val textTopY = if (isFirstSlice) firstPageTopY else continuationTopY

            drawPaperBackground(canvas, appearance, isRtl, lineStartY = textTopY + 18f)

            if (isFirstSlice && showHeaderOnFirstPage) {
                drawEntryHeader(
                    canvas = canvas,
                    headerBadge = headerBadge,
                    dateLabel = dateLabel,
                    moodLabel = moodLabel,
                    entryTitle = entryTitle,
                    isRtl = isRtl,
                )
            } else {
                drawContinuationHeader(canvas, dateLabel, isRtl)
            }

            if (layout != null && lineRange != null) {
                val sliceTop = layout.getLineTop(lineRange.first).toFloat()
                val sliceBottom = layout.getLineBottom(lineRange.last).toFloat()
                canvas.save()
                canvas.clipRect(
                    contentLeft - 4f,
                    textTopY - 4f,
                    contentLeft + contentWidth + 4f,
                    textTopY + (sliceBottom - sliceTop) + 6f,
                )
                canvas.translate(contentLeft, textTopY - sliceTop)
                layout.draw(canvas)
                canvas.restore()
            }

            if (isFirstSlice) {
                val creativeBounds = RectF(
                    OUTER_MARGIN + 16f,
                    textTopY,
                    PAGE_WIDTH - OUTER_MARGIN - 16f,
                    bottomY,
                )
                if (strokes.isNotEmpty()) {
                    drawStrokes(canvas, strokes, creativeBounds)
                }
                if (stickers.isNotEmpty()) {
                    drawStickers(canvas, context, stickers, creativeBounds)
                }
            }

            drawFooter(canvas, context, currentPageNum)
            document.finishPage(page)
            currentPageNum++
        }
        return currentPageNum
    }

    private fun partitionSlicesVariableFirstPage(
        lineBottoms: List<Int>,
        firstPageHeight: Int,
        continuationHeight: Int,
    ): List<IntRange> {
        if (lineBottoms.isEmpty()) return emptyList()
        val firstSlice = computeLineSlices(lineBottoms, firstPageHeight).first()
        if (firstSlice.last >= lineBottoms.lastIndex) {
            return listOf(firstSlice)
        }
        val offset = lineBottoms[firstSlice.last]
        val remainingBottoms = lineBottoms.subList(firstSlice.last + 1, lineBottoms.size).map { it - offset }
        val restSlices = computeLineSlices(remainingBottoms, continuationHeight).map { range ->
            (range.first + firstSlice.last + 1)..(range.last + firstSlice.last + 1)
        }
        return listOf(firstSlice) + restSlices
    }

    private fun renderChecklistPage(
        document: PdfDocument,
        context: Context,
        startPageNumber: Int,
        appearance: PdfPaperAppearance,
        isRtl: Boolean,
        dateLabel: String,
        tasks: List<TaskItem>,
        habits: List<HabitDayEntry>,
    ): Int {
        val items = buildList {
            tasks.forEach { task ->
                val mark = if (!task.effectiveCheckable) "•" else if (task.isCompleted) "✓" else "○"
                add("$mark  ${task.title}")
            }
            habits.forEach { habit ->
                val mark = if (habit.isDone) "✓" else "○"
                add("$mark  ${habit.habit.title}")
            }
        }
        if (items.isEmpty()) return startPageNumber

        val contentLeft = OUTER_MARGIN + PAPER_PADDING_H
        val contentWidth = (PAGE_WIDTH - 2 * (OUTER_MARGIN + PAPER_PADDING_H)).roundToInt()
        val bodyPaint = createBodyTextPaint(Typeface.SANS_SERIF)

        return renderTextEntryPages(
            document = document,
            context = context,
            startPageNumber = startPageNumber,
            appearance = appearance,
            isRtl = isRtl,
            headerBadge = context.getString(R.string.calendar_agenda_tasks_section),
            dateLabel = dateLabel,
            moodLabel = null,
            entryTitle = "",
            bodyText = items.joinToString("\n"),
            emptyPlaceholder = "",
            bodyPaint = bodyPaint,
            contentLeft = contentLeft,
            contentWidth = contentWidth,
            stickers = emptyList(),
            strokes = emptyList(),
            showHeaderOnFirstPage = true,
        )
    }

    private fun renderPhotoGalleryPages(
        document: PdfDocument,
        context: Context,
        startPageNumber: Int,
        appearance: PdfPaperAppearance,
        isRtl: Boolean,
        sectionTitle: String,
        dateLabel: String,
        photos: List<MediaAttachment>,
    ): Int {
        val cols = 2
        val rowsPerPage = 3
        val perPage = cols * rowsPerPage
        val chunks = photos.chunked(perPage)
        var currentPageNum = startPageNumber

        val gridLeft = OUTER_MARGIN + 28f
        val gridRight = PAGE_WIDTH - OUTER_MARGIN - 28f
        val gap = 16f
        val cardWidth = (gridRight - gridLeft - gap) / cols
        val cardHeight = 205f
        val startY = OUTER_MARGIN + PAPER_PADDING_TOP + 80f

        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_PAPER_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val captionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK_SECONDARY
            textSize = 10f
            typeface = Typeface.SANS_SERIF
        }

        chunks.forEach { chunk ->
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, currentPageNum).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            drawPaperBackground(canvas, appearance, isRtl, lineStartY = startY)
            drawEntryHeader(
                canvas = canvas,
                headerBadge = sectionTitle,
                dateLabel = dateLabel,
                moodLabel = null,
                entryTitle = "",
                isRtl = isRtl,
            )

            chunk.forEachIndexed { idx, attachment ->
                val row = idx / cols
                val col = idx % cols
                val x = gridLeft + col * (cardWidth + gap)
                val y = startY + row * (cardHeight + gap)
                val cardRect = RectF(x, y, x + cardWidth, y + cardHeight)

                canvas.drawRoundRect(cardRect, 12f, 12f, cardBgPaint)
                canvas.drawRoundRect(cardRect, 12f, 12f, cardBorderPaint)

                val photoInset = 8f
                val captionHeight = if (attachment.caption.isNotBlank()) 24f else 8f
                val imgRect = RectF(
                    x + photoInset,
                    y + photoInset,
                    x + cardWidth - photoInset,
                    y + cardHeight - captionHeight,
                )

                decodeSampledBitmap(attachment.filePath, 600, 600)?.let { bmp ->
                    try {
                        drawBitmapCenterCrop(canvas, bmp, imgRect)
                    } finally {
                        bmp.recycle()
                    }
                }

                if (attachment.caption.isNotBlank()) {
                    val captionText = attachment.caption.take(44)
                    val capLayout = buildStaticLayout(
                        captionText,
                        captionPaint,
                        (cardWidth - 16f).roundToInt(),
                        isRtl,
                    )
                    canvas.save()
                    canvas.translate(x + 8f, y + cardHeight - 20f)
                    capLayout.draw(canvas)
                    canvas.restore()
                }
            }

            drawFooter(canvas, context, currentPageNum)
            document.finishPage(page)
            currentPageNum++
        }
        return currentPageNum
    }

    private fun renderReferencesPage(
        document: PdfDocument,
        context: Context,
        pageNumber: Int,
        appearance: PdfPaperAppearance,
        isRtl: Boolean,
        dateLabel: String,
        references: List<ResolvedDiaryReference>,
        calendarSystem: CalendarSystem,
        locale: Locale,
    ) {
        val lines = references.map { ref ->
            val refDate = LocalDate.ofEpochDay(ref.linkedEpochDay)
            val refDateStr = MeworiDateFormatter.formatFullDate(refDate, calendarSystem, locale)
            val titlePart = ref.linkedTitle.ifBlank { ref.linkedSnippet.take(60) }
            val notePart = if (ref.note.isNotBlank()) " — ${ref.note}" else ""
            "• $refDateStr: $titlePart$notePart"
        }
        val contentLeft = OUTER_MARGIN + PAPER_PADDING_H
        val contentWidth = (PAGE_WIDTH - 2 * (OUTER_MARGIN + PAPER_PADDING_H)).roundToInt()
        renderTextEntryPages(
            document = document,
            context = context,
            startPageNumber = pageNumber,
            appearance = appearance,
            isRtl = isRtl,
            headerBadge = context.getString(R.string.diary_references_section),
            dateLabel = dateLabel,
            moodLabel = null,
            entryTitle = "",
            bodyText = lines.joinToString("\n\n"),
            emptyPlaceholder = "",
            bodyPaint = createBodyTextPaint(Typeface.SANS_SERIF),
            contentLeft = contentLeft,
            contentWidth = contentWidth,
            stickers = emptyList(),
            strokes = emptyList(),
            showHeaderOnFirstPage = true,
        )
    }

    private fun drawPaperBackground(
        canvas: Canvas,
        appearance: PdfPaperAppearance,
        isRtl: Boolean,
        lineStartY: Float,
    ) {
        val outerPaint = Paint().apply { color = COLOR_OUTER_BG }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), outerPaint)

        val paperRect = RectF(
            OUTER_MARGIN,
            OUTER_MARGIN,
            PAGE_WIDTH - OUTER_MARGIN,
            PAGE_HEIGHT - OUTER_MARGIN,
        )
        val paperColor = when (appearance) {
            PdfPaperAppearance.SAKURA_BLOSSOM -> COLOR_SAKURA_PAPER
            PdfPaperAppearance.LAVENDER_LINED -> COLOR_LAVENDER_PAPER
            else -> COLOR_CREAM_PAPER
        }
        val paperFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = paperColor
            style = Paint.Style.FILL
        }
        val paperStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_PAPER_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        canvas.drawRoundRect(paperRect, 18f, 18f, paperFill)

        canvas.save()
        val clipPath = Path().apply { addRoundRect(paperRect, 18f, 18f, Path.Direction.CW) }
        canvas.clipPath(clipPath)

        val bottomLimit = PAGE_HEIGHT - OUTER_MARGIN - PAPER_PADDING_BOTTOM + 8f
        when (appearance) {
            PdfPaperAppearance.CREAM_LINED,
            PdfPaperAppearance.SAKURA_BLOSSOM,
            PdfPaperAppearance.LAVENDER_LINED,
            -> {
                val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = when (appearance) {
                        PdfPaperAppearance.SAKURA_BLOSSOM -> COLOR_SAKURA_RULE
                        PdfPaperAppearance.LAVENDER_LINED -> COLOR_LAVENDER_RULE
                        else -> COLOR_RULE_LINE
                    }
                    strokeWidth = 0.8f
                }
                var y = lineStartY
                while (y < bottomLimit) {
                    canvas.drawLine(OUTER_MARGIN + 18f, y, PAGE_WIDTH - OUTER_MARGIN - 18f, y, linePaint)
                    y += LINE_STEP
                }
                if (appearance != PdfPaperAppearance.SAKURA_BLOSSOM) {
                    val marginPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (appearance == PdfPaperAppearance.LAVENDER_LINED) {
                            COLOR_MARGIN_LAVENDER
                        } else {
                            COLOR_MARGIN_PINK
                        }
                        strokeWidth = 1.2f
                    }
                    val marginX = if (isRtl) {
                        PAGE_WIDTH - OUTER_MARGIN - 28f
                    } else {
                        OUTER_MARGIN + 28f
                    }
                    canvas.drawLine(marginX, OUTER_MARGIN + 16f, marginX, PAGE_HEIGHT - OUTER_MARGIN - 16f, marginPaint)
                }
            }
            PdfPaperAppearance.CREAM_DOTTED -> {
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_DOT_GRID
                    style = Paint.Style.FILL
                }
                var y = lineStartY
                while (y < bottomLimit) {
                    var x = OUTER_MARGIN + 26f
                    while (x < PAGE_WIDTH - OUTER_MARGIN - 20f) {
                        canvas.drawCircle(x, y, 1.05f, dotPaint)
                        x += 22f
                    }
                    y += LINE_STEP
                }
            }
            PdfPaperAppearance.PASTEL_GRID,
            PdfPaperAppearance.WARM_GRID,
            -> {
                val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (appearance == PdfPaperAppearance.PASTEL_GRID) {
                        COLOR_SAKURA_RULE
                    } else {
                        COLOR_RULE_LINE
                    }
                    strokeWidth = 0.6f
                }
                var y = lineStartY
                while (y < bottomLimit) {
                    canvas.drawLine(OUTER_MARGIN + 18f, y, PAGE_WIDTH - OUTER_MARGIN - 18f, y, gridPaint)
                    y += 22f
                }
                var x = OUTER_MARGIN + 26f
                while (x < PAGE_WIDTH - OUTER_MARGIN - 18f) {
                    canvas.drawLine(x, lineStartY - 12f, x, bottomLimit, gridPaint)
                    x += 22f
                }
            }
            PdfPaperAppearance.BLANK_WARM -> Unit
        }

        canvas.restore()
        canvas.drawRoundRect(paperRect, 18f, 18f, paperStroke)
    }

    private fun drawEntryHeader(
        canvas: Canvas,
        headerBadge: String,
        dateLabel: String,
        moodLabel: String?,
        entryTitle: String,
        isRtl: Boolean,
    ) {
        val left = OUTER_MARGIN + PAPER_PADDING_H
        val right = PAGE_WIDTH - OUTER_MARGIN - PAPER_PADDING_H
        val top = OUTER_MARGIN + PAPER_PADDING_TOP

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_ACCENT_SAKURA
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK_PRIMARY
            textSize = 16f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }

        val pillTextPaint = if (!moodLabel.isNullOrBlank()) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_ACCENT_SAKURA
                textSize = 11f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        } else {
            null
        }
        val pillW = pillTextPaint?.let { it.measureText(moodLabel!!) + 22f } ?: 0f
        val availableDateWidth = ((right - left) - if (pillW > 0f) pillW + 12f else 0f).coerceAtLeast(120f)
        val ellipsizedDateLabel = TextUtils.ellipsize(
            dateLabel,
            TextPaint(datePaint),
            availableDateWidth,
            TextUtils.TruncateAt.END,
        ).toString()

        val anchorX = if (isRtl) right else left
        canvas.drawText(headerBadge, anchorX, top + 12f, badgePaint)
        canvas.drawText(ellipsizedDateLabel, anchorX, top + 36f, datePaint)

        if (!moodLabel.isNullOrBlank() && pillTextPaint != null) {
            val pillH = 24f
            val pillRect = if (isRtl) {
                RectF(left, top + 14f, left + pillW, top + 14f + pillH)
            } else {
                RectF(right - pillW, top + 14f, right, top + 14f + pillH)
            }
            val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_ACCENT_SOFT
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(pillRect, 12f, 12f, pillBg)
            canvas.drawText(moodLabel, pillRect.left + 11f, pillRect.top + 16f, pillTextPaint)
        }

        var dividerY = top + 54f
        if (entryTitle.isNotBlank()) {
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_INK_PRIMARY
                textSize = 14f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val titleLayout = buildStaticLayout(
                text = entryTitle,
                paint = titlePaint,
                width = (right - left).roundToInt(),
                isRtl = isRtl,
                maxLines = 2,
            )
            canvas.save()
            canvas.translate(left, top + 48f)
            titleLayout.draw(canvas)
            canvas.restore()
            dividerY = top + 54f + min(titleLayout.height.toFloat(), 44f)
        }

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_PAPER_BORDER
            strokeWidth = 1f
        }
        canvas.drawLine(left, dividerY, right, dividerY, dividerPaint)
    }

    private fun drawContinuationHeader(canvas: Canvas, dateLabel: String, isRtl: Boolean) {
        val left = OUTER_MARGIN + PAPER_PADDING_H
        val right = PAGE_WIDTH - OUTER_MARGIN - PAPER_PADDING_H
        val top = OUTER_MARGIN + PAPER_PADDING_TOP
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK_MUTED
            textSize = 10f
            typeface = Typeface.SANS_SERIF
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        canvas.drawText(dateLabel, if (isRtl) right else left, top + 12f, paint)
    }

    private fun drawFooter(canvas: Canvas, context: Context, pageNumber: Int) {
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK_MUTED
            textSize = 9.5f
            typeface = Typeface.SANS_SERIF
            textAlign = Paint.Align.CENTER
        }
        val label = "${context.getString(R.string.app_name)}  •  $pageNumber"
        canvas.drawText(label, PAGE_WIDTH / 2f, PAGE_HEIGHT - OUTER_MARGIN - 16f, footerPaint)
    }

    private fun drawStickers(
        canvas: Canvas,
        context: Context,
        stickers: List<PlacedSticker>,
        bounds: RectF,
    ) {
        val baseSize = 72f
        stickers.forEach { placed ->
            val asset = StickerCatalog.findById(placed.stickerId) ?: return@forEach
            val drawable = ContextCompat.getDrawable(context, asset.drawableRes)?.mutate() ?: return@forEach
            val cx = bounds.left + placed.normalizedX.coerceIn(0.05f, 0.95f) * bounds.width()
            val cy = bounds.top + placed.normalizedY.coerceIn(0.05f, 0.95f) * bounds.height()
            val size = (baseSize * placed.scale.coerceIn(0.4f, 2.5f)).roundToInt()
            val half = size / 2

            canvas.save()
            canvas.translate(cx, cy)
            canvas.rotate(placed.rotationDegrees)
            if (placed.flipX) {
                canvas.scale(-1f, 1f)
            }
            drawable.setBounds(-half, -half, half, half)
            drawable.draw(canvas)
            canvas.restore()
        }
    }

    private fun drawStrokes(
        canvas: Canvas,
        strokes: List<DrawingStroke>,
        bounds: RectF,
    ) {
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        canvas.save()
        canvas.clipRect(bounds)
        strokes.forEach { stroke ->
            if (stroke.tool == PenToolType.ERASER || stroke.points.isEmpty()) return@forEach
            val argb = stroke.colorArgb.toInt()
            val finalAlpha = ((Color.alpha(argb) / 255f) * stroke.alpha.coerceIn(0.05f, 1f) * 255f)
                .roundToInt()
                .coerceIn(1, 255)
            strokePaint.color = Color.argb(finalAlpha, Color.red(argb), Color.green(argb), Color.blue(argb))
            strokePaint.strokeWidth = (stroke.strokeWidthDp * 0.9f).coerceAtLeast(1.2f)

            val path = Path()
            stroke.points.forEachIndexed { idx, pt ->
                val px = bounds.left + pt.x * bounds.width()
                val py = if (stroke.yRelativeToWidth) {
                    bounds.top + pt.y * bounds.width()
                } else {
                    bounds.top + pt.y * bounds.height()
                }
                if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            if (stroke.points.size == 1) {
                val pt = stroke.points.first()
                val px = bounds.left + pt.x * bounds.width()
                val py = if (stroke.yRelativeToWidth) {
                    bounds.top + pt.y * bounds.width()
                } else {
                    bounds.top + pt.y * bounds.height()
                }
                canvas.drawPoint(px, py, strokePaint)
            } else {
                canvas.drawPath(path, strokePaint)
            }
        }
        canvas.restore()
    }

    private fun createBodyTextPaint(typeface: Typeface): TextPaint {
        return TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK_PRIMARY
            textSize = 12.5f
            this.typeface = typeface
        }
    }

    private fun buildStaticLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        isRtl: Boolean,
        maxLines: Int = Int.MAX_VALUE,
    ): StaticLayout {
        val dir = if (isRtl) TextDirectionHeuristics.FIRSTSTRONG_RTL else TextDirectionHeuristics.FIRSTSTRONG_LTR
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, max(1, width))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(dir)
            .setLineSpacing(6f, 1.15f)
            .setIncludePad(false)
            .apply {
                if (maxLines < Int.MAX_VALUE) {
                    setMaxLines(maxLines)
                    setEllipsize(TextUtils.TruncateAt.END)
                }
            }
            .build()
    }

    private fun decodeSampledBitmap(filePath: String, reqWidth: Int, reqHeight: Int): Bitmap? {
        val file = File(filePath)
        if (!file.isFile) return null
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(filePath, boundsOpts)
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        var inSampleSize = 1
        while ((boundsOpts.outHeight / inSampleSize) > reqHeight * 2 ||
            (boundsOpts.outWidth / inSampleSize) > reqWidth * 2
        ) {
            inSampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val decoded = runCatching { BitmapFactory.decodeFile(filePath, decodeOpts) }.getOrNull() ?: return null
        return applyExifOrientation(filePath, decoded)
    }

    private fun applyExifOrientation(filePath: String, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            ExifInterface(filePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }

        return runCatching {
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated !== bitmap) {
                bitmap.recycle()
            }
            rotated
        }.getOrDefault(bitmap)
    }

    private fun drawBitmapCenterCrop(canvas: Canvas, bitmap: Bitmap, dest: RectF) {
        val bmpW = bitmap.width.toFloat()
        val bmpH = bitmap.height.toFloat()
        if (bmpW <= 0f || bmpH <= 0f) return

        val scale = max(dest.width() / bmpW, dest.height() / bmpH)
        val scaledW = bmpW * scale
        val scaledH = bmpH * scale
        val dx = dest.left + (dest.width() - scaledW) / 2f
        val dy = dest.top + (dest.height() - scaledH) / 2f

        val matrix = Matrix().apply {
            postScale(scale, scale)
            postTranslate(dx, dy)
        }
        canvas.save()
        val path = Path().apply { addRoundRect(dest, 8f, 8f, Path.Direction.CW) }
        canvas.clipPath(path)
        canvas.drawBitmap(bitmap, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        canvas.restore()
    }

    private fun isRtlLocale(locale: Locale): Boolean {
        return locale.language.lowercase(Locale.ROOT) in setOf("ar", "he", "iw", "fa", "ur")
    }
}
