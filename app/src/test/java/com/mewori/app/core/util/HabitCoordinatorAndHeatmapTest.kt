package com.mewori.app.core.util

import com.mewori.app.domain.model.HabitDayEntry
import com.mewori.app.domain.model.HabitHistoryCell
import com.mewori.app.domain.model.HabitItem
import com.mewori.app.domain.model.HabitLog
import com.mewori.app.domain.model.HabitLogStatus
import com.mewori.app.domain.model.HabitTargetType
import com.mewori.app.domain.model.HabitType
import com.mewori.app.domain.model.RecurrenceSchedule
import com.mewori.app.domain.model.SpecialDayRepeat
import com.mewori.app.feature.habit.components.HabitEditorState
import com.mewori.app.feature.habit.components.alignHistoryCellsToWeeks
import com.mewori.app.feature.upcoming.UpcomingEventsViewModel
import com.mewori.app.feature.upcoming.UpcomingTimelineItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class HabitCoordinatorAndHeatmapTest {

    @Test
    fun validateEditorState_rejectsBlankTitleAndNonPositiveCountableTarget() {
        val invalid = HabitCoordinator.validateEditorState(
            HabitEditorState(
                title = "   ",
                habitType = HabitType.COUNTABLE,
                targetText = "0",
            ),
        )
        assertTrue(invalid is HabitSaveValidation.Invalid)
        invalid as HabitSaveValidation.Invalid
        assertTrue(invalid.titleError)
        assertTrue(invalid.targetError)
    }

    @Test
    fun validateEditorState_defaultsWeeklyMaskToStartDateWeekday() {
        // 2026-06-17 is Wednesday
        val wednesday = LocalDate.of(2026, 6, 17).toEpochDay()
        val result = HabitCoordinator.validateEditorState(
            HabitEditorState(
                title = "Swim",
                habitType = HabitType.COUNTABLE,
                targetText = "30",
                stepText = "5",
                startEpochDay = wednesday,
                repeatRule = SpecialDayRepeat.WEEKLY,
                repeatDaysMask = 0,
            ),
        )
        assertTrue(result is HabitSaveValidation.Valid)
        result as HabitSaveValidation.Valid
        assertEquals(30.0, result.targetValue, 0.001)
        assertEquals(5.0, result.stepValue, 0.001)
        assertEquals(RecurrenceSchedule.bitFor(DayOfWeek.WEDNESDAY), result.repeatDaysMask)
    }

    @Test
    fun alignHistoryCellsToWeeks_padsLeadingAndTrailingBlanksByWeekStart() {
        // 2026-06-17 is Wednesday (value=3)
        val wed = LocalDate.of(2026, 6, 17)
        val cells = (0L..3L).map { offset ->
            HabitHistoryCell(
                epochDay = wed.plusDays(offset).toEpochDay(),
                isScheduled = true,
                status = HabitLogStatus.DONE,
                value = 1.0,
                customStateLabel = null,
                isDone = true,
            )
        }

        val mondayRows = alignHistoryCellsToWeeks(cells, weekStartsOnMonday = true)
        assertEquals(1, mondayRows.size)
        assertEquals(7, mondayRows[0].size)
        // Mon=null, Tue=null, Wed=cell[0], Thu=cell[1], Fri=cell[2], Sat=cell[3], Sun=null
        assertNull(mondayRows[0][0])
        assertNull(mondayRows[0][1])
        assertEquals(wed.toEpochDay(), mondayRows[0][2]?.epochDay)
        assertNull(mondayRows[0][6])

        val sundayRows = alignHistoryCellsToWeeks(cells, weekStartsOnMonday = false)
        assertEquals(1, sundayRows.size)
        assertEquals(7, sundayRows[0].size)
        // Sun=null, Mon=null, Tue=null, Wed=cell[0], Thu=cell[1], Fri=cell[2], Sat=cell[3]
        assertNull(sundayRows[0][0])
        assertNull(sundayRows[0][1])
        assertNull(sundayRows[0][2])
        assertEquals(wed.toEpochDay(), sundayRows[0][3]?.epochDay)
    }

    @Test
    fun calculateStats_exposesLogsOlderThan56DayHistoryWindow() {
        val today = LocalDate.of(2026, 6, 17)
        val oldDay = today.minusDays(90).toEpochDay()
        val habit = HabitItem(
            id = 7L,
            title = "Journal",
            startEpochDay = today.minusDays(120).toEpochDay(),
        )
        val oldLog = HabitLog(
            habitId = 7L,
            epochDay = oldDay,
            status = HabitLogStatus.DONE,
            value = 1.0,
            note = "Felt great",
        )
        val stats = HabitStatsCalculator.calculateStats(
            habit = habit,
            logs = listOf(oldLog),
            today = today,
            historyDays = 56,
        )
        assertNull(stats.historyCells.firstOrNull { it.epochDay == oldDay })
        val resolved = stats.logsByEpochDay[oldDay]
        assertEquals(HabitLogStatus.DONE, resolved?.status)
        assertEquals("Felt great", resolved?.note)
    }

    @Test
    fun atMostCountableHabit_handlesZeroDoneAndOverLimitAccurately() {
        val habit = HabitItem(
            id = 8L,
            title = "Coffee",
            habitType = HabitType.COUNTABLE,
            targetType = HabitTargetType.AT_MOST,
            targetValue = 2.0,
        )
        val zeroDone = HabitLog(habitId = 8L, epochDay = 100L, status = HabitLogStatus.DONE, value = 0.0)
        val overLimit = HabitLog(habitId = 8L, epochDay = 101L, status = HabitLogStatus.NOT_DONE, value = 3.0)

        assertTrue(habit.isLogEffectivelyDone(zeroDone))
        assertFalse(habit.isLogOverLimit(zeroDone))
        assertFalse(habit.isLogEffectivelyDone(overLimit))
        assertTrue(habit.isLogOverLimit(overLimit))
    }

    @Test
    fun reorderHabitInBucket_swapsOnlyWithinMatchingDayAndCompletionBucket() {
        val today = LocalDate.of(2026, 6, 17).toEpochDay()
        val tomorrow = today + 1L
        val items = listOf(
            UpcomingTimelineItem.PlannedHabit(
                entry = HabitDayEntry(habit = HabitItem(id = 1L, title = "A", sortOrder = 0), epochDay = today),
                sortEpochDay = today,
            ),
            UpcomingTimelineItem.PlannedHabit(
                entry = HabitDayEntry(habit = HabitItem(id = 2L, title = "B", sortOrder = 1), epochDay = today),
                sortEpochDay = today,
            ),
            UpcomingTimelineItem.PlannedHabit(
                entry = HabitDayEntry(
                    habit = HabitItem(id = 3L, title = "C", sortOrder = 2),
                    epochDay = today,
                    log = HabitLog(habitId = 3L, epochDay = today, status = HabitLogStatus.DONE, value = 1.0),
                ),
                sortEpochDay = today,
            ),
            UpcomingTimelineItem.PlannedHabit(
                entry = HabitDayEntry(habit = HabitItem(id = 4L, title = "D", sortOrder = 3), epochDay = tomorrow),
                sortEpochDay = tomorrow,
            ),
        )

        // Swapping within (today, active) swaps 1 and 2 while keeping 3 and 4 in place.
        assertEquals(
            listOf(2L, 1L, 3L, 4L),
            UpcomingEventsViewModel.reorderHabitInBucket(items, habitId = 1L, moveUp = false),
        )
        // Moving last active habit (id=2) down must NOT cross into completed bucket (id=3).
        assertNull(UpcomingEventsViewModel.reorderHabitInBucket(items, habitId = 2L, moveUp = false))
        // Moving single item in tomorrow bucket up/down returns null.
        assertNull(UpcomingEventsViewModel.reorderHabitInBucket(items, habitId = 4L, moveUp = true))
    }

    @Test
    fun validateEditorState_rejectsInfiniteOrExcessiveCountableTarget() {
        val hugeDigits = "9".repeat(400)
        val overflow = HabitCoordinator.validateEditorState(
            HabitEditorState(
                title = "Read",
                habitType = HabitType.COUNTABLE,
                targetText = hugeDigits,
            ),
        )
        assertTrue(overflow is HabitSaveValidation.Invalid)
        assertTrue((overflow as HabitSaveValidation.Invalid).targetError)

        val aboveMax = HabitCoordinator.validateEditorState(
            HabitEditorState(
                title = "Read",
                habitType = HabitType.COUNTABLE,
                targetText = "2000000",
            ),
        )
        assertTrue(aboveMax is HabitSaveValidation.Invalid)
        assertTrue((aboveMax as HabitSaveValidation.Invalid).targetError)
        assertEquals("0", HabitItem.formatValue(Double.POSITIVE_INFINITY))
    }
}
