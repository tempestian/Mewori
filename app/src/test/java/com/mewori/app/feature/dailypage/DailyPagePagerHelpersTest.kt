package com.mewori.app.feature.dailypage

import com.mewori.app.domain.model.ExtraPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DailyPagePagerHelpersTest {

    @Test
    fun safePageOffsetDistance_matchesStandardOffsetWithinRange() {
        assertEquals(
            -1.25f,
            safePageOffsetDistance(pageSlot = 0, currentPage = 1, currentPageOffsetFraction = 0.25f, pageCount = 3),
            0.0001f,
        )
        assertEquals(
            -0.25f,
            safePageOffsetDistance(pageSlot = 1, currentPage = 1, currentPageOffsetFraction = 0.25f, pageCount = 3),
            0.0001f,
        )
        assertEquals(
            0.75f,
            safePageOffsetDistance(pageSlot = 2, currentPage = 1, currentPageOffsetFraction = 0.25f, pageCount = 3),
            0.0001f,
        )
    }

    @Test
    fun safePageOffsetDistance_neverThrowsWhenPageCountShrinksFromThreePlusToOne() {
        // Reproduces #60: navigating from a 3-page (or 5-page) day to a 1-page day
        // while slot >= 2 is still in a graphicsLayer draw pass.
        assertEquals(
            0f,
            safePageOffsetDistance(pageSlot = 2, currentPage = 2, currentPageOffsetFraction = 0f, pageCount = 1),
            0.0001f,
        )
        assertEquals(
            0f,
            safePageOffsetDistance(pageSlot = 4, currentPage = 3, currentPageOffsetFraction = 0f, pageCount = 1),
            0.0001f,
        )
        assertEquals(
            0f,
            safePageOffsetDistance(pageSlot = 3, currentPage = 2, currentPageOffsetFraction = 0f, pageCount = 2),
            0.0001f,
        )
        assertEquals(
            0f,
            safePageOffsetDistance(pageSlot = -1, currentPage = 0, currentPageOffsetFraction = 0f, pageCount = 0),
            0.0001f,
        )
    }

    @Test
    fun dailyPagePagerSlotKey_isUniqueAcrossSlotsAndDaysEvenWhenOutOfBounds() {
        val extras = listOf(
            ExtraPage(epochDay = 20_500L, pageIndex = 1),
            ExtraPage(epochDay = 20_500L, pageIndex = 2),
        )
        val keysDayA = (0..4).map { slot -> dailyPagePagerSlotKey(20_500L, extras, slot) }
        assertEquals(keysDayA.size, keysDayA.toSet().size)

        val keyDayBMain = dailyPagePagerSlotKey(20_501L, emptyList(), 0)
        assertNotEquals(keysDayA.first(), keyDayBMain)
    }
}
