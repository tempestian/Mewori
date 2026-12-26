package com.mewori.app.core.alarm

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
}
