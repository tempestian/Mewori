package com.mewori.app.core.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.mewori.app.MainActivity
import com.mewori.app.R
import com.mewori.app.core.util.AppLocaleManager
import com.mewori.app.core.util.ThemePrefsCache
import com.mewori.app.domain.model.HabitFrequencyMode
import com.mewori.app.domain.model.HabitItem
import com.mewori.app.domain.model.PlanItemType
import com.mewori.app.domain.model.SpecialDay
import com.mewori.app.domain.model.SpecialDayRepeat
import com.mewori.app.domain.model.TaskItem
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val alarmManager: AlarmManager?
        get() = context.getSystemService(AlarmManager::class.java)

    fun scheduleTaskAlarm(
        task: TaskItem,
        fromDate: LocalDate = LocalDate.now(),
        completedEpochDays: Set<Long> = emptySet(),
        cancelExistingSnooze: Boolean = false,
    ): Boolean {
        if (cancelExistingSnooze) {
            cancelByRequestCode(requestCodeForSnooze(task.id))
            PendingSnoozeStore.remove(context, task.id)
        }
        if (task.alarmHour == null || task.alarmMinute == null) {
            cancelTaskAlarm(task.id)
            return false
        }
        val nowMillis = System.currentTimeMillis()
        val zoneId = ZoneId.systemDefault()
        val pending = buildPendingTaskAlarm(
            task = task,
            fromDate = fromDate,
            nowMillis = nowMillis,
            zoneId = zoneId,
            completedEpochDays = completedEpochDays,
        ) ?: run {
            cancelByRequestCode(requestCodeForTask(task.id))
            PendingAlarmStore.remove(context, task.id)
            if (!task.isRepeating || cancelExistingSnooze) {
                cancelByRequestCode(requestCodeForSnooze(task.id))
                PendingSnoozeStore.remove(context, task.id)
            }
            return false
        }

        return scheduleExactClock(
            requestCode = requestCodeForTask(task.id),
            triggerAtMillis = pending.triggerAtMillis,
            taskId = pending.taskId,
            title = pending.title,
            notes = pending.notes,
            epochDay = pending.epochDay,
            soundUri = task.soundUri,
            useAlarmClock = shouldUseAlarmClock(
                isSnooze = false,
                isTaskAlarm = task.itemType == PlanItemType.TASK,
                reminderOffset = 0,
            ),
        )
    }

    fun scheduleNextRepeatingTaskAlarm(
        task: TaskItem,
        triggeredEpochDay: Long = LocalDate.now().toEpochDay(),
        completedEpochDays: Set<Long> = emptySet(),
    ): Boolean {
        if (!task.alarmEnabled || !task.isRepeating) return false
        val nextFrom = LocalDate.ofEpochDay(triggeredEpochDay).plusDays(1)
        return scheduleTaskAlarm(
            task = task,
            fromDate = nextFrom,
            completedEpochDays = completedEpochDays,
            cancelExistingSnooze = false,
        )
    }

    fun scheduleSnooze(
        taskId: Long,
        title: String,
        notes: String,
        epochDay: Long,
        soundUri: String?,
        delayMinutes: Int = AlarmExtras.DEFAULT_SNOOZE_MINUTES,
    ): Boolean {
        val triggerAtMillis = System.currentTimeMillis() + delayMinutes * 60_000L
        val scheduled = scheduleExactClock(
            requestCode = requestCodeForSnooze(taskId),
            triggerAtMillis = triggerAtMillis,
            taskId = taskId,
            title = title,
            notes = notes,
            epochDay = epochDay,
            soundUri = soundUri,
            isSnooze = true,
        )
        if (scheduled) {
            PendingSnoozeStore.save(
                context = context,
                snooze = PendingSnooze(
                    taskId = taskId,
                    title = title,
                    notes = notes,
                    epochDay = epochDay,
                    soundUri = soundUri,
                    triggerAtMillis = triggerAtMillis,
                ),
            )
        }
        return scheduled
    }

    fun reschedulePersistedSnooze(snooze: PendingSnooze): Boolean {
        return scheduleExactClock(
            requestCode = requestCodeForSnooze(snooze.taskId),
            triggerAtMillis = snooze.triggerAtMillis,
            taskId = snooze.taskId,
            title = snooze.title,
            notes = snooze.notes,
            epochDay = snooze.epochDay,
            soundUri = snooze.soundUri,
            isSnooze = true,
        )
    }

    fun clearPersistedSnooze(taskId: Long) {
        PendingSnoozeStore.remove(context, taskId)
    }

    fun clearPersistedScheduledAlarm(taskId: Long) {
        PendingAlarmStore.remove(context, taskId)
    }

    fun dismissActiveNotification(taskId: Long, epochDay: Long? = null) {
        AlarmPlaybackService.dismissActiveAlarmIfMatches(
            context = context,
            taskId = taskId,
            epochDay = epochDay,
        )
    }

    fun cancelSnoozeForOccurrence(taskId: Long, epochDay: Long) {
        val matchingSnooze = PendingSnoozeStore.getAll(context).any {
            it.taskId == taskId && (it.epochDay <= 0L || it.epochDay == epochDay)
        }
        if (matchingSnooze) {
            cancelByRequestCode(requestCodeForSnooze(taskId))
            PendingSnoozeStore.remove(context, taskId)
        }
    }

    fun cancelTaskAlarm(taskId: Long) {
        cancelByRequestCode(requestCodeForTask(taskId))
        PendingAlarmStore.remove(context, taskId)
        cancelByRequestCode(requestCodeForSnooze(taskId))
        PendingSnoozeStore.remove(context, taskId)
        dismissActiveNotification(taskId)
    }

    fun scheduleHabitAlarm(
        habit: HabitItem,
        fromDate: LocalDate = LocalDate.now(),
        completedOrSkippedEpochDays: Set<Long> = emptySet(),
        completedEpochDays: Set<Long> = completedOrSkippedEpochDays,
        weekStartsOnMonday: Boolean = ThemePrefsCache.readWeekStartsOnMonday(context),
        cancelExistingSnooze: Boolean = false,
    ): Boolean {
        val alarmTaskId = habitAlarmTaskId(habit.id)
        if (cancelExistingSnooze) {
            cancelByRequestCode(requestCodeForSnooze(alarmTaskId))
            PendingSnoozeStore.remove(context, alarmTaskId)
        }
        if (habit.alarmHour == null || habit.alarmMinute == null) {
            cancelHabitAlarm(habit.id)
            return false
        }
        val nowMillis = System.currentTimeMillis()
        val zoneId = ZoneId.systemDefault()
        val pending = buildPendingHabitAlarm(
            habit = habit,
            fromDate = fromDate,
            nowMillis = nowMillis,
            zoneId = zoneId,
            completedOrSkippedEpochDays = completedOrSkippedEpochDays,
            completedEpochDays = completedEpochDays,
            weekStartsOnMonday = weekStartsOnMonday,
        ) ?: run {
            cancelByRequestCode(requestCodeForHabit(habit.id))
            PendingAlarmStore.remove(context, alarmTaskId)
            if (cancelExistingSnooze) {
                cancelByRequestCode(requestCodeForSnooze(alarmTaskId))
                PendingSnoozeStore.remove(context, alarmTaskId)
            }
            return false
        }

        return scheduleExactClock(
            requestCode = requestCodeForHabit(habit.id),
            triggerAtMillis = pending.triggerAtMillis,
            taskId = pending.taskId,
            title = pending.title,
            notes = pending.notes,
            epochDay = pending.epochDay,
            soundUri = null,
            useAlarmClock = true,
        )
    }

    fun scheduleNextHabitAlarm(
        habit: HabitItem,
        triggeredEpochDay: Long = LocalDate.now().toEpochDay(),
        completedOrSkippedEpochDays: Set<Long> = emptySet(),
        completedEpochDays: Set<Long> = completedOrSkippedEpochDays,
        weekStartsOnMonday: Boolean = ThemePrefsCache.readWeekStartsOnMonday(context),
    ): Boolean {
        if (!habit.alarmEnabled || habit.isArchived) return false
        val nextFrom = LocalDate.ofEpochDay(triggeredEpochDay).plusDays(1)
        return scheduleHabitAlarm(
            habit = habit,
            fromDate = nextFrom,
            completedOrSkippedEpochDays = completedOrSkippedEpochDays,
            completedEpochDays = completedEpochDays,
            weekStartsOnMonday = weekStartsOnMonday,
            cancelExistingSnooze = false,
        )
    }

    fun cancelHabitAlarm(habitId: Long) {
        cancelByRequestCode(requestCodeForHabit(habitId))
        val alarmTaskId = habitAlarmTaskId(habitId)
        PendingAlarmStore.remove(context, alarmTaskId)
        cancelByRequestCode(requestCodeForSnooze(alarmTaskId))
        PendingSnoozeStore.remove(context, alarmTaskId)
        dismissActiveNotification(alarmTaskId)
    }

    fun scheduleSpecialDayReminders(
        specialDay: SpecialDay,
        fromDate: LocalDate = LocalDate.now(),
        cancelExistingSnooze: Boolean = true,
        skipTargetEpochDay: Long? = null,
        skipAtOrAboveOffset: Int? = null,
    ) {
        cancelSpecialDayReminders(specialDay.id, cancelSnooze = cancelExistingSnooze)
        if (!specialDay.remindMe) return

        val nowMillis = System.currentTimeMillis()
        val pending = buildPendingSpecialDayAlarm(
            specialDay = specialDay,
            fromDate = fromDate,
            nowMillis = nowMillis,
            skipTargetEpochDay = skipTargetEpochDay,
            skipAtOrAboveOffset = skipAtOrAboveOffset,
        ) ?: return
        val offset = pending.reminderOffset
        val countdownNote = buildSpecialDayCountdownNote(context, specialDay, offset)

        scheduleExactClock(
            requestCode = requestCodeForSpecialDay(specialDay.id, offset),
            triggerAtMillis = pending.triggerAtMillis,
            taskId = pending.taskId,
            title = pending.title,
            notes = countdownNote,
            epochDay = pending.epochDay,
            soundUri = null,
            reminderOffset = offset,
            useAlarmClock = shouldUseAlarmClock(
                isSnooze = false,
                isTaskAlarm = false,
                reminderOffset = offset,
            ),
        )
    }

    fun scheduleNextRepeatingSpecialDayReminder(
        specialDay: SpecialDay,
        triggeredEpochDay: Long = LocalDate.now().toEpochDay(),
    ) {
        if (!specialDay.remindMe || specialDay.repeatRule == SpecialDayRepeat.NONE) return
        val afterTriggered = LocalDate.ofEpochDay(triggeredEpochDay).plusDays(1)
        val today = LocalDate.now()
        val nextFrom = if (afterTriggered.isAfter(today)) afterTriggered else today
        scheduleSpecialDayReminders(
            specialDay = specialDay,
            fromDate = nextFrom,
            cancelExistingSnooze = false,
        )
    }

    fun cancelSpecialDayReminders(
        specialDayId: Long,
        cancelSnooze: Boolean = true,
    ) {
        for (offset in 0..MAX_SPECIAL_DAY_OFFSETS) {
            cancelByRequestCode(requestCodeForSpecialDay(specialDayId, offset))
        }
        PendingAlarmStore.remove(context, -specialDayId)
        if (cancelSnooze) {
            cancelByRequestCode(requestCodeForSnooze(-specialDayId))
            PendingSnoozeStore.remove(context, -specialDayId)
            dismissActiveNotification(-specialDayId)
        }
    }

    private fun cancelByRequestCode(requestCode: Int) {
        val manager = alarmManager ?: return
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmExtras.ACTION_ALARM_TRIGGER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pendingIntent != null) {
            manager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun scheduleExactClock(
        requestCode: Int,
        triggerAtMillis: Long,
        taskId: Long,
        title: String,
        notes: String,
        epochDay: Long,
        soundUri: String?,
        isSnooze: Boolean = false,
        reminderOffset: Int = 0,
        useAlarmClock: Boolean = true,
    ): Boolean {
        val manager = alarmManager ?: run {
            if (!isSnooze) {
                PendingAlarmStore.remove(context, taskId)
            }
            return false
        }

        val triggerIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmExtras.ACTION_ALARM_TRIGGER
            putExtra(AlarmExtras.EXTRA_TASK_ID, taskId)
            putExtra(AlarmExtras.EXTRA_TASK_TITLE, title)
            putExtra(AlarmExtras.EXTRA_TASK_NOTES, notes)
            putExtra(AlarmExtras.EXTRA_EPOCH_DAY, epochDay)
            putExtra(AlarmExtras.EXTRA_SOUND_URI, soundUri)
            putExtra(AlarmExtras.EXTRA_IS_SNOOZE, isSnooze)
            putExtra(AlarmExtras.EXTRA_REMINDER_OFFSET, reminderOffset)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            triggerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val canUseExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
        val scheduled = if (canUseExact) {
            if (useAlarmClock) {
                val showIntent = PendingIntent.getActivity(
                    context,
                    REQUEST_CODE_ALARM_CLOCK_SHOW,
                    Intent(context, MainActivity::class.java).apply {
                        action = ACTION_ALARM_CLOCK_SHOW
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                val clockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
                val exactOk = runCatching {
                    manager.setAlarmClock(clockInfo, pendingIntent)
                    true
                }.getOrDefault(false)
                if (exactOk) {
                    true
                } else {
                    runCatching {
                        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                        true
                    }.getOrDefault(false)
                }
            } else {
                val exactOk = runCatching {
                    manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                    true
                }.getOrDefault(false)
                if (exactOk) {
                    true
                } else {
                    runCatching {
                        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                        true
                    }.getOrDefault(false)
                }
            }
        } else {
            runCatching {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                true
            }.getOrDefault(false)
        }

        if (!isSnooze) {
            if (scheduled) {
                PendingAlarmStore.save(
                    context = context,
                    alarm = PendingScheduledAlarm(
                        taskId = taskId,
                        title = title,
                        notes = notes,
                        epochDay = epochDay,
                        triggerAtMillis = triggerAtMillis,
                        reminderOffset = reminderOffset,
                    ),
                )
            } else {
                PendingAlarmStore.remove(context, taskId)
            }
        }
        return scheduled
    }

    private fun requestCodeForTask(taskId: Long): Int {
        return (taskId % 1_000_000L).toInt()
    }

    private fun requestCodeForSpecialDay(specialDayId: Long, dayOffset: Int): Int {
        val base = 1_500_000
        return base + ((specialDayId % 10_000L).toInt() * 32) + dayOffset
    }

    private fun requestCodeForHabit(habitId: Long): Int {
        return REQUEST_CODE_HABIT_BASE + (habitId % 500_000L).toInt()
    }

    companion object {
        private const val REQUEST_CODE_ALARM_CLOCK_SHOW = 3_000_000
        private const val REQUEST_CODE_HABIT_BASE = 4_000_000
        internal const val HABIT_ALARM_ID_OFFSET = 1_000_000_000L

        internal fun habitAlarmTaskId(habitId: Long): Long = HABIT_ALARM_ID_OFFSET + habitId

        internal fun isHabitAlarmTaskId(taskId: Long): Boolean = taskId > HABIT_ALARM_ID_OFFSET

        internal fun extractHabitId(taskId: Long): Long = taskId - HABIT_ALARM_ID_OFFSET

        internal fun flexiblePeriodRange(
            frequencyMode: HabitFrequencyMode,
            date: LocalDate,
            weekStartsOnMonday: Boolean = true,
        ): Pair<LocalDate, LocalDate>? {
            return when (frequencyMode) {
                HabitFrequencyMode.FIXED_SCHEDULE -> null
                HabitFrequencyMode.FLEXIBLE_WEEKLY -> {
                    val firstDay = if (weekStartsOnMonday) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
                    val weekStart = date.with(TemporalAdjusters.previousOrSame(firstDay))
                    weekStart to weekStart.plusDays(6)
                }
                HabitFrequencyMode.FLEXIBLE_MONTHLY -> {
                    val ym = YearMonth.from(date)
                    ym.atDay(1) to ym.atEndOfMonth()
                }
            }
        }

        internal fun habitCompletionQueryStartDate(
            habit: HabitItem,
            fromDate: LocalDate,
            weekStartsOnMonday: Boolean = true,
        ): LocalDate {
            return flexiblePeriodRange(habit.frequencyMode, fromDate, weekStartsOnMonday)?.first ?: fromDate
        }

        internal fun isFlexibleHabitPeriodGoalMet(
            habit: HabitItem,
            date: LocalDate,
            completedEpochDays: Set<Long>,
            weekStartsOnMonday: Boolean = true,
        ): Boolean {
            val range = flexiblePeriodRange(habit.frequencyMode, date, weekStartsOnMonday) ?: return false
            val startEpoch = range.first.toEpochDay()
            val endEpoch = range.second.toEpochDay()
            val doneCount = completedEpochDays.count { it in startEpoch..endEpoch }
            return doneCount >= habit.effectiveFrequencyTargetCount
        }

        internal fun resolveNextHabitAlarmDate(
            habit: HabitItem,
            fromDate: LocalDate,
            nowMillis: Long,
            zoneId: ZoneId = ZoneId.systemDefault(),
            completedOrSkippedEpochDays: Set<Long> = emptySet(),
            completedEpochDays: Set<Long> = completedOrSkippedEpochDays,
            weekStartsOnMonday: Boolean = true,
        ): LocalDate? {
            if (!habit.alarmEnabled || habit.isArchived) return null
            val hour = habit.alarmHour ?: return null
            val minute = habit.alarmMinute ?: return null
            var targetDate = habit.nextOccurrenceOnOrAfter(fromDate) ?: return null
            var attempts = 0
            while (attempts < MAX_REPEATING_SKIP_OCCURRENCES) {
                val periodRange = flexiblePeriodRange(habit.frequencyMode, targetDate, weekStartsOnMonday)
                if (periodRange != null) {
                    val startEpoch = periodRange.first.toEpochDay()
                    val endEpoch = periodRange.second.toEpochDay()
                    val doneInPeriod = completedEpochDays.count { it in startEpoch..endEpoch }
                    if (doneInPeriod >= habit.effectiveFrequencyTargetCount) {
                        val nextPeriodStart = periodRange.second.plusDays(1)
                        targetDate = habit.nextOccurrenceOnOrAfter(nextPeriodStart) ?: return null
                        attempts++
                        continue
                    }
                }
                val triggerAtMillis = targetDate
                    .atTime(hour, minute)
                    .atZone(zoneId)
                    .toInstant()
                    .toEpochMilli()
                if (triggerAtMillis > nowMillis && !completedOrSkippedEpochDays.contains(targetDate.toEpochDay())) {
                    return targetDate
                }
                targetDate = habit.nextOccurrenceOnOrAfter(targetDate.plusDays(1)) ?: return null
                attempts++
            }
            return null
        }

        private const val ACTION_ALARM_CLOCK_SHOW = "com.tempestian.mewori.action.ALARM_CLOCK_SHOW"
        private const val MAX_SPECIAL_DAY_OFFSETS = 14
        private const val MAX_REPEATING_SKIP_OCCURRENCES = 366
        internal const val MISSED_ALARM_LOOKBACK_MS = 24L * 60L * 60L * 1000L

        internal fun buildSpecialDayCountdownNote(
            context: Context,
            specialDay: SpecialDay,
            offset: Int,
        ): String {
            val localizedContext = AppLocaleManager.wrapForWidgets(context)
            val displayCategory = specialDay.categoryLabel.ifBlank {
                localizedContext.getString(R.string.special_day_default_category)
            }
            return when (offset) {
                0 -> localizedContext.getString(
                    R.string.alarm_special_day_today,
                    specialDay.title,
                    displayCategory,
                )
                1 -> localizedContext.getString(
                    R.string.alarm_special_day_tomorrow,
                    specialDay.title,
                )
                else -> localizedContext.resources.getQuantityString(
                    R.plurals.alarm_special_day_days_left,
                    offset,
                    specialDay.title,
                    offset,
                )
            }
        }

        internal fun buildPendingTaskAlarm(
            task: TaskItem,
            fromDate: LocalDate,
            nowMillis: Long,
            zoneId: ZoneId = ZoneId.systemDefault(),
            completedEpochDays: Set<Long> = emptySet(),
        ): PendingScheduledAlarm? {
            val hour = task.alarmHour ?: return null
            val minute = task.alarmMinute ?: return null
            val targetDate = resolveNextTaskAlarmDate(
                task = task,
                fromDate = fromDate,
                nowMillis = nowMillis,
                zoneId = zoneId,
                completedEpochDays = completedEpochDays,
            ) ?: return null
            val triggerAtMillis = targetDate
                .atTime(hour, minute)
                .atZone(zoneId)
                .toInstant()
                .toEpochMilli()
            return PendingScheduledAlarm(
                taskId = task.id,
                title = task.title,
                notes = task.notes,
                epochDay = targetDate.toEpochDay(),
                triggerAtMillis = triggerAtMillis,
                reminderOffset = 0,
            )
        }

        internal fun buildPendingHabitAlarm(
            habit: HabitItem,
            fromDate: LocalDate,
            nowMillis: Long,
            zoneId: ZoneId = ZoneId.systemDefault(),
            completedOrSkippedEpochDays: Set<Long> = emptySet(),
            completedEpochDays: Set<Long> = completedOrSkippedEpochDays,
            weekStartsOnMonday: Boolean = true,
        ): PendingScheduledAlarm? {
            val hour = habit.alarmHour ?: return null
            val minute = habit.alarmMinute ?: return null
            val targetDate = resolveNextHabitAlarmDate(
                habit = habit,
                fromDate = fromDate,
                nowMillis = nowMillis,
                zoneId = zoneId,
                completedOrSkippedEpochDays = completedOrSkippedEpochDays,
                completedEpochDays = completedEpochDays,
                weekStartsOnMonday = weekStartsOnMonday,
            ) ?: return null
            val triggerAtMillis = targetDate
                .atTime(hour, minute)
                .atZone(zoneId)
                .toInstant()
                .toEpochMilli()
            return PendingScheduledAlarm(
                taskId = habitAlarmTaskId(habit.id),
                title = habit.title,
                notes = habit.notes,
                epochDay = targetDate.toEpochDay(),
                triggerAtMillis = triggerAtMillis,
                reminderOffset = 0,
            )
        }

        internal fun buildPendingSpecialDayAlarm(
            specialDay: SpecialDay,
            fromDate: LocalDate,
            nowMillis: Long,
            zoneId: ZoneId = ZoneId.systemDefault(),
            notes: String = "",
            skipTargetEpochDay: Long? = null,
            skipAtOrAboveOffset: Int? = null,
        ): PendingScheduledAlarm? {
            val next = resolveNextSpecialDayReminder(
                specialDay = specialDay,
                fromDate = fromDate,
                nowMillis = nowMillis,
                zoneId = zoneId,
                skipTargetEpochDay = skipTargetEpochDay,
                skipAtOrAboveOffset = skipAtOrAboveOffset,
            ) ?: return null
            return PendingScheduledAlarm(
                taskId = -specialDay.id,
                title = specialDay.title,
                notes = notes,
                epochDay = next.targetDate.toEpochDay(),
                triggerAtMillis = next.triggerAtMillis,
                reminderOffset = next.reminderOffset,
            )
        }

        internal fun resolveNextTaskAlarmDate(
            task: TaskItem,
            fromDate: LocalDate,
            nowMillis: Long,
            zoneId: ZoneId = ZoneId.systemDefault(),
            completedEpochDays: Set<Long> = emptySet(),
        ): LocalDate? {
            val hour = task.alarmHour ?: return null
            val minute = task.alarmMinute ?: return null
            if (!task.alarmEnabled || (!task.isRepeating && task.effectiveCheckable && task.isCompleted)) {
                return null
            }
            var targetDate = task.nextOccurrenceOnOrAfter(fromDate) ?: return null
            if (!task.isRepeating) {
                val triggerAtMillis = targetDate
                    .atTime(hour, minute)
                    .atZone(zoneId)
                    .toInstant()
                    .toEpochMilli()
                return if (triggerAtMillis > nowMillis) targetDate else null
            }
            var attempts = 0
            while (attempts < MAX_REPEATING_SKIP_OCCURRENCES) {
                val triggerAtMillis = targetDate
                    .atTime(hour, minute)
                    .atZone(zoneId)
                    .toInstant()
                    .toEpochMilli()
                val isCompletedOccurrence = task.effectiveCheckable &&
                    completedEpochDays.contains(targetDate.toEpochDay())
                if (triggerAtMillis > nowMillis && !isCompletedOccurrence) {
                    return targetDate
                }
                targetDate = task.nextOccurrenceOnOrAfter(targetDate.plusDays(1)) ?: return null
                attempts++
            }
            return null
        }

        internal fun shouldAdvanceSpecialDayCycle(
            reminderOffset: Int,
            targetEpochDay: Long,
            todayEpochDay: Long,
        ): Boolean {
            return (reminderOffset == 0 && todayEpochDay >= targetEpochDay) || todayEpochDay > targetEpochDay
        }

        internal fun requestCodeForSnooze(taskId: Long): Int {
            return when {
                isHabitAlarmTaskId(taskId) -> 2_500_000 + (extractHabitId(taskId) % 250_000L).toInt()
                taskId >= 0L -> 2_000_000 + (taskId % 250_000L).toInt()
                else -> 2_250_000 + (kotlin.math.abs(taskId) % 250_000L).toInt()
            }
        }

        internal fun notificationBucketOffset(taskId: Long): Int {
            return when {
                isHabitAlarmTaskId(taskId) -> 1_000 + (extractHabitId(taskId) % 500L).toInt()
                taskId < 0L -> 500 + (kotlin.math.abs(taskId) % 500L).toInt()
                else -> (taskId % 500L).toInt()
            }
        }

        internal data class NextSpecialDayReminder(
            val targetDate: LocalDate,
            val reminderOffset: Int,
            val triggerAtMillis: Long,
        )

        internal fun shouldUseAlarmClock(
            isSnooze: Boolean,
            isTaskAlarm: Boolean,
            reminderOffset: Int,
        ): Boolean {
            if (isSnooze) return true
            if (isTaskAlarm) return true
            return reminderOffset == 0
        }

        internal fun resolveNextSpecialDayReminder(
            specialDay: SpecialDay,
            fromDate: LocalDate,
            nowMillis: Long,
            zoneId: ZoneId = ZoneId.systemDefault(),
            skipTargetEpochDay: Long? = null,
            skipAtOrAboveOffset: Int? = null,
        ): NextSpecialDayReminder? {
            if (!specialDay.remindMe) return null
            val targetDate = resolveNextSpecialDayTargetDate(specialDay, fromDate, nowMillis, zoneId) ?: return null
            val daysBefore = specialDay.remindDaysBefore.coerceIn(0, MAX_SPECIAL_DAY_OFFSETS)
            val skipOffsetThreshold = if (skipTargetEpochDay != null && targetDate.toEpochDay() == skipTargetEpochDay) {
                skipAtOrAboveOffset
            } else {
                null
            }
            for (offset in daysBefore downTo 0) {
                if (skipOffsetThreshold != null && offset >= skipOffsetThreshold) continue
                val reminderDate = targetDate.minusDays(offset.toLong())
                val triggerMillis = reminderDate
                    .atTime(specialDay.remindHour, specialDay.remindMinute)
                    .atZone(zoneId)
                    .toInstant()
                    .toEpochMilli()
                if (triggerMillis > nowMillis) {
                    return NextSpecialDayReminder(
                        targetDate = targetDate,
                        reminderOffset = offset,
                        triggerAtMillis = triggerMillis,
                    )
                }
            }
            if (skipOffsetThreshold != null && specialDay.repeatRule != SpecialDayRepeat.NONE) {
                return resolveNextSpecialDayReminder(
                    specialDay = specialDay,
                    fromDate = targetDate.plusDays(1),
                    nowMillis = nowMillis,
                    zoneId = zoneId,
                )
            }
            return null
        }

        internal fun resolveNextSpecialDayTargetDate(
            specialDay: SpecialDay,
            fromDate: LocalDate,
            nowMillis: Long,
            zoneId: ZoneId = ZoneId.systemDefault(),
        ): LocalDate? {
            if (specialDay.repeatRule == SpecialDayRepeat.NONE) {
                return specialDay.nextStartOccurrenceOnOrAfter(fromDate)
            }
            var targetDate = specialDay.nextStartOccurrenceOnOrAfter(fromDate) ?: return null
            var attempts = 0
            while (attempts < MAX_REPEATING_SKIP_OCCURRENCES) {
                val occurrenceTriggerMillis = targetDate
                    .atTime(specialDay.remindHour, specialDay.remindMinute)
                    .atZone(zoneId)
                    .toInstant()
                    .toEpochMilli()
                if (occurrenceTriggerMillis > nowMillis) {
                    return targetDate
                }
                targetDate = specialDay.nextStartOccurrenceOnOrAfter(targetDate.plusDays(1)) ?: return null
                attempts++
            }
            return null
        }
    }
}
