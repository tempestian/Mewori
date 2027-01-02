package com.mewori.app.feature.dailypage.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mewori.app.data.local.datastore.DiaryPaperStyle
import com.mewori.app.domain.model.PageTemplate
import com.mewori.app.ui.theme.MeworiDarkPalette
import com.mewori.app.ui.theme.MeworiPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotebookPaperGeometryTest {

    @Test
    fun pageTemplate_includesBlankAndResolvesIdsSafely() {
        assertEquals(PageTemplate.BLANK, PageTemplate.fromId("blank"))
        assertEquals(PageTemplate.CREAM_LINED, PageTemplate.fromId(null))
        assertEquals(PageTemplate.CREAM_LINED, PageTemplate.fromId("unknown_template"))
        assertEquals(PageTemplate.entries.size, PageTemplate.entries.map { it.id }.toSet().size)
    }

    @Test
    fun diaryPaperStyle_includesGridSakuraLavenderAndFallsBackToLined() {
        assertEquals(DiaryPaperStyle.GRID, DiaryPaperStyle.fromName("GRID"))
        assertEquals(DiaryPaperStyle.SAKURA, DiaryPaperStyle.fromName("SAKURA"))
        assertEquals(DiaryPaperStyle.LAVENDER, DiaryPaperStyle.fromName("LAVENDER"))
        assertEquals(DiaryPaperStyle.LINED, DiaryPaperStyle.fromName(null))
        assertEquals(DiaryPaperStyle.LINED, DiaryPaperStyle.fromName("INVALID"))
    }

    @Test
    fun scaledStepDp_clampsBetween1xAnd1_6x() {
        assertEquals(28.dp, NotebookPaperGeometry.scaledStepDp(28.dp, 0.85f))
        assertEquals(28.dp, NotebookPaperGeometry.scaledStepDp(28.dp, 1.0f))
        assertEquals(36.4f, NotebookPaperGeometry.scaledStepDp(28.dp, 1.3f).value, 0.01f)
        assertEquals(44.8f, NotebookPaperGeometry.scaledStepDp(28.dp, 2.2f).value, 0.01f)
    }

    @Test
    fun computeCenteredDotXs_isSymmetricWithinCanvasBounds() {
        val xs = NotebookPaperGeometry.computeCenteredDotXs(
            widthPx = 360f,
            stepPx = 28f,
            minEdgeInsetPx = 14f,
        )
        assertTrue(xs.size >= 10)
        assertTrue(xs.first() >= 14f)
        assertTrue(xs.last() <= 346f)
        assertEquals(xs.first(), 360f - xs.last(), 0.001f)
        for (i in 1 until xs.size) {
            assertEquals(28f, xs[i] - xs[i - 1], 0.001f)
        }
    }

    @Test
    fun computeCenteredDotXs_handlesInvalidInputs() {
        assertTrue(NotebookPaperGeometry.computeCenteredDotXs(0f, 28f, 14f).isEmpty())
        assertTrue(NotebookPaperGeometry.computeCenteredDotXs(360f, 0f, 14f).isEmpty())
        assertEquals(listOf(10f), NotebookPaperGeometry.computeCenteredDotXs(20f, 28f, 14f))
    }

    @Test
    fun computeSquareGridXs_anchorsCleanlyInLtrAndMirrorsInRtl() {
        val ltr = NotebookPaperGeometry.computeSquareGridXs(
            widthPx = 360f,
            stepPx = 28f,
            anchorInsetPx = 14f,
            isRtl = false,
        )
        val rtl = NotebookPaperGeometry.computeSquareGridXs(
            widthPx = 360f,
            stepPx = 28f,
            anchorInsetPx = 14f,
            isRtl = true,
        )
        assertEquals(14f, ltr.first(), 0.001f)
        assertEquals(360f - 14f, rtl.last(), 0.001f)
        assertEquals(ltr.size, rtl.size)
        // Verify RTL is the exact horizontal mirror of LTR
        for (i in ltr.indices) {
            assertEquals(360f - ltr[i], rtl[rtl.lastIndex - i], 0.001f)
        }
    }

    @Test
    fun computeSquareGridXs_stepInsetLeavesLeadingAndTrailingEdgesClear() {
        val step = 28f
        val width = 360f
        val ltr = NotebookPaperGeometry.computeSquareGridXs(
            widthPx = width,
            stepPx = step,
            anchorInsetPx = step,
            isRtl = false,
        )
        val rtl = NotebookPaperGeometry.computeSquareGridXs(
            widthPx = width,
            stepPx = step,
            anchorInsetPx = step,
            isRtl = true,
        )
        assertTrue(ltr.isNotEmpty())
        assertTrue(ltr.all { it > 0f && it < width })
        assertEquals(step, ltr.first(), 0.001f)
        assertTrue(rtl.isNotEmpty())
        assertTrue(rtl.all { it > 0f && it < width })
        assertEquals(width - step, rtl.last(), 0.001f)
    }

    @Test
    fun pastelGridTextStart_sitsInsideFirstCellNotOnGridLine() {
        val metrics = PageTemplate.PASTEL_GRID.paperMetrics()
        assertFalse(metrics.hasVerticalMargin)
        assertTrue(
            "Text start (${metrics.textStartPadding}) should sit past the 14.dp grid anchor",
            metrics.textStartPadding > 14.dp,
        )
    }

    @Test
    fun resolvePaperTemplateStyle_providesDistinctRulesAcrossModes() {
        val amoledPalette = MeworiDarkPalette.copy(
            notebookPaper = Color(0xFF0B0B0D),
            notebookRule = Color(0xFF2A2B31),
            templateSakuraPaper = Color(0xFF140D10),
            templateLavenderPaper = Color(0xFF100E16),
            templateLavenderMargin = Color(0xFF7B69A0),
        )
        val modes = listOf(
            Triple(MeworiPalette, false, false),
            Triple(MeworiDarkPalette, true, false),
            Triple(amoledPalette, true, true),
        )

        for ((palette, isDark, isAmoled) in modes) {
            for (template in PageTemplate.entries) {
                val style = resolvePaperTemplateStyle(template, palette, isDark, isAmoled)
                if (template == PageTemplate.BLANK) {
                    assertEquals(Color.Transparent, style.ruleColor)
                    assertNull(style.marginColor)
                } else {
                    assertNotEquals(Color.Transparent, style.ruleColor)
                    assertNotEquals(style.paperBackground, style.ruleColor)
                }
                if (template == PageTemplate.CREAM_LINED || template == PageTemplate.LAVENDER_LINED) {
                    assertNotNull(style.marginColor)
                    assertNotNull(style.secondaryMarginColor)
                } else {
                    assertNull(style.marginColor)
                }
            }

            assertEquals(Color.Transparent, resolveDiaryPaperRuleColor(DiaryPaperStyle.PLAIN, palette, isDark, isAmoled))
            assertNotEquals(Color.Transparent, resolveDiaryPaperRuleColor(DiaryPaperStyle.LINED, palette, isDark, isAmoled))
            assertNotEquals(Color.Transparent, resolveDiaryPaperRuleColor(DiaryPaperStyle.DOTTED, palette, isDark, isAmoled))
            assertNotEquals(Color.Transparent, resolveDiaryPaperRuleColor(DiaryPaperStyle.GRID, palette, isDark, isAmoled))
            val sakuraDiary = resolveDiaryPaperStyle(DiaryPaperStyle.SAKURA, palette, isDark, isAmoled)
            assertEquals(palette.templateSakuraPaper, sakuraDiary.paperBackground)
            assertNotEquals(Color.Transparent, sakuraDiary.ruleColor)
            val lavenderDiary = resolveDiaryPaperStyle(DiaryPaperStyle.LAVENDER, palette, isDark, isAmoled)
            assertEquals(palette.templateLavenderPaper, lavenderDiary.paperBackground)
            assertNotEquals(Color.Transparent, lavenderDiary.ruleColor)
        }
    }
}
