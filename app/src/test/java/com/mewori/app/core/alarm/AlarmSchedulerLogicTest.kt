package com.mewori.app.core.alarm

import androidx.core.app.NotificationCompat
import com.mewori.app.domain.model.HabitFrequencyMode
import com.mewori.app.domain.model.HabitItem
import com.mewori.app.domain.model.PlanItemType
import com.mewori.app.domain.model.SpecialDay
import com.mewori.app.domain.model.SpecialDayRepeat
import com.mewori.app.domain.model.TaskItem
import com.mewori.app.domain.repository.HabitAlarmCompletions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmSchedulerLogicTest {

    private val zone = ZoneId.of("Europe/Istanbul")

    @Test
    fun requestCodeForSnooze_neverCollidesBetweenTasksAndSpecialDays() {
        val ids = listOf(1L, 42L, 999L)
        ids.forEach { id ->
            val taskSnoozeCode = AlarmScheduler.requestCodeForSnooze(id)
            val specialDaySnoozeCode = AlarmScheduler.requestCodeForSnooze(-id)
            assertNotEquals(taskSnoozeCode, specialDaySnoozeCode)
            assertTrue(taskSnoozeCode in 2_000_000..2_249_999)
            assertTrue(specialDaySnoozeCode in 2_250_000..2_499_999)
        }
    }

    @Test
    fun resolveNextSpecialDayTargetDate_advancesPastTodayWhenRepeatingTimePassed() {
        val today = LocalDate.of(2026, 12, 13)
        val nowMillis = ZonedDateTime.of(2026, 12, 13, 10, 0, 0, 0, zone).toInstant().toEpochMilli()

        val daily = SpecialDay(
            id = 1L,
            epochDay = today.toEpochDay(),
            title = "Daily",
            repeatRule = SpecialDayRepeat.DAILY,
            remindHour = 9,
            remindMinute = 0,
        )
        assertEquals(
            today.plusDays(1),
            AlarmScheduler.resolveNextSpecialDayTargetDate(daily, today, nowMillis, zone),
        )

        val weekly = daily.copy(repeatRule = SpecialDayRepeat.WEEKLY)
        assertEquals(
            today.plusWeeks(1),
            AlarmScheduler.resolveNextSpecialDayTargetDate(weekly, today, nowMillis, zone),
        )

        val monthly = daily.copy(repeatRule = SpecialDayRepeat.MONTHLY)
        assertEquals(
            today.plusMonths(1),
            AlarmScheduler.resolveNextSpecialDayTargetDate(monthly, today, nowMillis, zone),
        )

        val yearly = daily.copy(repeatRule = SpecialDayRepeat.YEARLY)
        assertEquals(
            today.plusYears(1),
            AlarmScheduler.resolveNextSpecialDayTargetDate(yearly, today, nowMillis, zone),
        )
    }

    @Test
    fun resolveNextSpecialDayTargetDate_keepsTodayWhenReminderTimeInFuture() {
        val today = LocalDate.of(2026, 12, 13)
        val nowMillis = ZonedDateTime.of(2026, 12, 13, 8, 0, 0, 0, zone).toInstant().toEpochMilli()
        val daily = SpecialDay(
            id = 2L,
            epochDay = today.toEpochDay(),
            title = "Morning",
            repeatRule = SpecialDayRepeat.DAILY,
            remindHour = 9,
            remindMinute = 0,
        )

        assertEquals(
            today,
            AlarmScheduler.resolveNextSpecialDayTargetDate(daily, today, nowMillis, zone),
        )
    }

    @Test
    fun resolveNextSpecialDayTargetDate_doesNotAdvanceNonRepeatingSpecialDay() {
        val today = LocalDate.of(2026, 12, 13)
        val nowMillis = ZonedDateTime.of(2026, 12, 13, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val oneTime = SpecialDay(
            id = 3L,
            epochDay = today.toEpochDay(),
            title = "Once",
            repeatRule = SpecialDayRepeat.NONE,
            remindHour = 9,
            remindMinute = 0,
        )

        assertEquals(
            today,
            AlarmScheduler.resolveNextSpecialDayTargetDate(oneTime, today, nowMillis, zone),
        )
    }

    @Test
    fun resolveNextTaskAlarmDate_skipsCompletedRepeatingOccurrencesTodayAndInFuture() {
        val today = LocalDate.of(2026, 12, 13)
        val nowMillis = ZonedDateTime.of(2026, 12, 13, 8, 0, 0, 0, zone).toInstant().toEpochMilli()
        val dailyTask = TaskItem(
            id = 10L,
            epochDay = today.toEpochDay(),
            title = "Daily meds",
            itemType = PlanItemType.TASK,
            repeatRule = SpecialDayRepeat.DAILY,
            alarmEnabled = true,
            alarmHour = 9,
            alarmMinute = 0,
        )

        val completedDays = setOf(
            today.toEpochDay(),
            today.plusDays(1).toEpochDay(),
        )

        assertEquals(
            today.plusDays(2),
            AlarmScheduler.resolveNextTaskAlarmDate(
                task = dailyTask,
                fromDate = today,
                nowMillis = nowMillis,
                zoneId = zone,
                completedEpochDays = completedDays,
            ),
        )
    }

    @Test
    fun shouldAdvanceSpecialDayCycle_onlyAdvancesOnFinalOffsetOrAfterTargetDay() {
        val targetDay = LocalDate.of(2026, 12, 20).toEpochDay()

        assertFalse(
            AlarmScheduler.shouldAdvanceSpecialDayCycle(
                reminderOffset = 1,
                targetEpochDay = targetDay,
                todayEpochDay = targetDay,
            ),
        )
        assertTrue(
            AlarmScheduler.shouldAdvanceSpecialDayCycle(
                reminderOffset = 0,
                targetEpochDay = targetDay,
                todayEpochDay = targetDay,
            ),
        )
        assertTrue(
            AlarmScheduler.shouldAdvanceSpecialDayCycle(
                reminderOffset = 1,
                targetEpochDay = targetDay,
                todayEpochDay = targetDay + 1L,
            ),
        )
    }

    @Test
    fun resolveNextTaskAlarmDate_skipsExcludedDaysAndRespectsRepeatEnd() {
        val today = LocalDate.of(2026, 12, 13)
        val nowMillis = ZonedDateTime.of(2026, 12, 13, 8, 0, 0, 0, zone).toInstant().toEpochMilli()
        val dailyTask = TaskItem(
            id = 20L,
            epochDay = today.toEpochDay(),
            title = "Daily alarm",
            itemType = PlanItemType.TASK,
            repeatRule = SpecialDayRepeat.DAILY,
            repeatEndEpochDay = today.plusDays(2).toEpochDay(),
            excludedEpochDays = setOf(today.toEpochDay()),
            alarmEnabled = true,
            alarmHour = 9,
            alarmMinute = 0,
        )

        // Today is excluded, tomorrow is completed -> next alarm must be day + 2
        assertEquals(
            today.plusDays(2),
            AlarmScheduler.resolveNextTaskAlarmDate(
                task = dailyTask,
                fromDate = today,
                nowMillis = nowMillis,
                zoneId = zone,
                completedEpochDays = setOf(today.plusDays(1).toEpochDay()),
            ),
        )

        // After repeatEndEpochDay -> no alarm scheduled (null)
        assertEquals(
            null,
            AlarmScheduler.resolveNextTaskAlarmDate(
                task = dailyTask,
                fromDate = today.plusDays(3),
                nowMillis = nowMillis,
                zoneId = zone,
            ),
        )
    }

    @Test
    fun resolveNextSpecialDayTargetDate_advancesMultipleOccurrencesWhenDelayed() {
        val originalDay = LocalDate.of(2026, 12, 10)
        val nowMillis = ZonedDateTime.of(2026, 12, 14, 11, 0, 0, 0, zone).toInstant().toEpochMilli()

        val daily = SpecialDay(
            id = 30L,
            epochDay = originalDay.toEpochDay(),
            title = "Daily Sync",
            repeatRule = SpecialDayRepeat.DAILY,
            remindHour = 9,
            remindMinute = 0,
        )
        assertEquals(
            LocalDate.of(2026, 12, 15),
            AlarmScheduler.resolveNextSpecialDayTargetDate(daily, originalDay, nowMillis, zone),
        )
    }

    @Test
    fun resolveNextSpecialDayTargetDate_usesStartDatesForOngoingMultiDayRepeatingEvent() {
        val start = LocalDate.of(2026, 12, 24)
        val end = LocalDate.of(2026, 12, 26)
        val holiday = SpecialDay(
            id = 31L,
            epochDay = start.toEpochDay(),
            endEpochDay = end.toEpochDay(),
            title = "Holiday Break",
            repeatRule = SpecialDayRepeat.YEARLY,
            remindHour = 9,
            remindMinute = 0,
        )

        // Queried on Dec 25 (middle of ongoing 3-day span): next reminder start must be Dec 24, 2027 (not Dec 25, 2026)
        val dec25 = LocalDate.of(2026, 12, 25)
        val nowMillis = ZonedDateTime.of(2026, 12, 25, 8, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(
            LocalDate.of(2027, 12, 24),
            AlarmScheduler.resolveNextSpecialDayTargetDate(holiday, dec25, nowMillis, zone),
        )
    }

    @Test
    fun bootCompletedReceiver_supportsQuickbootAndDropsLockedBootCompleted() {
        assertTrue(BootCompletedReceiver.isSupportedAction("android.intent.action.BOOT_COMPLETED", 34))
        assertFalse(BootCompletedReceiver.isSupportedAction(BootCompletedReceiver.ACTION_QUICKBOOT_POWERON, 34))
        assertFalse(BootCompletedReceiver.isSupportedAction(BootCompletedReceiver.ACTION_HTC_QUICKBOOT_POWERON, 34))
        assertFalse(BootCompletedReceiver.isSupportedAction("android.intent.action.LOCKED_BOOT_COMPLETED", 34))
        assertFalse(BootCompletedReceiver.isSupportedAction(null, 34))
    }

    @Test
    fun resolveNextSpecialDayReminder_chainsSingleNearestFutureOffsetAndUsesAlarmClockOnlyOnMainDay() {
        val eventDay = LocalDate.of(2026, 12, 20)
        val specialDay = SpecialDay(
            id = 77L,
            epochDay = eventDay.toEpochDay(),
            title = "Birthday",
            repeatRule = SpecialDayRepeat.YEARLY,
            remindMe = true,
            remindDaysBefore = 3,
            remindHour = 9,
            remindMinute = 0,
        )

        // On Dec 15 -> nearest future reminder is offset 3 (Dec 17 09:00), NOT AlarmClock
        val dec15 = ZonedDateTime.of(2026, 12, 15, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val first = AlarmScheduler.resolveNextSpecialDayReminder(specialDay, LocalDate.of(2026, 12, 15), dec15, zone)!!
        assertEquals(3, first.reminderOffset)
        assertEquals(eventDay, first.targetDate)
        assertFalse(AlarmScheduler.shouldUseAlarmClock(isSnooze = false, isTaskAlarm = false, reminderOffset = first.reminderOffset))

        // Right after Dec 17 09:00 fires -> chains to offset 2 (Dec 18 09:00)
        val afterDec17 = ZonedDateTime.of(2026, 12, 17, 9, 1, 0, 0, zone).toInstant().toEpochMilli()
        val second = AlarmScheduler.resolveNextSpecialDayReminder(specialDay, LocalDate.of(2026, 12, 17), afterDec17, zone)!!
        assertEquals(2, second.reminderOffset)

        // After Dec 19 09:00 fires -> chains to offset 0 (event day Dec 20 09:00), which DOES use AlarmClock
        val afterDec19 = ZonedDateTime.of(2026, 12, 19, 9, 1, 0, 0, zone).toInstant().toEpochMilli()
        val mainDay = AlarmScheduler.resolveNextSpecialDayReminder(specialDay, LocalDate.of(2026, 12, 19), afterDec19, zone)!!
        assertEquals(0, mainDay.reminderOffset)
        assertTrue(AlarmScheduler.shouldUseAlarmClock(isSnooze = false, isTaskAlarm = false, reminderOffset = mainDay.reminderOffset))
        assertTrue(AlarmScheduler.shouldUseAlarmClock(isSnooze = false, isTaskAlarm = true, reminderOffset = 0))
        assertTrue(AlarmScheduler.shouldUseAlarmClock(isSnooze = true, isTaskAlarm = false, reminderOffset = 2))
    }

    @Test
    fun resolveNextSpecialDayReminder_skipsJustFiredPreReminderOnEarlyDelivery() {
        val eventDay = LocalDate.of(2026, 12, 20)
        val specialDay = SpecialDay(
            id = 78L,
            epochDay = eventDay.toEpochDay(),
            title = "Anniversary",
            repeatRule = SpecialDayRepeat.YEARLY,
            remindMe = true,
            remindDaysBefore = 3,
            remindHour = 9,
            remindMinute = 0,
        )

        // Delivered 5 seconds early for offset 3 (Dec 17 08:59:55)
        val slightlyBeforeDec17 = ZonedDateTime.of(2026, 12, 17, 8, 59, 55, 0, zone).toInstant().toEpochMilli()
        val next = AlarmScheduler.resolveNextSpecialDayReminder(
            specialDay = specialDay,
            fromDate = LocalDate.of(2026, 12, 17),
            nowMillis = slightlyBeforeDec17,
            zoneId = zone,
            skipTargetEpochDay = eventDay.toEpochDay(),
            skipAtOrAboveOffset = 3,
        )!!
        assertEquals(eventDay, next.targetDate)
        assertEquals(2, next.reminderOffset)

        // Delivered 5 seconds early for offset 0 (Dec 20 08:59:55) -> advances to next year
        val slightlyBeforeDec20 = ZonedDateTime.of(2026, 12, 20, 8, 59, 55, 0, zone).toInstant().toEpochMilli()
        val nextYear = AlarmScheduler.resolveNextSpecialDayReminder(
            specialDay = specialDay,
            fromDate = LocalDate.of(2026, 12, 20),
            nowMillis = slightlyBeforeDec20,
            zoneId = zone,
            skipTargetEpochDay = eventDay.toEpochDay(),
            skipAtOrAboveOffset = 0,
        )!!
        assertEquals(LocalDate.of(2027, 12, 20), nextYear.targetDate)
        assertEquals(3, nextYear.reminderOffset)
    }

    @Test
    fun pendingAlarmStore_serializesUpsertsRemovesAppliesUpdateAndClassifiesRecovery() {
        val now = 1_750_000_000_000L
        val futureAlarm = PendingScheduledAlarm(
            taskId = 10L,
            title = "Morning pill",
            notes = "With water",
            epochDay = 20_500L,
            triggerAtMillis = now + 300_000L,
            reminderOffset = 0,
        )
        val recentMissedAlarm = PendingScheduledAlarm(
            taskId = -5L,
            title = "Birthday",
            notes = "2 days left",
            epochDay = 20_502L,
            triggerAtMillis = now - 600_000L,
            reminderOffset = 2,
        )
        val oldExpiredAlarm = PendingScheduledAlarm(
            taskId = AlarmScheduler.habitAlarmTaskId(3L),
            title = "Run",
            notes = "",
            epochDay = 20_498L,
            triggerAtMillis = now - (AlarmScheduler.MISSED_ALARM_LOOKBACK_MS + 60_000L),
            reminderOffset = 0,
        )

        var list = PendingAlarmStore.upsert(emptyList(), futureAlarm)
        list = PendingAlarmStore.upsert(list, recentMissedAlarm)
        list = PendingAlarmStore.upsert(list, futureAlarm.copy(triggerAtMillis = now + 600_000L))
        assertEquals(2, list.size)

        val encoded = PendingAlarmStore.serialize(list)
        val decoded = PendingAlarmStore.deserialize(encoded)
        assertEquals(list, decoded)
        assertEquals(emptyList<PendingScheduledAlarm>(), PendingAlarmStore.deserialize("{corrupt"))

        val afterNullUpdate = PendingAlarmStore.applyScheduleUpdate(decoded, 10L, null)
        assertEquals(listOf(recentMissedAlarm), afterNullUpdate)

        val afterUpsertUpdate = PendingAlarmStore.applyScheduleUpdate(afterNullUpdate, futureAlarm.taskId, futureAlarm)
        assertEquals(2, afterUpsertUpdate.size)

        assertEquals(ScheduledAlarmRecoveryAction.KEEP_FUTURE, PendingAlarmStore.classifyForRecovery(futureAlarm, now))
        assertEquals(ScheduledAlarmRecoveryAction.CHECK_MISSED, PendingAlarmStore.classifyForRecovery(recentMissedAlarm, now))
        assertEquals(ScheduledAlarmRecoveryAction.DROP_EXPIRED, PendingAlarmStore.classifyForRecovery(oldExpiredAlarm, now))
    }

    @Test
    fun missedAlarmRecovery_changingAlarmTimeToPastDoesNotTriggerFalseMissedAlarm() {
        val day = LocalDate.of(2026, 12, 13)
        val createdYesterday = ZonedDateTime.of(2026, 12, 12, 8, 0, 0, 0, zone).toInstant().toEpochMilli()
        val at1000 = ZonedDateTime.of(2026, 12, 13, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val at1500 = ZonedDateTime.of(2026, 12, 13, 15, 0, 0, 0, zone).toInstant().toEpochMilli()
        val bootAt1600 = ZonedDateTime.of(2026, 12, 13, 16, 0, 0, 0, zone).toInstant().toEpochMilli()

        val initialOneShot = TaskItem(
            id = 51L,
            epochDay = day.toEpochDay(),
            title = "Pay bill",
            itemType = PlanItemType.TASK,
            repeatRule = SpecialDayRepeat.NONE,
            alarmEnabled = true,
            alarmHour = 18,
            alarmMinute = 0,
            createdAtMillis = createdYesterday,
        )
        val initialRepeating = TaskItem(
            id = 52L,
            epochDay = day.minusDays(2).toEpochDay(),
            title = "Daily vitamins",
            itemType = PlanItemType.TASK,
            repeatRule = SpecialDayRepeat.DAILY,
            alarmEnabled = true,
            alarmHour = 18,
            alarmMinute = 0,
            createdAtMillis = createdYesterday,
        )
        val initialSpecialDay = SpecialDay(
            id = 81L,
            epochDay = day.toEpochDay(),
            title = "Anniversary",
            repeatRule = SpecialDayRepeat.YEARLY,
            remindMe = true,
            remindDaysBefore = 0,
            remindHour = 18,
            remindMinute = 0,
            createdAtMillis = createdYesterday,
        )
        val initialHabit = HabitItem(
            id = 91L,
            title = "Read",
            startEpochDay = day.minusDays(2).toEpochDay(),
            repeatRule = SpecialDayRepeat.DAILY,
            alarmEnabled = true,
            alarmHour = 18,
            alarmMinute = 0,
            createdAtMillis = createdYesterday,
        )

        // Initially scheduled at 10:00 for 18:00 today.
        var store = emptyList<PendingScheduledAlarm>()
        store = PendingAlarmStore.applyScheduleUpdate(
            store,
            initialOneShot.id,
            AlarmScheduler.buildPendingTaskAlarm(initialOneShot, day, at1000, zone),
        )
        store = PendingAlarmStore.applyScheduleUpdate(
            store,
            initialRepeating.id,
            AlarmScheduler.buildPendingTaskAlarm(initialRepeating, day, at1000, zone),
        )
        store = PendingAlarmStore.applyScheduleUpdate(
            store,
            -initialSpecialDay.id,
            AlarmScheduler.buildPendingSpecialDayAlarm(initialSpecialDay, day, at1000, zone),
        )
        store = PendingAlarmStore.applyScheduleUpdate(
            store,
            AlarmScheduler.habitAlarmTaskId(initialHabit.id),
            AlarmScheduler.buildPendingHabitAlarm(initialHabit, day, at1000, zone),
        )
        assertEquals(4, store.size)

        // At 15:00 user changes alarm time from 18:00 to 09:00 (already in the past today).
        val editedOneShot = initialOneShot.copy(alarmHour = 9, alarmMinute = 0)
        val editedRepeating = initialRepeating.copy(alarmHour = 9, alarmMinute = 0)
        val editedSpecialDay = initialSpecialDay.copy(remindHour = 9, remindMinute = 0)
        val editedHabit = initialHabit.copy(alarmHour = 9, alarmMinute = 0)

        store = PendingAlarmStore.applyScheduleUpdate(
            store,
            editedOneShot.id,
            AlarmScheduler.buildPendingTaskAlarm(editedOneShot, day, at1500, zone),
        )
        store = PendingAlarmStore.applyScheduleUpdate(
            store,
            editedRepeating.id,
            AlarmScheduler.buildPendingTaskAlarm(editedRepeating, day, at1500, zone),
        )
        store = PendingAlarmStore.applyScheduleUpdate(
            store,
            -editedSpecialDay.id,
            AlarmScheduler.buildPendingSpecialDayAlarm(editedSpecialDay, day, at1500, zone),
        )
        store = PendingAlarmStore.applyScheduleUpdate(
            store,
            AlarmScheduler.habitAlarmTaskId(editedHabit.id),
            AlarmScheduler.buildPendingHabitAlarm(editedHabit, day, at1500, zone),
        )

        // One-shot removed (no future occurrence), repeating/specialDay/habit moved to future trigger.
        assertEquals(3, store.size)
        assertTrue(store.all { it.triggerAtMillis > at1500 })

        // Device reboots at 16:00 -> ZERO false missed alarms.
        val plan = BootCompletedReceiver.planScheduledAlarmRecovery(
            persistedAlarms = store,
            nowMillis = bootAt1600,
            activeTasksById = mapOf(editedOneShot.id to editedOneShot, editedRepeating.id to editedRepeating),
            activeSpecialDaysById = mapOf(editedSpecialDay.id to editedSpecialDay),
            activeHabitsById = mapOf(editedHabit.id to editedHabit),
        )
        assertTrue(plan.missedAlarms.isEmpty())
        assertTrue(plan.taskIdsToRemove.isEmpty())
    }

    @Test
    fun missedAlarmRecovery_enablingPastAlarmLaterOnOldRecordDoesNotTriggerFalseMissedAlarm() {
        val day = LocalDate.of(2026, 12, 13)
        val createdFiveDaysAgo = ZonedDateTime.of(2026, 12, 8, 8, 0, 0, 0, zone).toInstant().toEpochMilli()
        val at1500 = ZonedDateTime.of(2026, 12, 13, 15, 0, 0, 0, zone).toInstant().toEpochMilli()
        val bootAt1600 = ZonedDateTime.of(2026, 12, 13, 16, 0, 0, 0, zone).toInstant().toEpochMilli()

        // Existing old records previously had alarms OFF -> store is empty for them.
        var store = emptyList<PendingScheduledAlarm>()

        // At 15:00 user enables 09:00 alarm on all of them (createdAtMillis is 5 days old).
        val oldOneShot = TaskItem(
            id = 61L,
            epochDay = day.toEpochDay(),
            title = "Old note turned alarm",
            itemType = PlanItemType.TASK,
            repeatRule = SpecialDayRepeat.NONE,
            alarmEnabled = true,
            alarmHour = 9,
            alarmMinute = 0,
            createdAtMillis = createdFiveDaysAgo,
        )
        val oldRepeating = TaskItem(
            id = 62L,
            epochDay = day.minusDays(5).toEpochDay(),
            title = "Old repeating task",
            itemType = PlanItemType.TASK,
            repeatRule = SpecialDayRepeat.DAILY,
            alarmEnabled = true,
            alarmHour = 9,
            alarmMinute = 0,
            createdAtMillis = createdFiveDaysAgo,
        )
        val oldSpecialDay = SpecialDay(
            id = 82L,
            epochDay = day.toEpochDay(),
            title = "Old special day",
            repeatRule = SpecialDayRepeat.NONE,
            remindMe = true,
            remindDaysBefore = 0,
            remindHour = 9,
            remindMinute = 0,
            createdAtMillis = createdFiveDaysAgo,
        )
        val oldHabit = HabitItem(
            id = 92L,
            title = "Old habit",
            startEpochDay = day.minusDays(5).toEpochDay(),
            repeatRule = SpecialDayRepeat.DAILY,
            alarmEnabled = true,
            alarmHour = 9,
            alarmMinute = 0,
            createdAtMillis = createdFiveDaysAgo,
        )

        store = PendingAlarmStore.applyScheduleUpdate(
            store,
            oldOneShot.id,
            AlarmScheduler.buildPendingTaskAlarm(oldOneShot, day, at1500, zone),
        )
        store = PendingAlarmStore.applyScheduleUpdate(
            store,
            oldRepeating.id,
            AlarmScheduler.buildPendingTaskAlarm(oldRepeating, day, at1500, zone),
        )
        store = PendingAlarmStore.applyScheduleUpdate(
            store,
            -oldSpecialDay.id,
            AlarmScheduler.buildPendingSpecialDayAlarm(oldSpecialDay, day, at1500, zone),
        )
        store = PendingAlarmStore.applyScheduleUpdate(
            store,
            AlarmScheduler.habitAlarmTaskId(oldHabit.id),
            AlarmScheduler.buildPendingHabitAlarm(oldHabit, day, at1500, zone),
        )

        // One-shot task & one-shot special day are in the past -> never persisted; repeating & habit point to tomorrow 09:00.
        assertEquals(2, store.size)
        assertTrue(store.all { it.epochDay == day.plusDays(1).toEpochDay() && it.triggerAtMillis > bootAt1600 })

        val plan = BootCompletedReceiver.planScheduledAlarmRecovery(
            persistedAlarms = store,
            nowMillis = bootAt1600,
            activeTasksById = mapOf(oldOneShot.id to oldOneShot, oldRepeating.id to oldRepeating),
            activeSpecialDaysById = mapOf(oldSpecialDay.id to oldSpecialDay),
            activeHabitsById = mapOf(oldHabit.id to oldHabit),
        )
        assertTrue(plan.missedAlarms.isEmpty())
        assertTrue(plan.taskIdsToRemove.isEmpty())
    }

    @Test
    fun missedAlarmRecovery_clearingAlarmHistoryAfterAlarmRangDoesNotTriggerFalseMissedAlarm() {
        val day = LocalDate.of(2026, 12, 13)
        val createdYesterday = ZonedDateTime.of(2026, 12, 12, 8, 0, 0, 0, zone).toInstant().toEpochMilli()
        val at0800 = ZonedDateTime.of(2026, 12, 13, 8, 0, 0, 0, zone).toInstant().toEpochMilli()
        val at0900 = ZonedDateTime.of(2026, 12, 13, 9, 0, 0, 0, zone).toInstant().toEpochMilli()
        val bootAt1400 = ZonedDateTime.of(2026, 12, 13, 14, 0, 0, 0, zone).toInstant().toEpochMilli()

        val oneShot = TaskItem(
            id = 71L,
            epochDay = day.toEpochDay(),
            title = "Dentist",
            itemType = PlanItemType.TASK,
            repeatRule = SpecialDayRepeat.NONE,
            alarmEnabled = true,
            alarmHour = 9,
            alarmMinute = 0,
            createdAtMillis = createdYesterday,
        )
        val repeating = TaskItem(
            id = 72L,
            epochDay = day.minusDays(1).toEpochDay(),
            title = "Standup",
            itemType = PlanItemType.TASK,
            repeatRule = SpecialDayRepeat.DAILY,
            alarmEnabled = true,
            alarmHour = 9,
            alarmMinute = 0,
            createdAtMillis = createdYesterday,
        )
        val specialDay = SpecialDay(
            id = 83L,
            epochDay = day.toEpochDay(),
            title = "Launch day",
            repeatRule = SpecialDayRepeat.YEARLY,
            remindMe = true,
            remindDaysBefore = 0,
            remindHour = 9,
            remindMinute = 0,
            createdAtMillis = createdYesterday,
        )
        val habit = HabitItem(
            id = 93L,
            title = "Stretch",
            startEpochDay = day.minusDays(1).toEpochDay(),
            repeatRule = SpecialDayRepeat.DAILY,
            alarmEnabled = true,
            alarmHour = 9,
            alarmMinute = 0,
            createdAtMillis = createdYesterday,
        )

        // 08:00: all 4 alarms scheduled for 09:00 today.
        var store = emptyList<PendingScheduledAlarm>()
        store = PendingAlarmStore.applyScheduleUpdate(
            store,
            oneShot.id,
            AlarmScheduler.buildPendingTaskAlarm(oneShot, day, at0800, zone),
        )
        store = PendingAlarmStore.applyScheduleUpdate(
            store,
            repeating.id,
            AlarmScheduler.buildPendingTaskAlarm(repeating, day, at0800, zone),
        )
        store = PendingAlarmStore.applyScheduleUpdate(
            store,
            -specialDay.id,
            AlarmScheduler.buildPendingSpecialDayAlarm(specialDay, day, at0800, zone),
        )
        store = PendingAlarmStore.applyScheduleUpdate(
            store,
            AlarmScheduler.habitAlarmTaskId(habit.id),
            AlarmScheduler.buildPendingHabitAlarm(habit, day, at0800, zone),
        )
        assertEquals(4, store.size)

        // 09:00: AlarmReceiver fires -> clears persisted entry for each triggered alarm, then reschedules next cycle.
        store = PendingAlarmStore.removeByTaskId(store, oneShot.id)
        store = PendingAlarmStore.removeByTaskId(store, repeating.id)
        store = PendingAlarmStore.removeByTaskId(store, -specialDay.id)
        store = PendingAlarmStore.removeByTaskId(store, AlarmScheduler.habitAlarmTaskId(habit.id))
        assertTrue(store.isEmpty())

        store = PendingAlarmStore.applyScheduleUpdate(
            store,
            repeating.id,
            AlarmScheduler.buildPendingTaskAlarm(repeating, day.plusDays(1), at0900, zone),
        )
        store = PendingAlarmStore.applyScheduleUpdate(
            store,
            -specialDay.id,
            AlarmScheduler.buildPendingSpecialDayAlarm(specialDay, day.plusDays(1), at0900, zone),
        )
        store = PendingAlarmStore.applyScheduleUpdate(
            store,
            AlarmScheduler.habitAlarmTaskId(habit.id),
            AlarmScheduler.buildPendingHabitAlarm(habit, day.plusDays(1), at0900, zone),
        )

        // 12:00: User clears entire notification/alarm history (history is now completely empty).
        // 14:00: Device reboots -> planScheduledAlarmRecovery does not rely on history and finds ZERO missed alarms.
        val planAfterClear = BootCompletedReceiver.planScheduledAlarmRecovery(
            persistedAlarms = store,
            nowMillis = bootAt1400,
            activeTasksById = mapOf(oneShot.id to oneShot, repeating.id to repeating),
            activeSpecialDaysById = mapOf(specialDay.id to specialDay),
            activeHabitsById = mapOf(habit.id to habit),
        )
        assertTrue(planAfterClear.missedAlarms.isEmpty())
        assertTrue(planAfterClear.taskIdsToRemove.isEmpty())
    }

    @Test
    fun missedAlarmRecovery_readsPersistedSnapshotBeforeReschedulingAndFiltersInactiveOrExpired() {
        val mon = LocalDate.of(2026, 6, 15) // Monday
        val thu = LocalDate.of(2026, 6, 18) // Thursday
        val sat = LocalDate.of(2026, 6, 20) // Saturday (Special day event date)
        val atThu0800 = ZonedDateTime.of(2026, 6, 18, 8, 0, 0, 0, zone).toInstant().toEpochMilli()
        val expectedThu0900 = ZonedDateTime.of(2026, 6, 18, 9, 0, 0, 0, zone).toInstant().toEpochMilli()
        val bootAtThu1100 = ZonedDateTime.of(2026, 6, 18, 11, 0, 0, 0, zone).toInstant().toEpochMilli()

        val missedOneShot = TaskItem(
            id = 101L,
            epochDay = thu.toEpochDay(),
            title = "Take meds",
            itemType = PlanItemType.TASK,
            repeatRule = SpecialDayRepeat.NONE,
            alarmEnabled = true,
            alarmHour = 9,
            alarmMinute = 0,
        )
        val missedRepeating = TaskItem(
            id = 102L,
            epochDay = mon.toEpochDay(),
            title = "Daily report",
            itemType = PlanItemType.TASK,
            repeatRule = SpecialDayRepeat.DAILY,
            alarmEnabled = true,
            alarmHour = 9,
            alarmMinute = 0,
        )
        val completedRepeating = TaskItem(
            id = 103L,
            epochDay = mon.toEpochDay(),
            title = "Done today",
            itemType = PlanItemType.TASK,
            repeatRule = SpecialDayRepeat.DAILY,
            alarmEnabled = true,
            alarmHour = 9,
            alarmMinute = 0,
        )
        val missedSpecialDay = SpecialDay(
            id = 201L,
            epochDay = sat.toEpochDay(),
            title = "Birthday",
            repeatRule = SpecialDayRepeat.YEARLY,
            remindMe = true,
            remindDaysBefore = 2,
            remindHour = 9,
            remindMinute = 0,
        )
        val missedHabit = HabitItem(
            id = 301L,
            title = "Meditate",
            startEpochDay = mon.toEpochDay(),
            repeatRule = SpecialDayRepeat.DAILY,
            alarmEnabled = true,
            alarmHour = 9,
            alarmMinute = 0,
        )
        val flexibleMetHabit = HabitItem(
            id = 302L,
            title = "Gym 3x",
            startEpochDay = mon.toEpochDay(),
            repeatRule = SpecialDayRepeat.DAILY,
            frequencyMode = HabitFrequencyMode.FLEXIBLE_WEEKLY,
            frequencyTargetCount = 3,
            alarmEnabled = true,
            alarmHour = 9,
            alarmMinute = 0,
        )

        // Schedule all alarms at Thu 08:00 for Thu 09:00 (+ one expired entry from 26h ago and one deleted task).
        var store = emptyList<PendingScheduledAlarm>()
        store = PendingAlarmStore.applyScheduleUpdate(store, missedOneShot.id, AlarmScheduler.buildPendingTaskAlarm(missedOneShot, thu, atThu0800, zone))
        store = PendingAlarmStore.applyScheduleUpdate(store, missedRepeating.id, AlarmScheduler.buildPendingTaskAlarm(missedRepeating, thu, atThu0800, zone))
        store = PendingAlarmStore.applyScheduleUpdate(store, completedRepeating.id, AlarmScheduler.buildPendingTaskAlarm(completedRepeating, thu, atThu0800, zone))
        store = PendingAlarmStore.applyScheduleUpdate(store, -missedSpecialDay.id, AlarmScheduler.buildPendingSpecialDayAlarm(missedSpecialDay, thu, atThu0800, zone))
        store = PendingAlarmStore.applyScheduleUpdate(store, AlarmScheduler.habitAlarmTaskId(missedHabit.id), AlarmScheduler.buildPendingHabitAlarm(missedHabit, thu, atThu0800, zone))
        store = PendingAlarmStore.applyScheduleUpdate(store, AlarmScheduler.habitAlarmTaskId(flexibleMetHabit.id), AlarmScheduler.buildPendingHabitAlarm(flexibleMetHabit, thu, atThu0800, zone))
        val expiredTaskId = 104L
        val deletedTaskId = 105L
        val expiredTask = missedOneShot.copy(id = expiredTaskId, epochDay = thu.minusDays(2).toEpochDay(), title = "Old task")
        store = PendingAlarmStore.upsert(
            store,
            PendingScheduledAlarm(
                taskId = expiredTaskId,
                title = expiredTask.title,
                epochDay = expiredTask.epochDay,
                triggerAtMillis = bootAtThu1100 - (AlarmScheduler.MISSED_ALARM_LOOKBACK_MS + 2L * 60L * 60L * 1000L),
            ),
        )
        store = PendingAlarmStore.upsert(
            store,
            PendingScheduledAlarm(
                taskId = deletedTaskId,
                title = "Deleted task",
                epochDay = thu.toEpochDay(),
                triggerAtMillis = expectedThu0900,
            ),
        )

        val threeDaysDone = setOf(mon.toEpochDay(), mon.plusDays(1).toEpochDay(), mon.plusDays(2).toEpochDay())
        val activeTasks = mapOf(
            missedOneShot.id to missedOneShot,
            missedRepeating.id to missedRepeating,
            completedRepeating.id to completedRepeating,
            expiredTask.id to expiredTask,
        )
        val completedByTask = mapOf(completedRepeating.id to setOf(thu.toEpochDay()))
        val activeSpecialDays = mapOf(missedSpecialDay.id to missedSpecialDay)
        val activeHabits = mapOf(missedHabit.id to missedHabit, flexibleMetHabit.id to flexibleMetHabit)
        val habitCompletions = mapOf(
            flexibleMetHabit.id to HabitAlarmCompletions(
                completedOrSkippedEpochDays = threeDaysDone,
                completedEpochDays = threeDaysDone,
            ),
        )

        // Boot 1 at Thu 11:00: read snapshot BEFORE rescheduling.
        val snapshotBeforeReschedule = store
        val plan1 = BootCompletedReceiver.planScheduledAlarmRecovery(
            persistedAlarms = snapshotBeforeReschedule,
            nowMillis = bootAtThu1100,
            activeTasksById = activeTasks,
            completedByTask = completedByTask,
            activeSpecialDaysById = activeSpecialDays,
            activeHabitsById = activeHabits,
            habitCompletionsById = habitCompletions,
            weekStartsOnMonday = true,
        )

        // Exactly the 4 genuinely missed alarms are reported (not completed, not flexible goal met, not expired, not deleted).
        assertEquals(
            setOf(
                missedOneShot.id,
                missedRepeating.id,
                -missedSpecialDay.id,
                AlarmScheduler.habitAlarmTaskId(missedHabit.id),
            ),
            plan1.missedAlarms.map { it.scheduled.taskId }.toSet(),
        )
        val specialDayMissed = plan1.missedAlarms.first { it.scheduled.taskId == -missedSpecialDay.id }
        assertEquals(2, specialDayMissed.scheduled.reminderOffset)
        assertEquals(sat.toEpochDay(), specialDayMissed.scheduled.epochDay)
        assertEquals(expectedThu0900, specialDayMissed.scheduled.triggerAtMillis)

        // All 8 stale/missed/inactive/expired entries are removed from PendingAlarmStore.
        assertEquals(
            setOf(
                missedOneShot.id,
                missedRepeating.id,
                completedRepeating.id,
                -missedSpecialDay.id,
                AlarmScheduler.habitAlarmTaskId(missedHabit.id),
                AlarmScheduler.habitAlarmTaskId(flexibleMetHabit.id),
                expiredTaskId,
                deletedTaskId,
            ),
            plan1.taskIdsToRemove,
        )

        // Apply removals, then reschedule future alarms (exactly as BootCompletedReceiver does).
        plan1.taskIdsToRemove.forEach { taskId ->
            store = PendingAlarmStore.removeByTaskId(store, taskId)
        }
        store = PendingAlarmStore.applyScheduleUpdate(store, missedOneShot.id, AlarmScheduler.buildPendingTaskAlarm(missedOneShot, thu, bootAtThu1100, zone))
        store = PendingAlarmStore.applyScheduleUpdate(store, missedRepeating.id, AlarmScheduler.buildPendingTaskAlarm(missedRepeating, thu, bootAtThu1100, zone))
        store = PendingAlarmStore.applyScheduleUpdate(store, -missedSpecialDay.id, AlarmScheduler.buildPendingSpecialDayAlarm(missedSpecialDay, thu, bootAtThu1100, zone))
        store = PendingAlarmStore.applyScheduleUpdate(store, AlarmScheduler.habitAlarmTaskId(missedHabit.id), AlarmScheduler.buildPendingHabitAlarm(missedHabit, thu, bootAtThu1100, zone))

        // Boot 2 at Thu 12:00 (even after clearing alarm history) reports ZERO duplicate missed alarms.
        val plan2 = BootCompletedReceiver.planScheduledAlarmRecovery(
            persistedAlarms = store,
            nowMillis = bootAtThu1100 + 60L * 60L * 1000L,
            activeTasksById = activeTasks,
            completedByTask = completedByTask,
            activeSpecialDaysById = activeSpecialDays,
            activeHabitsById = activeHabits,
            habitCompletionsById = habitCompletions,
            weekStartsOnMonday = true,
        )
        assertTrue(plan2.missedAlarms.isEmpty())
    }

    @Test
    fun pendingSnoozeStore_serializesUpsertsRemovesAndClassifiesRecovery() {
        val now = 1_750_000_000_000L
        val futureSnooze = PendingSnooze(
            taskId = 10L,
            title = "Morning pill",
            notes = "With water",
            epochDay = 20_500L,
            soundUri = null,
            triggerAtMillis = now + 300_000L,
        )
        val recentMissedSnooze = PendingSnooze(
            taskId = -5L,
            title = "Birthday",
            notes = "Today",
            epochDay = 20_500L,
            soundUri = null,
            triggerAtMillis = now - 600_000L,
        )
        val oldExpiredSnooze = PendingSnooze(
            taskId = AlarmScheduler.habitAlarmTaskId(3L),
            title = "Run",
            notes = "",
            epochDay = 20_498L,
            soundUri = null,
            triggerAtMillis = now - (AlarmScheduler.MISSED_ALARM_LOOKBACK_MS + 60_000L),
        )

        var list = PendingSnoozeStore.upsert(emptyList(), futureSnooze)
        list = PendingSnoozeStore.upsert(list, recentMissedSnooze)
        list = PendingSnoozeStore.upsert(list, futureSnooze.copy(triggerAtMillis = now + 600_000L))
        assertEquals(2, list.size)

        val encoded = PendingSnoozeStore.serialize(list)
        val decoded = PendingSnoozeStore.deserialize(encoded)
        assertEquals(list, decoded)
        assertEquals(emptyList<PendingSnooze>(), PendingSnoozeStore.deserialize("{corrupt"))

        val afterRemove = PendingSnoozeStore.removeByTaskId(decoded, 10L)
        assertEquals(listOf(recentMissedSnooze), afterRemove)

        assertEquals(SnoozeRecoveryAction.RESCHEDULE, PendingSnoozeStore.classifyForRecovery(futureSnooze, now))
        assertEquals(SnoozeRecoveryAction.MARK_MISSED, PendingSnoozeStore.classifyForRecovery(recentMissedSnooze, now))
        assertEquals(SnoozeRecoveryAction.DROP_EXPIRED, PendingSnoozeStore.classifyForRecovery(oldExpiredSnooze, now))
    }

    @Test
    fun alarmPlaybackQueue_queuesSimultaneousAlarmsInFifoOrderWithoutSilencingActive() {
        val queue = AlarmPlaybackQueue()
        val first = AlarmPlaybackItem(taskId = 1L, title = "Alarm A", notes = "", epochDay = 20_500L, soundUri = null, generation = 1L)
        val second = AlarmPlaybackItem(taskId = 2L, title = "Alarm B", notes = "", epochDay = 20_500L, soundUri = null, generation = 2L)
        val third = AlarmPlaybackItem(taskId = 3L, title = "Alarm C", notes = "", epochDay = 20_500L, soundUri = null, generation = 3L)
        val duplicateFirst = first.copy(generation = 4L)

        assertTrue(queue.enqueueOrActivate(first) is AlarmEnqueueResult.ActivateNow)
        assertEquals(first, queue.active)
        assertEquals(0, queue.queuedCount)

        val secondResult = queue.enqueueOrActivate(second)
        assertTrue(secondResult is AlarmEnqueueResult.Queued)
        assertEquals(1, (secondResult as AlarmEnqueueResult.Queued).queuedCount)
        assertEquals(first, queue.active)

        assertEquals(AlarmEnqueueResult.DuplicateIgnored, queue.enqueueOrActivate(duplicateFirst))
        assertEquals(1, queue.queuedCount)

        val thirdResult = queue.enqueueOrActivate(third)
        assertEquals(2, (thirdResult as AlarmEnqueueResult.Queued).queuedCount)

        // Dismiss/Snooze first -> second becomes active
        val (completed1, next1) = queue.completeActive()
        assertEquals(first, completed1)
        assertEquals(second, next1)
        assertEquals(second, queue.active)
        assertEquals(1, queue.queuedCount)

        // Complete second -> third becomes active
        val (completed2, next2) = queue.completeActive()
        assertEquals(second, completed2)
        assertEquals(third, next2)
        assertEquals(0, queue.queuedCount)

        // Complete third -> queue empty
        val (completed3, next3) = queue.completeActive()
        assertEquals(third, completed3)
        assertNull(next3)
        assertNull(queue.active)
    }

    @Test
    fun alarmPrivacy_redactsTitlesNotesAndSetsVisibilityPrivateWhenAppLockEnabled() {
        val lockedActive = AlarmPrivacy.resolveActiveDisplay(
            appLockEnabled = true,
            rawTitle = "Secret therapy appointment",
            rawNotes = "Doctor Smith room 402",
            fallbackAppName = "Mewori",
            defaultText = "Time for your scheduled task.",
            lockedTitle = "Mewori Alarm",
            lockedText = "Unlock Mewori to view alarm details.",
        )
        assertEquals("Mewori Alarm", lockedActive.title)
        assertEquals("Unlock Mewori to view alarm details.", lockedActive.text)
        assertEquals(NotificationCompat.VISIBILITY_PRIVATE, lockedActive.visibility)
        assertTrue(lockedActive.isRedacted)

        val unlockedActive = AlarmPrivacy.resolveActiveDisplay(
            appLockEnabled = false,
            rawTitle = "Secret therapy appointment",
            rawNotes = "Doctor Smith room 402",
            fallbackAppName = "Mewori",
            defaultText = "Time for your scheduled task.",
            lockedTitle = "Mewori Alarm",
            lockedText = "Unlock Mewori to view alarm details.",
        )
        assertEquals("Secret therapy appointment", unlockedActive.title)
        assertEquals("Doctor Smith room 402", unlockedActive.text)
        assertEquals(NotificationCompat.VISIBILITY_PUBLIC, unlockedActive.visibility)
        assertFalse(unlockedActive.isRedacted)

        val lockedMissed = AlarmPrivacy.resolveMissedDisplay(
            appLockEnabled = true,
            formattedMissedTitle = "Missed alarm: Secret therapy appointment",
            rawNotes = "Doctor Smith room 402",
            defaultMissedText = "This reminder went off while unattended.",
            lockedMissedTitle = "Missed alarm",
            lockedMissedText = "Unlock Mewori to view missed alarm details.",
        )
        assertEquals("Missed alarm", lockedMissed.title)
        assertEquals("Unlock Mewori to view missed alarm details.", lockedMissed.text)
        assertEquals(NotificationCompat.VISIBILITY_PRIVATE, lockedMissed.visibility)
        assertTrue(lockedMissed.isRedacted)
    }

    @Test
    fun alarmPlaybackQueue_removeMatchingDismissesActiveAndAdvancesOrDropsQueued() {
        val queue = AlarmPlaybackQueue()
        val a = AlarmPlaybackItem(taskId = 10L, title = "A", notes = "", epochDay = 20_500L, soundUri = null, generation = 1L)
        val b = AlarmPlaybackItem(taskId = 20L, title = "B", notes = "", epochDay = 20_500L, soundUri = null, generation = 2L)
        val c = AlarmPlaybackItem(taskId = 30L, title = "C", notes = "", epochDay = 20_501L, soundUri = null, generation = 3L)

        queue.enqueueOrActivate(a)
        queue.enqueueOrActivate(b)
        queue.enqueueOrActivate(c)

        // Removing queued item B leaves A active and C queued
        val removeQueued = queue.removeMatching(taskId = 20L, epochDay = 20_500L)
        assertNull(removeQueued.dismissedActive)
        assertNull(removeQueued.nextActive)
        assertEquals(listOf(b), removeQueued.removedQueued)
        assertEquals(a, queue.active)
        assertEquals(1, queue.queuedCount)

        // Wrong epochDay does not dismiss active item A
        val wrongDay = queue.removeMatching(taskId = 10L, epochDay = 20_501L)
        assertNull(wrongDay.dismissedActive)
        assertTrue(wrongDay.removedQueued.isEmpty())
        assertEquals(a, queue.active)

        // Matching active item A dismisses A and advances to C
        val removeActive = queue.removeMatching(taskId = 10L, epochDay = 20_500L)
        assertEquals(a, removeActive.dismissedActive)
        assertEquals(c, removeActive.nextActive)
        assertEquals(c, queue.active)
        assertEquals(0, queue.queuedCount)

        // Wildcard epochDay (null) dismisses C and empties queue
        val removeLast = queue.removeMatching(taskId = 30L, epochDay = null)
        assertEquals(c, removeLast.dismissedActive)
        assertNull(removeLast.nextActive)
        assertNull(queue.active)
    }

    @Test
    fun alarmReceiver_snoozeEligibilityBlocksCompletedDeletedDisabledAndArchivedItems() {
        val day = LocalDate.of(2027, 1, 2).toEpochDay()

        // Deleted / null task cannot be snoozed
        assertFalse(AlarmReceiver.isTaskSnoozeEligible(null, day))

        // Completed one-shot task cannot be snoozed
        val completedTask = TaskItem(
            id = 1L,
            epochDay = day,
            title = "Pay bill",
            isCompleted = true,
            alarmEnabled = true,
            alarmHour = 9,
            alarmMinute = 0,
            isCheckable = true,
        )
        assertFalse(AlarmReceiver.isTaskSnoozeEligible(completedTask, day))

        // Active one-shot task can be snoozed
        assertTrue(AlarmReceiver.isTaskSnoozeEligible(completedTask.copy(isCompleted = false), day))

        // Disabled alarm task cannot be snoozed
        assertFalse(AlarmReceiver.isTaskSnoozeEligible(completedTask.copy(isCompleted = false, alarmEnabled = false), day))

        // Repeating task: blocked if completed on that day, excluded, or past repeatEndEpochDay
        val repeatingTask = TaskItem(
            id = 2L,
            epochDay = day - 5,
            title = "Take meds",
            alarmEnabled = true,
            alarmHour = 8,
            alarmMinute = 0,
            repeatRule = SpecialDayRepeat.DAILY,
            isCheckable = true,
        )
        assertTrue(AlarmReceiver.isTaskSnoozeEligible(repeatingTask, day, completedEpochDays = emptySet()))
        assertFalse(AlarmReceiver.isTaskSnoozeEligible(repeatingTask, day, completedEpochDays = setOf(day)))
        assertFalse(
            AlarmReceiver.isTaskSnoozeEligible(
                repeatingTask.copy(excludedEpochDays = setOf(day)),
                day,
                completedEpochDays = emptySet(),
            ),
        )
        assertFalse(
            AlarmReceiver.isTaskSnoozeEligible(
                repeatingTask.copy(repeatEndEpochDay = day - 1),
                day,
                completedEpochDays = emptySet(),
            ),
        )

        // Special day: blocked when deleted or reminder disabled
        assertFalse(AlarmReceiver.isSpecialDaySnoozeEligible(null))
        assertFalse(
            AlarmReceiver.isSpecialDaySnoozeEligible(
                SpecialDay(id = 1L, epochDay = day, title = "Birthday", remindMe = false),
            ),
        )
        assertTrue(
            AlarmReceiver.isSpecialDaySnoozeEligible(
                SpecialDay(id = 1L, epochDay = day, title = "Birthday", remindMe = true),
            ),
        )

        // Habit: blocked when deleted, archived, completed/skipped today, or flexible weekly goal met
        val habit = HabitItem(
            id = 5L,
            title = "Workout",
            frequencyMode = HabitFrequencyMode.FLEXIBLE_WEEKLY,
            frequencyTargetCount = 2,
            alarmEnabled = true,
            alarmHour = 18,
            alarmMinute = 0,
        )
        val wednesday = LocalDate.of(2027, 1, 6).toEpochDay()
        val monday = LocalDate.of(2027, 1, 4).toEpochDay()
        val tuesday = LocalDate.of(2027, 1, 5).toEpochDay()
        assertFalse(AlarmReceiver.isHabitSnoozeEligible(null, wednesday, emptySet(), emptySet(), weekStartsOnMonday = true))
        assertFalse(AlarmReceiver.isHabitSnoozeEligible(habit.copy(isArchived = true), wednesday, emptySet(), emptySet(), weekStartsOnMonday = true))
        assertFalse(AlarmReceiver.isHabitSnoozeEligible(habit, wednesday, setOf(wednesday), setOf(wednesday), weekStartsOnMonday = true))
        assertFalse(AlarmReceiver.isHabitSnoozeEligible(habit, wednesday, setOf(monday, tuesday), setOf(monday, tuesday), weekStartsOnMonday = true))
        assertTrue(AlarmReceiver.isHabitSnoozeEligible(habit, wednesday, setOf(monday), setOf(monday), weekStartsOnMonday = true))
    }

    @Test
    fun bootCompletedReceiver_dropsExcludedAndEndedRepeatingTasksEvenWhenNonCheckable() {
        val day = LocalDate.of(2027, 1, 2)
        val epochDay = day.toEpochDay()
        val triggerAtMillis = ZonedDateTime.of(2027, 1, 2, 9, 0, 0, 0, zone).toInstant().toEpochMilli()
        val bootAtMillis = ZonedDateTime.of(2027, 1, 2, 11, 0, 0, 0, zone).toInstant().toEpochMilli()

        val excludedTask = TaskItem(
            id = 201L,
            epochDay = epochDay - 5,
            title = "Excluded checkable task",
            itemType = PlanItemType.TASK,
            repeatRule = SpecialDayRepeat.DAILY,
            excludedEpochDays = setOf(epochDay),
            alarmEnabled = true,
            alarmHour = 9,
            alarmMinute = 0,
            isCheckable = true,
        )
        val endedTask = TaskItem(
            id = 202L,
            epochDay = epochDay - 5,
            title = "Ended checkable task",
            itemType = PlanItemType.TASK,
            repeatRule = SpecialDayRepeat.DAILY,
            repeatEndEpochDay = epochDay - 1,
            alarmEnabled = true,
            alarmHour = 9,
            alarmMinute = 0,
            isCheckable = true,
        )
        val excludedReminder = TaskItem(
            id = 203L,
            epochDay = epochDay - 5,
            title = "Excluded non-checkable reminder",
            itemType = PlanItemType.REMINDER,
            repeatRule = SpecialDayRepeat.DAILY,
            excludedEpochDays = setOf(epochDay),
            alarmEnabled = true,
            alarmHour = 9,
            alarmMinute = 0,
            isCheckable = false,
        )
        val endedReminder = TaskItem(
            id = 204L,
            epochDay = epochDay - 5,
            title = "Ended non-checkable reminder",
            itemType = PlanItemType.REMINDER,
            repeatRule = SpecialDayRepeat.DAILY,
            repeatEndEpochDay = epochDay - 1,
            alarmEnabled = true,
            alarmHour = 9,
            alarmMinute = 0,
            isCheckable = false,
        )
        val activeReminder = TaskItem(
            id = 205L,
            epochDay = epochDay - 5,
            title = "Active non-checkable reminder",
            itemType = PlanItemType.REMINDER,
            repeatRule = SpecialDayRepeat.DAILY,
            alarmEnabled = true,
            alarmHour = 9,
            alarmMinute = 0,
            isCheckable = false,
        )

        val persisted = listOf(excludedTask, endedTask, excludedReminder, endedReminder, activeReminder).map { task ->
            PendingScheduledAlarm(
                taskId = task.id,
                title = task.title,
                notes = "",
                epochDay = epochDay,
                triggerAtMillis = triggerAtMillis,
                reminderOffset = 0,
            )
        }

        val plan = BootCompletedReceiver.planScheduledAlarmRecovery(
            persistedAlarms = persisted,
            nowMillis = bootAtMillis,
            activeTasksById = listOf(
                excludedTask,
                endedTask,
                excludedReminder,
                endedReminder,
                activeReminder,
            ).associateBy { it.id },
        )

        assertEquals(listOf(activeReminder.id), plan.missedAlarms.map { it.scheduled.taskId })
        assertEquals(
            setOf(excludedTask.id, endedTask.id, excludedReminder.id, endedReminder.id, activeReminder.id),
            plan.taskIdsToRemove,
        )
    }
}
