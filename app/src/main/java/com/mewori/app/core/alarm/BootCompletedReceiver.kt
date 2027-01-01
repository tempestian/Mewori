package com.mewori.app.core.alarm

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.mewori.app.core.util.ThemePrefsCache
import com.mewori.app.domain.repository.AlarmHistoryRepository
import com.mewori.app.domain.repository.HabitRepository
import com.mewori.app.domain.repository.SpecialDayRepository
import com.mewori.app.domain.repository.TaskRepository
import com.mewori.app.feature.widget.MeworiWidgetRouter
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

@AndroidEntryPoint
class BootCompletedReceiver : BroadcastReceiver() {

    @Inject
    lateinit var taskRepository: TaskRepository

    @Inject
    lateinit var specialDayRepository: SpecialDayRepository

    @Inject
    lateinit var alarmScheduler: AlarmScheduler

    @Inject
    lateinit var alarmHistoryRepository: AlarmHistoryRepository

    @Inject
    lateinit var habitRepository: HabitRepository

    override fun onReceive(context: Context, intent: Intent) {
        if (!isSupportedAction(intent.action, Build.VERSION.SDK_INT)) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val nowMillis = System.currentTimeMillis()
                val zoneId = ZoneId.systemDefault()
                val today = LocalDate.now(zoneId)
                val lookbackStartDate = Instant.ofEpochMilli(nowMillis - AlarmScheduler.MISSED_ALARM_LOOKBACK_MS)
                    .atZone(zoneId)
                    .toLocalDate()
                val weekStartsOnMonday = ThemePrefsCache.readWeekStartsOnMonday(context)

                val completedByTask = taskRepository.getCompletedEpochDaysMapFrom(lookbackStartDate.toEpochDay())
                taskRepository.getAllActiveAlarmTasks().forEach { task ->
                    val completedDays = completedByTask[task.id].orEmpty()
                    val scheduled = alarmScheduler.scheduleTaskAlarm(
                        task = task,
                        fromDate = today,
                        completedEpochDays = completedDays,
                        cancelExistingSnooze = false,
                    )
                    if (!task.isRepeating && !scheduled) {
                        val missedAt = AlarmScheduler.resolveMissedOneShotTaskTriggerMillis(
                            task = task,
                            nowMillis = nowMillis,
                            zoneId = zoneId,
                        )
                        if (missedAt != null && !alarmHistoryRepository.hasRecordForTaskOnDay(task.id, task.epochDay)) {
                            alarmHistoryRepository.recordMissedAlarm(
                                taskId = task.id,
                                epochDay = task.epochDay,
                                title = task.title,
                                notes = task.notes,
                                triggeredAtMillis = missedAt,
                            )
                            AlarmNotificationChannels.postMissedAlarmNotification(
                                context = context,
                                taskId = task.id,
                                title = task.title,
                                notes = task.notes,
                            )
                        }
                    } else if (task.isRepeating) {
                        val missedRepeating = AlarmScheduler.resolveMissedRepeatingTaskTrigger(
                            task = task,
                            nowMillis = nowMillis,
                            zoneId = zoneId,
                            completedEpochDays = completedDays,
                        )
                        if (missedRepeating != null &&
                            !alarmHistoryRepository.hasRecordForTaskOnDay(task.id, missedRepeating.epochDay)
                        ) {
                            alarmHistoryRepository.recordMissedAlarm(
                                taskId = task.id,
                                epochDay = missedRepeating.epochDay,
                                title = task.title,
                                notes = task.notes,
                                triggeredAtMillis = missedRepeating.triggerAtMillis,
                            )
                            AlarmNotificationChannels.postMissedAlarmNotification(
                                context = context,
                                taskId = task.id,
                                title = task.title,
                                notes = task.notes,
                            )
                        }
                    }
                }

                specialDayRepository.getAllActiveReminders().forEach { specialDay ->
                    alarmScheduler.scheduleSpecialDayReminders(
                        specialDay = specialDay,
                        fromDate = today,
                        cancelExistingSnooze = false,
                    )
                    val missedSpecialDay = AlarmScheduler.resolveMissedSpecialDayReminder(
                        specialDay = specialDay,
                        nowMillis = nowMillis,
                        zoneId = zoneId,
                    )
                    if (missedSpecialDay != null) {
                        val specialTaskId = -specialDay.id
                        val alreadyRecorded = alarmHistoryRepository.hasRecordForTaskInWindow(
                            taskId = specialTaskId,
                            fromMillis = missedSpecialDay.triggerAtMillis - MISSED_RECORD_WINDOW_TOLERANCE_MS,
                            toMillis = nowMillis,
                        )
                        if (!alreadyRecorded) {
                            val note = AlarmScheduler.buildSpecialDayCountdownNote(
                                context = context,
                                specialDay = specialDay,
                                offset = missedSpecialDay.reminderOffset,
                            )
                            alarmHistoryRepository.recordMissedAlarm(
                                taskId = specialTaskId,
                                epochDay = missedSpecialDay.targetDate.toEpochDay(),
                                title = specialDay.title,
                                notes = note,
                                triggeredAtMillis = missedSpecialDay.triggerAtMillis,
                            )
                            AlarmNotificationChannels.postMissedAlarmNotification(
                                context = context,
                                taskId = specialTaskId,
                                title = specialDay.title,
                                notes = note,
                            )
                        }
                    }
                }

                habitRepository.getAllActiveAlarmHabits().forEach { habit ->
                    val periodStart = AlarmScheduler.habitCompletionQueryStartDate(
                        habit = habit,
                        fromDate = lookbackStartDate,
                        weekStartsOnMonday = weekStartsOnMonday,
                    )
                    val queryStartEpoch = minOf(lookbackStartDate, periodStart).toEpochDay()
                    val completions = habitRepository.getAlarmCompletionsFrom(habit.id, queryStartEpoch)
                    alarmScheduler.scheduleHabitAlarm(
                        habit = habit,
                        fromDate = today,
                        completedOrSkippedEpochDays = completions.completedOrSkippedEpochDays,
                        completedEpochDays = completions.completedEpochDays,
                        weekStartsOnMonday = weekStartsOnMonday,
                        cancelExistingSnooze = false,
                    )
                    val missedHabit = AlarmScheduler.resolveMissedHabitTrigger(
                        habit = habit,
                        nowMillis = nowMillis,
                        zoneId = zoneId,
                        completedOrSkippedEpochDays = completions.completedOrSkippedEpochDays,
                        completedEpochDays = completions.completedEpochDays,
                        weekStartsOnMonday = weekStartsOnMonday,
                    )
                    if (missedHabit != null) {
                        val habitTaskId = AlarmScheduler.habitAlarmTaskId(habit.id)
                        if (!alarmHistoryRepository.hasRecordForTaskOnDay(habitTaskId, missedHabit.epochDay)) {
                            alarmHistoryRepository.recordMissedAlarm(
                                taskId = habitTaskId,
                                epochDay = missedHabit.epochDay,
                                title = habit.title,
                                notes = habit.notes,
                                triggeredAtMillis = missedHabit.triggerAtMillis,
                            )
                            AlarmNotificationChannels.postMissedAlarmNotification(
                                context = context,
                                taskId = habitTaskId,
                                title = habit.title,
                                notes = habit.notes,
                            )
                        }
                    }
                }

                recoverPersistedSnoozes(
                    context = context,
                    nowMillis = nowMillis,
                    weekStartsOnMonday = weekStartsOnMonday,
                )

                withTimeoutOrNull(8_000L) {
                    MeworiWidgetRouter.updateAllNow(context)
                }
                MeworiWidgetRouter.scheduleMidnightRefreshNow(context)
            } catch (_: Throwable) {
                // Ignore recovery errors in boot receiver
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun recoverPersistedSnoozes(
        context: Context,
        nowMillis: Long,
        weekStartsOnMonday: Boolean,
    ) {
        val persistedSnoozes = PendingSnoozeStore.getAll(context)
        if (persistedSnoozes.isEmpty()) return

        for (snooze in persistedSnoozes) {
            if (!isSnoozeTargetStillActive(snooze, weekStartsOnMonday)) {
                PendingSnoozeStore.remove(context, snooze.taskId)
                continue
            }
            when (PendingSnoozeStore.classifyForRecovery(snooze, nowMillis)) {
                SnoozeRecoveryAction.RESCHEDULE -> {
                    alarmScheduler.reschedulePersistedSnooze(snooze)
                }
                SnoozeRecoveryAction.MARK_MISSED -> {
                    PendingSnoozeStore.remove(context, snooze.taskId)
                    alarmHistoryRepository.recordMissedAlarm(
                        taskId = snooze.taskId,
                        epochDay = snooze.epochDay,
                        title = snooze.title,
                        notes = snooze.notes,
                        triggeredAtMillis = snooze.triggerAtMillis,
                    )
                    AlarmNotificationChannels.postMissedAlarmNotification(
                        context = context,
                        taskId = snooze.taskId,
                        title = snooze.title,
                        notes = snooze.notes,
                    )
                }
                SnoozeRecoveryAction.DROP_EXPIRED -> {
                    PendingSnoozeStore.remove(context, snooze.taskId)
                }
            }
        }
    }

    private suspend fun isSnoozeTargetStillActive(
        snooze: PendingSnooze,
        weekStartsOnMonday: Boolean,
    ): Boolean {
        val taskId = snooze.taskId
        return when {
            AlarmScheduler.isHabitAlarmTaskId(taskId) -> {
                val habit = habitRepository.getHabitById(AlarmScheduler.extractHabitId(taskId))
                    ?: return false
                if (!habit.alarmEnabled || habit.isArchived) return false
                val targetDate = if (snooze.epochDay > 0L) LocalDate.ofEpochDay(snooze.epochDay) else LocalDate.now()
                val queryStart = AlarmScheduler.habitCompletionQueryStartDate(habit, targetDate, weekStartsOnMonday)
                val completions = habitRepository.getAlarmCompletionsFrom(habit.id, queryStart.toEpochDay())
                val doneOrSkippedDay = snooze.epochDay > 0L && completions.completedOrSkippedEpochDays.contains(snooze.epochDay)
                val goalMet = AlarmScheduler.isFlexibleHabitPeriodGoalMet(
                    habit = habit,
                    date = targetDate,
                    completedEpochDays = completions.completedEpochDays,
                    weekStartsOnMonday = weekStartsOnMonday,
                )
                !doneOrSkippedDay && !goalMet
            }
            taskId < 0L -> {
                val specialDay = specialDayRepository.getById(-taskId) ?: return false
                specialDay.remindMe
            }
            taskId > 0L -> {
                val task = taskRepository.getTaskById(taskId) ?: return false
                if (!task.alarmEnabled) return false
                if (!task.effectiveCheckable) return true
                if (!task.isRepeating) return !task.isCompleted
                val completedDays = if (snooze.epochDay > 0L) {
                    taskRepository.getCompletedEpochDaysFrom(task.id, snooze.epochDay)
                } else {
                    emptySet()
                }
                snooze.epochDay <= 0L || !completedDays.contains(snooze.epochDay)
            }
            else -> false
        }
    }

    companion object {
        private const val MISSED_RECORD_WINDOW_TOLERANCE_MS = 5L * 60L * 1000L
        internal const val ACTION_QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"
        internal const val ACTION_HTC_QUICKBOOT_POWERON = "com.htc.intent.action.QUICKBOOT_POWERON"

        private val VALID_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )

        internal fun isSupportedAction(action: String?, sdkInt: Int): Boolean {
            if (action == null) return false
            if (action in VALID_ACTIONS) return true
            return sdkInt >= Build.VERSION_CODES.S &&
                action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        }
    }
}
