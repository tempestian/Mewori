package com.mewori.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MeworiPdfExporterTest {

    @Test
    fun buildDiaryPdfFileName_handlesBlankAndTitledEntries() {
        val date = LocalDate.of(2026, 12, 30)
        assertEquals(
            "Mewori_Diary_2026-12-30.pdf",
            MeworiPdfExporter.buildDiaryPdfFileName(date, "   "),
        )
        assertEquals(
            "Mewori_Diary_2026-12-30_Summer_Trip.pdf",
            MeworiPdfExporter.buildDiaryPdfFileName(date, "Summer Trip!"),
        )
    }

    @Test
    fun buildDiaryPdfFileName_sanitizesUnsafeCharactersAndPreservesUnicode() {
        val date = LocalDate.of(2026, 5, 14)
        val fileName = MeworiPdfExporter.buildDiaryPdfFileName(date, "Güzel Gün: /\\*?\"<>| 2026")
        assertEquals("Mewori_Diary_2026-05-14_Güzel_Gün_2026.pdf", fileName)

        val longTitle = "A".repeat(80)
        val truncated = MeworiPdfExporter.buildDiaryPdfFileName(date, longTitle)
        assertTrue(truncated.endsWith(".pdf"))
        assertTrue(truncated.length <= "Mewori_Diary_2026-05-14_".length + 32 + 4)
    }

    @Test
    fun buildDailyPagePdfFileName_formatsIsoDate() {
        assertEquals(
            "Mewori_Page_2026-12-30.pdf",
            MeworiPdfExporter.buildDailyPagePdfFileName(LocalDate.of(2026, 12, 30)),
        )
    }

    @Test
    fun computeLineSlices_paginatesCleanlyWithoutClippingOrInfiniteLoop() {
        assertEquals(emptyList<IntRange>(), MeworiPdfExporter.computeLineSlices(emptyList(), 100))

        // 5 lines of height 25 each -> bottoms [25, 50, 75, 100, 125], maxH = 60
        // Page 1: lines 0..1 (50 <= 60, 75 > 60)
        // Page 2: lines 2..3 (100 - 50 = 50 <= 60, 125 - 50 = 75 > 60)
        // Page 3: line 4..4 (125 - 100 = 25 <= 60)
        val slices = MeworiPdfExporter.computeLineSlices(listOf(25, 50, 75, 100, 125), 60)
        assertEquals(listOf(0..1, 2..3, 4..4), slices)

        // Single line taller than maxContentHeight still makes progress
        val oversized = MeworiPdfExporter.computeLineSlices(listOf(120, 240), 50)
        assertEquals(listOf(0..0, 1..1), oversized)
    }
}
