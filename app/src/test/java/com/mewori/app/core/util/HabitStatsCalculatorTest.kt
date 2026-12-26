package com.mewori.app.core.util

import com.mewori.app.domain.model.HabitCustomState
import com.mewori.app.domain.model.HabitFrequencyMode
import com.mewori.app.domain.model.HabitItem
import com.mewori.app.domain.model.HabitLog
import com.mewori.app.domain.model.HabitLogStatus
import com.mewori.app.domain.model.HabitTargetType
import com.mewori.app.domain.model.HabitType
import com.mewori.app.domain.model.RecurrenceSchedule
import com.mewori.app.domain.model.SpecialDayRepeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class HabitStatsCalculatorTest {

    @Test
    fun dailyHabit_currentStreak_countsConsecutiveDaysAndPreservesAcrossTodayPending() {
        val today = LocalDate.of(2026, 6, 15)
        val habit = HabitItem(
            id = 1L,
            title = "Meditate",
            startEpochDay = today.minusDays(10).toEpochDay(),
            repeatRule = SpecialDayRepeat.DAILY,
        )
        val logs = listOf(
            HabitLog(1L, today.minusDays(3).toEpochDay(), HabitLogStatus.DONE, 1.0),
            HabitLog(1L, today.minusDays(2).toEpochDay(), HabitLogStatus.DONE, 1.0),
            HabitLog(1L, today.minusDays(1).toEpochDay(), HabitLogStatus.DONE, 1.0),
        )

        val stats = HabitStatsCalculator.calculateStats(habit, logs, today = today)
        assertEquals(3, stats.currentStreak)
        assertEquals(3, stats.bestStreak)
        assertEquals(3, stats.totalDoneCount)
    }

    @Test
    fun skippedDay_preservesStreakWithoutIncrementingOrPenalizingRate() {
        val today = LocalDate.of(2026, 6, 15)
        val habit = HabitItem(
            id = 1L,
            title = "Workout",
            startEpochDay = today.minusDays(3).toEpochDay(),
            repeatRule = SpecialDayRepeat.DAILY,
        )
        val logs = listOf(
            HabitLog(1L, today.minusDays(3).toEpochDay(), HabitLogStatus.DONE, 1.0),
            HabitLog(1L, today.minusDays(2).toEpochDay(), HabitLogStatus.SKIPPED, 0.0),
            HabitLog(1L, today.minusDays(1).toEpochDay(), HabitLogStatus.DONE, 1.0),
            HabitLog(1L, today.toEpochDay(), HabitLogStatus.DONE, 1.0),
        )

        val stats = HabitStatsCalculator.calculateStats(habit, logs, today = today)
        assertEquals(3, stats.currentStreak)
        assertEquals(3, stats.bestStreak)
        assertEquals(1, stats.totalSkippedCount)
        // 4 scheduled days, 1 skipped => 3/3 = 1.0f
        assertEquals(1.0f, stats.completionRate30d, 0.001f)
    }

    @Test
    fun countableHabit_onlyCountsDoneWhenTargetReached_andComputesTotals() {
        val today = LocalDate.of(2026, 6, 15)
        val habit = HabitItem(
            id = 2L,
            title = "Read",
            habitType = HabitType.COUNTABLE,
            targetValue = 20.0,
            unit = "pages",
            startEpochDay = today.minusDays(2).toEpochDay(),
            repeatRule = SpecialDayRepeat.DAILY,
        )
        val partialLog = HabitLog(2L, today.minusDays(2).toEpochDay(), HabitLogStatus.DONE, 10.0)
        val fullLog1 = HabitLog(2L, today.minusDays(1).toEpochDay(), HabitLogStatus.DONE, 25.0)
        val fullLog2 = HabitLog(2L, today.toEpochDay(), HabitLogStatus.DONE, 20.0)

        assertFalse(habit.isLogEffectivelyDone(partialLog))
        assertTrue(habit.isLogEffectivelyDone(fullLog1))
        assertEquals(0.5f, habit.progressFraction(partialLog), 0.001f)
        assertEquals(1.0f, habit.progressFraction(fullLog1), 0.001f)

        val stats = HabitStatsCalculator.calculateStats(
            habit,
            listOf(partialLog, fullLog1, fullLog2),
            today = today,
        )
        assertEquals(2, stats.currentStreak)
        assertEquals(55.0, stats.totalValue30d, 0.001)
        assertEquals(55.0 / 3.0, stats.averageValue30d, 0.001)
    }

    @Test
    fun weeklyHabit_skipsNonScheduledDaysForStreak() {
        // 2026-06-15 is Monday
        val monday = LocalDate.of(2026, 6, 15)
        val mask = RecurrenceSchedule.bitFor(DayOfWeek.MONDAY) or RecurrenceSchedule.bitFor(DayOfWeek.THURSDAY)
        val habit = HabitItem(
            id = 3L,
            title = "Run",
            startEpochDay = monday.minusDays(14).toEpochDay(),
            repeatRule = SpecialDayRepeat.WEEKLY,
            repeatDaysMask = mask,
        )
        // Complete previous Mon (Jun 8), previous Thu (Jun 11), and today Mon (Jun 15)
        val logs = listOf(
            HabitLog(3L, LocalDate.of(2026, 6, 8).toEpochDay(), HabitLogStatus.DONE, 1.0),
            HabitLog(3L, LocalDate.of(2026, 6, 11).toEpochDay(), HabitLogStatus.DONE, 1.0),
            HabitLog(3L, LocalDate.of(2026, 6, 15).toEpochDay(), HabitLogStatus.DONE, 1.0),
        )

        val stats = HabitStatsCalculator.calculateStats(habit, logs, today = monday)
        assertEquals(3, stats.currentStreak)
        assertEquals(3, stats.bestStreak)
    }

    @Test
    fun customState_respectsCountsAsDoneFlag() {
        val today = LocalDate.of(2026, 6, 15)
        val habit = HabitItem(
            id = 4L,
            title = "Study",
            startEpochDay = today.minusDays(2).toEpochDay(),
            customStates = listOf(
                HabitCustomState("Light session", countsAsDone = true),
                HabitCustomState("Sick", countsAsDone = false),
            ),
        )
        val doneCustom = HabitLog(4L, today.toEpochDay(), HabitLogStatus.CUSTOM, customStateLabel = "Light session")
        val notDoneCustom = HabitLog(4L, today.minusDays(1).toEpochDay(), HabitLogStatus.CUSTOM, customStateLabel = "Sick")

        assertTrue(habit.isLogEffectivelyDone(doneCustom))
        assertFalse(habit.isLogEffectivelyDone(notDoneCustom))
    }

    @Test
    fun formatValue_stripsTrailingZerosCleanly() {
        assertEquals("20", HabitItem.formatValue(20.0))
        assertEquals("1.5", HabitItem.formatValue(1.50))
        assertEquals("0.25", HabitItem.formatValue(0.25))
    }

    @Test
    fun atMostCountableHabit_marksUnderLimitDoneAndOverLimitWarning() {
        val today = LocalDate.of(2026, 6, 15)
        val habit = HabitItem(
            id = 5L,
            title = "Coffee limit",
            habitType = HabitType.COUNTABLE,
            targetType = HabitTargetType.AT_MOST,
            targetValue = 2.0,
            unit = "cups",
            startEpochDay = today.minusDays(2).toEpochDay(),
        )
        val okLog = HabitLog(5L, today.minusDays(1).toEpochDay(), HabitLogStatus.DONE, 2.0)
        val overLog = HabitLog(5L, today.toEpochDay(), HabitLogStatus.NOT_DONE, 3.0)

        assertTrue(habit.isLogEffectivelyDone(okLog))
        assertFalse(habit.isLogOverLimit(okLog))
        assertFalse(habit.isLogEffectivelyDone(overLog))
        assertTrue(habit.isLogOverLimit(overLog))
    }

    @Test
    fun flexibleWeeklyHabit_countsPeriodProgressAndWeeklyStreaks() {
        // 2026-06-17 is Wednesday
        val wed = LocalDate.of(2026, 6, 17)
        val habit = HabitItem(
            id = 6L,
            title = "Gym",
            startEpochDay = wed.minusDays(20).toEpochDay(),
            frequencyMode = HabitFrequencyMode.FLEXIBLE_WEEKLY,
            frequencyTargetCount = 3,
        )
        // Last week (Jun 8..14): 3 days done -> completed week!
        // This week (Jun 15..21): 2 days done so far (in progress)
        val logs = listOf(
            HabitLog(6L, LocalDate.of(2026, 6, 8).toEpochDay(), HabitLogStatus.DONE, 1.0),
            HabitLog(6L, LocalDate.of(2026, 6, 10).toEpochDay(), HabitLogStatus.DONE, 1.0),
            HabitLog(6L, LocalDate.of(2026, 6, 12).toEpochDay(), HabitLogStatus.DONE, 1.0),
            HabitLog(6L, LocalDate.of(2026, 6, 15).toEpochDay(), HabitLogStatus.DONE, 1.0),
            HabitLog(6L, LocalDate.of(2026, 6, 17).toEpochDay(), HabitLogStatus.DONE, 1.0),
        )
        val logsByDay = logs.associateBy { it.epochDay }
        val progress = HabitStatsCalculator.calculateFlexiblePeriodProgress(habit, logsByDay, wed, weekStartsOnMonday = true)
        assertEquals(2 to 3, progress)

        val stats = HabitStatsCalculator.calculateStats(habit, logs, today = wed, weekStartsOnMonday = true)
        assertEquals(1, stats.currentStreak)
        assertEquals(1, stats.bestStreak)
        assertEquals(6, stats.monthlyPoints.size)
        assertEquals(7, stats.weekdayPoints.size)

        val strip = HabitStatsCalculator.buildRecentSevenDays(habit, logsByDay, wed)
        assertEquals(7, strip.size)
        assertTrue(strip.last().isDone)
    }

    @Test
    fun archivedHabit_preservesScheduledCellsInHeatmapAndRecentStrip() {
        val today = LocalDate.of(2026, 6, 17)
        val archived = HabitItem(
            id = 9L,
            title = "Old Daily",
            startEpochDay = today.minusDays(10).toEpochDay(),
            repeatRule = SpecialDayRepeat.DAILY,
            isArchived = true,
        )
        val stats = HabitStatsCalculator.calculateStats(
            habit = archived,
            logs = emptyList(),
            today = today,
            historyDays = 14,
        )
        val scheduledCells = stats.historyCells.count { it.isScheduled }
        assertEquals(11, scheduledCells) // start (today-10) through today inclusive

        val strip = HabitStatsCalculator.buildRecentSevenDays(archived, emptyMap(), today)
        assertEquals(7, strip.count { it.isScheduled })
    }
}
