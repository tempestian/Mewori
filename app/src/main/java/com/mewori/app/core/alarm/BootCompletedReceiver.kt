package com.mewori.app.core.alarm

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.mewori.app.core.util.ThemePrefsCache
import com.mewori.app.domain.model.HabitItem
import com.mewori.app.domain.model.SpecialDay
import com.mewori.app.domain.model.TaskItem
import com.mewori.app.domain.repository.AlarmHistoryRepository
import com.mewori.app.domain.repository.HabitAlarmCompletions
import com.mewori.app.domain.repository.HabitRepository
import com.mewori.app.domain.repository.SpecialDayRepository
import com.mewori.app.domain.repository.TaskRepository
import com.mewori.app.feature.widget.MeworiWidgetRouter
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
                recoveryMutex.withLock {
                    val nowMillis = System.currentTimeMillis()
                    val zoneId = ZoneId.systemDefault()
                    val today = LocalDate.now(zoneId)
                    val lookbackStartDate = Instant.ofEpochMilli(nowMillis - AlarmScheduler.MISSED_ALARM_LOOKBACK_MS)
                        .atZone(zoneId)
                        .toLocalDate()
                    val weekStartsOnMonday = ThemePrefsCache.readWeekStartsOnMonday(context)

                    // Read persisted scheduled alarms & snoozes BEFORE rescheduling overwrites them.
                    val previouslyScheduled = PendingAlarmStore.getAll(context)
                    val previouslySnoozed = PendingSnoozeStore.getAll(context)

                    val activeTasksById = taskRepository.getAllActiveAlarmTasks().associateBy { it.id }
                    val completedByTask = taskRepository.getCompletedEpochDaysMapFrom(lookbackStartDate.toEpochDay())
                    val activeSpecialDaysById = specialDayRepository.getAllActiveReminders().associateBy { it.id }
                    val activeHabitsById = habitRepository.getAllActiveAlarmHabits().associateBy { it.id }
                    val habitCompletionsById = activeHabitsById.values.associate { habit ->
                        val periodStart = AlarmScheduler.habitCompletionQueryStartDate(
                            habit = habit,
                            fromDate = lookbackStartDate,
                            weekStartsOnMonday = weekStartsOnMonday,
                        )
                        val queryStartEpoch = minOf(lookbackStartDate, periodStart).toEpochDay()
                        habit.id to habitRepository.getAlarmCompletionsFrom(habit.id, queryStartEpoch)
                    }

                    // 1. Process overdue/stale persisted alarms before rescheduling overwrites them.
                    val plan = planScheduledAlarmRecovery(
                        persistedAlarms = previouslyScheduled,
                        nowMillis = nowMillis,
                        activeTasksById = activeTasksById,
                        completedByTask = completedByTask,
                        activeSpecialDaysById = activeSpecialDaysById,
                        activeHabitsById = activeHabitsById,
                        habitCompletionsById = habitCompletionsById,
                        weekStartsOnMonday = weekStartsOnMonday,
                    )
                    plan.taskIdsToRemove.forEach { taskId ->
                        PendingAlarmStore.remove(context, taskId)
                    }
                    plan.missedAlarms.forEach { missed ->
                        val alreadyRecorded = alarmHistoryRepository.hasRecordForTaskInWindow(
                            taskId = missed.scheduled.taskId,
                            fromMillis = missed.scheduled.triggerAtMillis - MISSED_RECORD_WINDOW_TOLERANCE_MS,
                            toMillis = nowMillis,
                        )
                        if (!alreadyRecorded) {
                            val resolvedNotes = missed.specialDay?.let { specialDay ->
                                AlarmScheduler.buildSpecialDayCountdownNote(
                                    context = context,
                                    specialDay = specialDay,
                                    offset = missed.scheduled.reminderOffset,
                                )
                            } ?: missed.notes
                            alarmHistoryRepository.recordMissedAlarm(
                                taskId = missed.scheduled.taskId,
                                epochDay = missed.scheduled.epochDay,
                                title = missed.title,
                                notes = resolvedNotes,
                                triggeredAtMillis = missed.scheduled.triggerAtMillis,
                            )
                            AlarmNotificationChannels.postMissedAlarmNotification(
                                context = context,
                                taskId = missed.scheduled.taskId,
                                title = missed.title,
                                notes = resolvedNotes,
                            )
                        }
                    }

                    // 2. Reschedule all active future alarms (populating fresh expected trigger times in PendingAlarmStore).
                    activeTasksById.values.forEach { task ->
                        alarmScheduler.scheduleTaskAlarm(
                            task = task,
                            fromDate = today,
                            completedEpochDays = completedByTask[task.id].orEmpty(),
                            cancelExistingSnooze = false,
                        )
                    }
                    activeSpecialDaysById.values.forEach { specialDay ->
                        alarmScheduler.scheduleSpecialDayReminders(
                            specialDay = specialDay,
                            fromDate = today,
                            cancelExistingSnooze = false,
                        )
                    }
                    activeHabitsById.values.forEach { habit ->
                        val completions = habitCompletionsById[habit.id] ?: HabitAlarmCompletions()
                        alarmScheduler.scheduleHabitAlarm(
                            habit = habit,
                            fromDate = today,
                            completedOrSkippedEpochDays = completions.completedOrSkippedEpochDays,
                            completedEpochDays = completions.completedEpochDays,
                            weekStartsOnMonday = weekStartsOnMonday,
                            cancelExistingSnooze = false,
                        )
                    }

                    // 3. Recover persisted snoozes.
                    recoverPersistedSnoozes(
                        context = context,
                        persistedSnoozes = previouslySnoozed,
                        nowMillis = nowMillis,
                        activeTasksById = activeTasksById,
                        completedByTask = completedByTask,
                        activeSpecialDaysById = activeSpecialDaysById,
                        activeHabitsById = activeHabitsById,
                        habitCompletionsById = habitCompletionsById,
                        weekStartsOnMonday = weekStartsOnMonday,
                    )
                }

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
        persistedSnoozes: List<PendingSnooze>,
        nowMillis: Long,
        activeTasksById: Map<Long, TaskItem>,
        completedByTask: Map<Long, Set<Long>>,
        activeSpecialDaysById: Map<Long, SpecialDay>,
        activeHabitsById: Map<Long, HabitItem>,
        habitCompletionsById: Map<Long, HabitAlarmCompletions>,
        weekStartsOnMonday: Boolean,
    ) {
        if (persistedSnoozes.isEmpty()) return

        for (snooze in persistedSnoozes) {
            if (!isTargetStillActive(
                    taskId = snooze.taskId,
                    epochDay = snooze.epochDay,
                    activeTasksById = activeTasksById,
                    completedByTask = completedByTask,
                    activeSpecialDaysById = activeSpecialDaysById,
                    activeHabitsById = activeHabitsById,
                    habitCompletionsById = habitCompletionsById,
                    weekStartsOnMonday = weekStartsOnMonday,
                )
            ) {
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

    companion object {
        private val recoveryMutex = Mutex()
        private const val MISSED_RECORD_WINDOW_TOLERANCE_MS = 5L * 60L * 1000L
        internal const val ACTION_QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"
        internal const val ACTION_HTC_QUICKBOOT_POWERON = "com.htc.intent.action.QUICKBOOT_POWERON"

        internal data class VerifiedMissedScheduledAlarm(
            val scheduled: PendingScheduledAlarm,
            val title: String,
            val notes: String,
            val specialDay: SpecialDay? = null,
        )

        internal data class ScheduledAlarmRecoveryPlan(
            val missedAlarms: List<VerifiedMissedScheduledAlarm>,
            val taskIdsToRemove: Set<Long>,
        )

        internal fun planScheduledAlarmRecovery(
            persistedAlarms: List<PendingScheduledAlarm>,
            nowMillis: Long,
            activeTasksById: Map<Long, TaskItem>,
            completedByTask: Map<Long, Set<Long>> = emptyMap(),
            activeSpecialDaysById: Map<Long, SpecialDay> = emptyMap(),
            activeHabitsById: Map<Long, HabitItem> = emptyMap(),
            habitCompletionsById: Map<Long, HabitAlarmCompletions> = emptyMap(),
            weekStartsOnMonday: Boolean = true,
            maxLookbackMillis: Long = AlarmScheduler.MISSED_ALARM_LOOKBACK_MS,
        ): ScheduledAlarmRecoveryPlan {
            val missed = mutableListOf<VerifiedMissedScheduledAlarm>()
            val toRemove = LinkedHashSet<Long>()

            for (scheduled in persistedAlarms) {
                val targetStillActive = isTargetStillActive(
                    taskId = scheduled.taskId,
                    epochDay = scheduled.epochDay,
                    activeTasksById = activeTasksById,
                    completedByTask = completedByTask,
                    activeSpecialDaysById = activeSpecialDaysById,
                    activeHabitsById = activeHabitsById,
                    habitCompletionsById = habitCompletionsById,
                    weekStartsOnMonday = weekStartsOnMonday,
                )
                if (!targetStillActive) {
                    toRemove += scheduled.taskId
                    continue
                }
                when (PendingAlarmStore.classifyForRecovery(scheduled, nowMillis, maxLookbackMillis)) {
                    ScheduledAlarmRecoveryAction.KEEP_FUTURE -> Unit
                    ScheduledAlarmRecoveryAction.DROP_EXPIRED -> {
                        toRemove += scheduled.taskId
                    }
                    ScheduledAlarmRecoveryAction.CHECK_MISSED -> {
                        toRemove += scheduled.taskId
                        val details = resolveMissedDetails(
                            scheduled = scheduled,
                            activeTasksById = activeTasksById,
                            activeSpecialDaysById = activeSpecialDaysById,
                            activeHabitsById = activeHabitsById,
                        )
                        if (details != null) {
                            missed += details
                        }
                    }
                }
            }
            return ScheduledAlarmRecoveryPlan(
                missedAlarms = missed,
                taskIdsToRemove = toRemove,
            )
        }

        private fun resolveMissedDetails(
            scheduled: PendingScheduledAlarm,
            activeTasksById: Map<Long, TaskItem>,
            activeSpecialDaysById: Map<Long, SpecialDay>,
            activeHabitsById: Map<Long, HabitItem>,
        ): VerifiedMissedScheduledAlarm? {
            val taskId = scheduled.taskId
            return when {
                AlarmScheduler.isHabitAlarmTaskId(taskId) -> {
                    val habit = activeHabitsById[AlarmScheduler.extractHabitId(taskId)] ?: return null
                    VerifiedMissedScheduledAlarm(
                        scheduled = scheduled,
                        title = habit.title,
                        notes = habit.notes,
                    )
                }
                taskId < 0L -> {
                    val specialDay = activeSpecialDaysById[-taskId] ?: return null
                    VerifiedMissedScheduledAlarm(
                        scheduled = scheduled,
                        title = specialDay.title,
                        notes = scheduled.notes,
                        specialDay = specialDay,
                    )
                }
                taskId > 0L -> {
                    val task = activeTasksById[taskId] ?: return null
                    VerifiedMissedScheduledAlarm(
                        scheduled = scheduled,
                        title = task.title,
                        notes = task.notes,
                    )
                }
                else -> null
            }
        }

        private fun isTargetStillActive(
            taskId: Long,
            epochDay: Long,
            activeTasksById: Map<Long, TaskItem>,
            completedByTask: Map<Long, Set<Long>>,
            activeSpecialDaysById: Map<Long, SpecialDay>,
            activeHabitsById: Map<Long, HabitItem>,
            habitCompletionsById: Map<Long, HabitAlarmCompletions>,
            weekStartsOnMonday: Boolean,
        ): Boolean {
            return when {
                AlarmScheduler.isHabitAlarmTaskId(taskId) -> {
                    val habit = activeHabitsById[AlarmScheduler.extractHabitId(taskId)] ?: return false
                    if (!habit.alarmEnabled || habit.isArchived) return false
                    val completions = habitCompletionsById[habit.id] ?: HabitAlarmCompletions()
                    val doneOrSkippedDay = epochDay > 0L && completions.completedOrSkippedEpochDays.contains(epochDay)
                    val targetDate = if (epochDay > 0L) LocalDate.ofEpochDay(epochDay) else LocalDate.now()
                    val goalMet = AlarmScheduler.isFlexibleHabitPeriodGoalMet(
                        habit = habit,
                        date = targetDate,
                        completedEpochDays = completions.completedEpochDays,
                        weekStartsOnMonday = weekStartsOnMonday,
                    )
                    !doneOrSkippedDay && !goalMet
                }
                taskId < 0L -> {
                    val specialDay = activeSpecialDaysById[-taskId] ?: return false
                    specialDay.remindMe
                }
                taskId > 0L -> {
                    val task = activeTasksById[taskId] ?: return false
                    if (!task.alarmEnabled) return false
                    if (!task.effectiveCheckable) return true
                    if (!task.isRepeating) return !task.isCompleted
                    val completedDays = completedByTask[task.id].orEmpty()
                    epochDay <= 0L || !completedDays.contains(epochDay)
                }
                else -> false
            }
        }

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
