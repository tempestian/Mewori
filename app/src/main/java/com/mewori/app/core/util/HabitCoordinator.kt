package com.mewori.app.core.util

import android.content.Context
import android.net.Uri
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
 * widget refresh, and Loop Habit Tracker imports across ViewModels.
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

    suspend fun importLoopHabits(uri: Uri): LoopHabitImportOutcome {
        val result = LoopHabitImporter.parseFromUri(appContext, uri)
        return result.fold(
            onSuccess = { payload ->
                if (payload.habitsWithLogs.isEmpty()) {
                    LoopHabitImportOutcome.Empty
                } else {
                    val importedHabits = habitRepository.importHabitsWithLogs(payload.habitsWithLogs)
                    val todayEpoch = LocalDate.now().toEpochDay()
                    habitRepository.getAllActiveAlarmHabits().forEach { h ->
                        val doneDays = habitRepository.getCompletedOrSkippedEpochDaysFrom(h.id, todayEpoch)
                        alarmScheduler.scheduleHabitAlarm(h, completedOrSkippedEpochDays = doneDays)
                    }
                    MeworiWidgetProvider.requestUpdate(appContext)
                    LoopHabitImportOutcome.Success(
                        importedHabits = importedHabits,
                        importedLogs = payload.totalLogCount,
                    )
                }
            },
            onFailure = { error ->
                if (error is IllegalStateException && error.message?.contains("size", ignoreCase = true) == true) {
                    LoopHabitImportOutcome.TooLarge
                } else {
                    LoopHabitImportOutcome.InvalidFormat
                }
            },
        )
    }

    private suspend fun rescheduleHabitAlarmIfNeeded(habitId: Long, epochDay: Long) {
        val todayEpoch = LocalDate.now().toEpochDay()
        if (epochDay < todayEpoch) return
        val habit = habitRepository.getHabitById(habitId) ?: return
        if (!habit.alarmEnabled || habit.isArchived) return
        val doneOrSkipped = habitRepository.getCompletedOrSkippedEpochDaysFrom(habitId, todayEpoch)
        alarmScheduler.scheduleHabitAlarm(
            habit = habit,
            completedOrSkippedEpochDays = doneOrSkipped,
            cancelExistingSnooze = epochDay == todayEpoch && doneOrSkipped.contains(todayEpoch),
        )
    }

    private suspend fun syncHabitAlarm(habit: HabitItem, cancelExistingSnooze: Boolean) {
        if (habit.alarmEnabled && !habit.isArchived) {
            val todayEpoch = LocalDate.now().toEpochDay()
            val doneOrSkipped = habitRepository.getCompletedOrSkippedEpochDaysFrom(habit.id, todayEpoch)
            alarmScheduler.scheduleHabitAlarm(
                habit = habit,
                completedOrSkippedEpochDays = doneOrSkipped,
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
