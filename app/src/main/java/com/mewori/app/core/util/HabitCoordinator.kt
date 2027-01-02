package com.mewori.app.core.util

import android.content.Context
import com.mewori.app.core.alarm.AlarmScheduler
import com.mewori.app.domain.model.HabitFrequencyMode
import com.mewori.app.domain.model.HabitItem
import com.mewori.app.domain.model.HabitLogStatus
import com.mewori.app.domain.model.HabitTargetType
import com.mewori.app.domain.model.HabitType
import com.mewori.app.domain.model.SpecialDay
import com.mewori.app.domain.model.SpecialDayRepeat
import com.mewori.app.domain.repository.HabitRepository
import com.mewori.app.feature.habit.components.HabitEditorState
import com.mewori.app.feature.widget.MeworiWidgetProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

sealed interface HabitSaveValidation {
    data class Valid(
        val title: String,
        val notes: String,
        val targetValue: Double,
        val stepValue: Double,
        val repeatRule: SpecialDayRepeat,
        val repeatDaysMask: Int,
    ) : HabitSaveValidation

    data class Invalid(
        val titleError: Boolean = false,
        val targetError: Boolean = false,
    ) : HabitSaveValidation
}

/**
 * Shared coordinator for habit CRUD, logging, archiving, alarm synchronization,
 * and widget refresh across ViewModels.
 */
@Singleton
class HabitCoordinator @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val habitRepository: HabitRepository,
    private val alarmScheduler: AlarmScheduler,
) {
    suspend fun saveFromEditor(state: HabitEditorState): HabitSaveValidation {
        val validation = validateEditorState(state)
        if (validation !is HabitSaveValidation.Valid) return validation

        val existing = state.editingHabitId?.let { habitRepository.getHabitById(it) }
        val toSave = if (existing != null) {
            existing.copy(
                title = validation.title,
                notes = validation.notes,
                habitType = state.habitType,
                targetType = state.targetType,
                targetValue = validation.targetValue,
                unit = state.unit.trim(),
                stepValue = validation.stepValue,
                startEpochDay = state.startEpochDay,
                repeatRule = validation.repeatRule,
                repeatDaysMask = validation.repeatDaysMask,
                frequencyMode = state.frequencyMode,
                frequencyTargetCount = state.frequencyTargetCount,
                colorArgb = state.colorArgb,
                customStates = state.customStates,
                alarmEnabled = state.alarmEnabled,
                alarmHour = if (state.alarmEnabled) state.alarmHour else null,
                alarmMinute = if (state.alarmEnabled) state.alarmMinute else null,
            )
        } else {
            HabitItem(
                title = validation.title,
                notes = validation.notes,
                habitType = state.habitType,
                targetType = state.targetType,
                targetValue = validation.targetValue,
                unit = state.unit.trim(),
                stepValue = validation.stepValue,
                startEpochDay = state.startEpochDay,
                repeatRule = validation.repeatRule,
                repeatDaysMask = validation.repeatDaysMask,
                frequencyMode = state.frequencyMode,
                frequencyTargetCount = state.frequencyTargetCount,
                colorArgb = state.colorArgb,
                customStates = state.customStates,
                alarmEnabled = state.alarmEnabled,
                alarmHour = if (state.alarmEnabled) state.alarmHour else null,
                alarmMinute = if (state.alarmEnabled) state.alarmMinute else null,
            )
        }

        val savedId = habitRepository.saveHabit(toSave)
        val savedHabit = toSave.copy(id = if (toSave.id != 0L) toSave.id else savedId)
        syncHabitAlarm(savedHabit, cancelExistingSnooze = true)
        MeworiWidgetProvider.requestUpdate(appContext)
        return validation
    }

    suspend fun setArchived(habitId: Long, archived: Boolean) {
        habitRepository.setHabitArchived(habitId, archived)
        if (archived) {
            alarmScheduler.cancelHabitAlarm(habitId)
        } else {
            habitRepository.getHabitById(habitId)?.let { habit ->
                syncHabitAlarm(habit, cancelExistingSnooze = false)
            }
        }
        MeworiWidgetProvider.requestUpdate(appContext)
    }

    suspend fun deleteHabit(habitId: Long) {
        alarmScheduler.cancelHabitAlarm(habitId)
        habitRepository.deleteHabit(habitId)
        MeworiWidgetProvider.requestUpdate(appContext)
    }

    suspend fun toggleYesNo(habitId: Long, epochDay: Long) {
        habitRepository.toggleYesNoHabit(habitId, epochDay)
        rescheduleHabitAlarmIfNeeded(habitId, epochDay)
        MeworiWidgetProvider.requestUpdate(appContext)
    }

    suspend fun adjustCount(habitId: Long, epochDay: Long, delta: Double) {
        habitRepository.adjustCountableHabit(habitId, epochDay, delta)
        rescheduleHabitAlarmIfNeeded(habitId, epochDay)
        MeworiWidgetProvider.requestUpdate(appContext)
    }

    suspend fun setCount(habitId: Long, epochDay: Long, value: Double) {
        habitRepository.setCountableHabitValue(habitId, epochDay, value)
        rescheduleHabitAlarmIfNeeded(habitId, epochDay)
        MeworiWidgetProvider.requestUpdate(appContext)
    }

    suspend fun setStatus(
        habitId: Long,
        epochDay: Long,
        status: HabitLogStatus,
        customStateLabel: String?,
    ) {
        habitRepository.setHabitStatus(habitId, epochDay, status, customStateLabel)
        rescheduleHabitAlarmIfNeeded(habitId, epochDay)
        MeworiWidgetProvider.requestUpdate(appContext)
    }

    suspend fun setNote(habitId: Long, epochDay: Long, note: String) {
        habitRepository.setHabitDayNote(habitId, epochDay, note)
    }

    suspend fun reorderHabits(orderedIds: List<Long>) {
        habitRepository.updateHabitSortOrders(orderedIds)
        MeworiWidgetProvider.requestUpdate(appContext)
    }

    private suspend fun rescheduleHabitAlarmIfNeeded(habitId: Long, epochDay: Long) {
        val habit = habitRepository.getHabitById(habitId) ?: return
        val alarmTaskId = AlarmScheduler.habitAlarmTaskId(habitId)
        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        val weekStartsOnMonday = ThemePrefsCache.readWeekStartsOnMonday(appContext)
        val queryStart = AlarmScheduler.habitCompletionQueryStartDate(
            habit = habit,
            fromDate = today,
            weekStartsOnMonday = weekStartsOnMonday,
        )
        val queryStartEpoch = queryStart.toEpochDay()
        if (epochDay < queryStartEpoch) {
            if (epochDay >= todayEpoch - 1L) {
                val recentCompletions = habitRepository.getAlarmCompletionsFrom(habitId, epochDay)
                if (recentCompletions.completedOrSkippedEpochDays.contains(epochDay)) {
                    alarmScheduler.dismissActiveNotification(
                        taskId = alarmTaskId,
                        epochDay = epochDay,
                    )
                    alarmScheduler.cancelSnoozeForOccurrence(
                        taskId = alarmTaskId,
                        epochDay = epochDay,
                    )
                }
            }
            return
        }
        val completions = habitRepository.getAlarmCompletionsFrom(habitId, queryStartEpoch)
        if (epochDay <= todayEpoch && completions.completedOrSkippedEpochDays.contains(epochDay)) {
            alarmScheduler.dismissActiveNotification(
                taskId = alarmTaskId,
                epochDay = epochDay,
            )
            if (epochDay < todayEpoch) {
                alarmScheduler.cancelSnoozeForOccurrence(
                    taskId = alarmTaskId,
                    epochDay = epochDay,
                )
            }
        }
        if (!habit.alarmEnabled || habit.isArchived) return
        val periodGoalMet = AlarmScheduler.isFlexibleHabitPeriodGoalMet(
            habit = habit,
            date = today,
            completedEpochDays = completions.completedEpochDays,
            weekStartsOnMonday = weekStartsOnMonday,
        )
        val shouldDismissToday = (epochDay == todayEpoch && completions.completedOrSkippedEpochDays.contains(todayEpoch)) ||
            periodGoalMet
        if (shouldDismissToday) {
            alarmScheduler.dismissActiveNotification(
                taskId = alarmTaskId,
                epochDay = todayEpoch,
            )
        }
        alarmScheduler.scheduleHabitAlarm(
            habit = habit,
            fromDate = today,
            completedOrSkippedEpochDays = completions.completedOrSkippedEpochDays,
            completedEpochDays = completions.completedEpochDays,
            weekStartsOnMonday = weekStartsOnMonday,
            cancelExistingSnooze = shouldDismissToday,
        )
    }

    private suspend fun syncHabitAlarm(habit: HabitItem, cancelExistingSnooze: Boolean) {
        if (habit.alarmEnabled && !habit.isArchived) {
            val today = LocalDate.now()
            val weekStartsOnMonday = ThemePrefsCache.readWeekStartsOnMonday(appContext)
            val queryStart = AlarmScheduler.habitCompletionQueryStartDate(
                habit = habit,
                fromDate = today,
                weekStartsOnMonday = weekStartsOnMonday,
            )
            val completions = habitRepository.getAlarmCompletionsFrom(habit.id, queryStart.toEpochDay())
            alarmScheduler.scheduleHabitAlarm(
                habit = habit,
                fromDate = today,
                completedOrSkippedEpochDays = completions.completedOrSkippedEpochDays,
                completedEpochDays = completions.completedEpochDays,
                weekStartsOnMonday = weekStartsOnMonday,
                cancelExistingSnooze = cancelExistingSnooze,
            )
        } else {
            alarmScheduler.cancelHabitAlarm(habit.id)
        }
    }

    companion object {
        fun validateEditorState(state: HabitEditorState): HabitSaveValidation {
            val trimmedTitle = state.title.trim()
            val titleInvalid = trimmedTitle.isEmpty()
            val parsedTarget = if (state.habitType == HabitType.COUNTABLE) {
                state.targetText.toDoubleOrNull()?.takeIf {
                    it.isFinite() && it > 0.0 && it <= HabitItem.MAX_COUNTABLE_VALUE
                }
            } else {
                1.0
            }
            val targetInvalid = parsedTarget == null
            if (titleInvalid || targetInvalid) {
                return HabitSaveValidation.Invalid(
                    titleError = titleInvalid,
                    targetError = targetInvalid,
                )
            }
            val parsedStep = if (state.habitType == HabitType.COUNTABLE) {
                state.stepText.toDoubleOrNull()?.takeIf {
                    it.isFinite() && it > 0.0 && it <= HabitItem.MAX_COUNTABLE_VALUE
                } ?: 1.0
            } else {
                1.0
            }
            val effectiveRepeat = if (state.repeatRule == SpecialDayRepeat.NONE) {
                SpecialDayRepeat.DAILY
            } else {
                state.repeatRule
            }
            val effectiveMask = if (effectiveRepeat == SpecialDayRepeat.WEEKLY && state.repeatDaysMask == 0) {
                SpecialDay.bitFor(LocalDate.ofEpochDay(state.startEpochDay).dayOfWeek)
            } else {
                state.repeatDaysMask
            }
            return HabitSaveValidation.Valid(
                title = trimmedTitle,
                notes = state.notes.trim(),
                targetValue = parsedTarget,
                stepValue = parsedStep,
                repeatRule = effectiveRepeat,
                repeatDaysMask = effectiveMask,
            )
        }
    }
}
