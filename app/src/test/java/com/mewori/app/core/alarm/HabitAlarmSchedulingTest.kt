package com.mewori.app.core.alarm

import com.mewori.app.domain.model.HabitFrequencyMode
import com.mewori.app.domain.model.HabitItem
import com.mewori.app.domain.model.SpecialDayRepeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class HabitAlarmSchedulingTest {

    private val zone: ZoneId = ZoneId.of("UTC")

    @Test
    fun habitAlarmTaskId_roundTripsAndNeverCollidesWithTasksOrSpecialDays() {
        val id = AlarmScheduler.habitAlarmTaskId(42L)
        assertTrue(AlarmScheduler.isHabitAlarmTaskId(id))
        assertEquals(42L, AlarmScheduler.extractHabitId(id))
        assertFalse(AlarmScheduler.isHabitAlarmTaskId(42L))
        assertFalse(AlarmScheduler.isHabitAlarmTaskId(-42L))
    }

    @Test
    fun resolveNextHabitAlarmDate_skipsCompletedDaysAndArchivedHabits() {
        val today = LocalDate.of(2026, 6, 15)
        val nowMillis = ZonedDateTime.of(2026, 6, 15, 8, 0, 0, 0, zone).toInstant().toEpochMilli()
        val habit = HabitItem(
            id = 10L,
            title = "Hydrate",
            startEpochDay = today.minusDays(5).toEpochDay(),
            repeatRule = SpecialDayRepeat.DAILY,
            alarmEnabled = true,
            alarmHour = 9,
            alarmMinute = 0,
        )

        assertEquals(
            today,
            AlarmScheduler.resolveNextHabitAlarmDate(habit, today, nowMillis, zone),
        )

        assertEquals(
            today.plusDays(1),
            AlarmScheduler.resolveNextHabitAlarmDate(
                habit = habit,
                fromDate = today,
                nowMillis = nowMillis,
                zoneId = zone,
                completedOrSkippedEpochDays = setOf(today.toEpochDay()),
            ),
        )

        assertNull(
            AlarmScheduler.resolveNextHabitAlarmDate(
                habit = habit.copy(isArchived = true),
                fromDate = today,
                nowMillis = nowMillis,
                zoneId = zone,
            ),
        )
    }

    @Test
    fun snoozeRequestCodesAndNotificationBuckets_neverCollideAcrossTasksHabitsAndSpecialDays() {
        val ids = listOf(1L, 42L, 500L, 999L, 250_001L)
        ids.forEach { id ->
            val taskId = id
            val specialDayId = -id
            val habitTaskId = AlarmScheduler.habitAlarmTaskId(id)

            val snoozeCodes = setOf(
                AlarmScheduler.requestCodeForSnooze(taskId),
                AlarmScheduler.requestCodeForSnooze(specialDayId),
                AlarmScheduler.requestCodeForSnooze(habitTaskId),
            )
            assertEquals("Snooze codes collided for id=$id", 3, snoozeCodes.size)

            val buckets = setOf(
                AlarmScheduler.notificationBucketOffset(taskId),
                AlarmScheduler.notificationBucketOffset(specialDayId),
                AlarmScheduler.notificationBucketOffset(habitTaskId),
            )
            assertEquals("Notification buckets collided for id=$id", 3, buckets.size)
        }
    }

    @Test
    fun resolveNextHabitAlarmDate_skipsRestOfWeekWhenFlexibleWeeklyGoalIsMet() {
        val monday = LocalDate.of(2026, 6, 15) // Monday
        val thursday = LocalDate.of(2026, 6, 18) // Thursday
        val nextMonday = LocalDate.of(2026, 6, 22)
        val nowMillis = ZonedDateTime.of(2026, 6, 18, 8, 0, 0, 0, zone).toInstant().toEpochMilli()

        val weeklyHabit = HabitItem(
            id = 20L,
            title = "Gym 3x/week",
            startEpochDay = monday.minusWeeks(1).toEpochDay(),
            frequencyMode = HabitFrequencyMode.FLEXIBLE_WEEKLY,
            frequencyTargetCount = 3,
            alarmEnabled = true,
            alarmHour = 9,
            alarmMinute = 0,
        )

        // Completed Mon, Tue, Wed -> target 3/3 met -> next alarm jumps to next Monday
        val done3 = setOf(
            monday.toEpochDay(),
            monday.plusDays(1).toEpochDay(),
            monday.plusDays(2).toEpochDay(),
        )
        assertEquals(
            nextMonday,
            AlarmScheduler.resolveNextHabitAlarmDate(
                habit = weeklyHabit,
                fromDate = thursday,
                nowMillis = nowMillis,
                zoneId = zone,
                completedOrSkippedEpochDays = done3,
                completedEpochDays = done3,
                weekStartsOnMonday = true,
            ),
        )

        // Only 2 done + 1 skipped -> goal NOT yet met -> schedules Thursday (same week)
        val done2 = setOf(monday.toEpochDay(), monday.plusDays(1).toEpochDay())
        val done2PlusSkippedWed = done2 + monday.plusDays(2).toEpochDay()
        assertEquals(
            thursday,
            AlarmScheduler.resolveNextHabitAlarmDate(
                habit = weeklyHabit,
                fromDate = thursday,
                nowMillis = nowMillis,
                zoneId = zone,
                completedOrSkippedEpochDays = done2PlusSkippedWed,
                completedEpochDays = done2,
                weekStartsOnMonday = true,
            ),
        )

        // Sunday week start: Sun Jun 14 .. Sat Jun 20 -> next period starts Sun Jun 21
        assertEquals(
            LocalDate.of(2026, 6, 21),
            AlarmScheduler.resolveNextHabitAlarmDate(
                habit = weeklyHabit,
                fromDate = thursday,
                nowMillis = nowMillis,
                zoneId = zone,
                completedOrSkippedEpochDays = done3,
                completedEpochDays = done3,
                weekStartsOnMonday = false,
            ),
        )
    }

    @Test
    fun resolveNextHabitAlarmDate_skipsRestOfMonthWhenFlexibleMonthlyGoalIsMet() {
        val june10 = LocalDate.of(2026, 6, 10)
        val nowMillis = ZonedDateTime.of(2026, 6, 10, 8, 0, 0, 0, zone).toInstant().toEpochMilli()
        val monthlyHabit = HabitItem(
            id = 21L,
            title = "Deep clean 4x/month",
            startEpochDay = LocalDate.of(2026, 6, 1).toEpochDay(),
            frequencyMode = HabitFrequencyMode.FLEXIBLE_MONTHLY,
            frequencyTargetCount = 4,
            alarmEnabled = true,
            alarmHour = 9,
            alarmMinute = 0,
        )
        val done4InJune = setOf(
            LocalDate.of(2026, 6, 1).toEpochDay(),
            LocalDate.of(2026, 6, 3).toEpochDay(),
            LocalDate.of(2026, 6, 5).toEpochDay(),
            LocalDate.of(2026, 6, 8).toEpochDay(),
        )

        assertEquals(
            LocalDate.of(2026, 7, 1),
            AlarmScheduler.resolveNextHabitAlarmDate(
                habit = monthlyHabit,
                fromDate = june10,
                nowMillis = nowMillis,
                zoneId = zone,
                completedOrSkippedEpochDays = done4InJune,
                completedEpochDays = done4InJune,
            ),
        )
    }
}
