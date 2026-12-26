package com.mewori.app.domain.model

import com.mewori.app.core.util.MeworiDateFormatter
import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.abs

enum class HabitType {
    YES_NO,
    COUNTABLE;

    companion object {
        fun fromName(raw: String?): HabitType {
            if (raw.isNullOrBlank()) return YES_NO
            return entries.firstOrNull { it.name == raw } ?: YES_NO
        }
    }
}

enum class HabitTargetType {
    AT_LEAST,
    AT_MOST;

    companion object {
        fun fromName(raw: String?): HabitTargetType {
            if (raw.isNullOrBlank()) return AT_LEAST
            return entries.firstOrNull { it.name == raw } ?: AT_LEAST
        }
    }
}

enum class HabitFrequencyMode {
    FIXED_SCHEDULE,
    FLEXIBLE_WEEKLY,
    FLEXIBLE_MONTHLY;

    companion object {
        fun fromName(raw: String?): HabitFrequencyMode {
            if (raw.isNullOrBlank()) return FIXED_SCHEDULE
            return entries.firstOrNull { it.name == raw } ?: FIXED_SCHEDULE
        }
    }
}

enum class HabitLogStatus {
    NOT_DONE,
    DONE,
    SKIPPED,
    CUSTOM;

    companion object {
        fun fromName(raw: String?): HabitLogStatus {
            if (raw.isNullOrBlank()) return NOT_DONE
            return entries.firstOrNull { it.name == raw } ?: NOT_DONE
        }
    }
}

@Serializable
data class HabitCustomState(
    val label: String,
    val countsAsDone: Boolean = false,
)

data class HabitItem(
    val id: Long = 0L,
    val title: String,
    val notes: String = "",
    val habitType: HabitType = HabitType.YES_NO,
    val targetType: HabitTargetType = HabitTargetType.AT_LEAST,
    val targetValue: Double = 1.0,
    val unit: String = "",
    val stepValue: Double = 1.0,
    val startEpochDay: Long = LocalDate.now().toEpochDay(),
    val repeatRule: SpecialDayRepeat = SpecialDayRepeat.DAILY,
    val repeatDaysMask: Int = 0,
    val frequencyMode: HabitFrequencyMode = HabitFrequencyMode.FIXED_SCHEDULE,
    val frequencyTargetCount: Int = 3,
    val colorArgb: Long? = null,
    val customStates: List<HabitCustomState> = emptyList(),
    val alarmEnabled: Boolean = false,
    val alarmHour: Int? = null,
    val alarmMinute: Int? = null,
    val sortOrder: Int = 0,
    val isArchived: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
) {
    val isFlexible: Boolean
        get() = frequencyMode != HabitFrequencyMode.FIXED_SCHEDULE

    val effectiveFrequencyTargetCount: Int
        get() = when (frequencyMode) {
            HabitFrequencyMode.FLEXIBLE_WEEKLY -> frequencyTargetCount.coerceIn(1, 7)
            HabitFrequencyMode.FLEXIBLE_MONTHLY -> frequencyTargetCount.coerceIn(1, 31)
            HabitFrequencyMode.FIXED_SCHEDULE -> 1
        }

    val effectiveRepeatRule: SpecialDayRepeat
        get() = when (frequencyMode) {
            HabitFrequencyMode.FLEXIBLE_WEEKLY -> SpecialDayRepeat.DAILY
            HabitFrequencyMode.FLEXIBLE_MONTHLY -> SpecialDayRepeat.DAILY
            HabitFrequencyMode.FIXED_SCHEDULE ->
                if (repeatRule == SpecialDayRepeat.NONE) SpecialDayRepeat.DAILY else repeatRule
        }

    val effectiveTargetValue: Double
        get() = if (habitType == HabitType.COUNTABLE) {
            targetValue.takeIf { it.isFinite() }?.coerceIn(0.01, MAX_COUNTABLE_VALUE) ?: 1.0
        } else {
            1.0
        }

    val effectiveStepValue: Double
        get() = if (habitType == HabitType.COUNTABLE) {
            stepValue.takeIf { it.isFinite() }?.coerceIn(0.01, MAX_COUNTABLE_VALUE) ?: 1.0
        } else {
            1.0
        }

    val startDate: LocalDate
        get() = LocalDate.ofEpochDay(startEpochDay)

    val recurrence: RecurrenceSchedule
        get() = RecurrenceSchedule(
            startEpochDay = startEpochDay,
            repeatRule = effectiveRepeatRule,
            repeatDaysMask = if (isFlexible) 0 else repeatDaysMask,
        )

    val selectedWeekdays: List<DayOfWeek>
        get() = if (isFlexible) emptyList() else recurrence.selectedWeekdays

    fun occursOn(date: LocalDate): Boolean {
        if (isArchived) return false
        return if (isFlexible) !date.isBefore(startDate) else recurrence.occursOn(date)
    }

    fun nextOccurrenceOnOrAfter(fromDate: LocalDate): LocalDate? {
        if (isArchived) return null
        return if (isFlexible) {
            if (fromDate.isBefore(startDate)) startDate else fromDate
        } else {
            recurrence.nextOccurrenceOnOrAfter(fromDate)
        }
    }

    fun occurrencesInRange(startDate: LocalDate, endDate: LocalDate): List<LocalDate> =
        if (isArchived) emptyList() else recurrence.occurrencesInRange(startDate, endDate)

    fun formattedAlarmTime(use24Hour: Boolean): String? {
        return if (alarmEnabled && alarmHour != null && alarmMinute != null) {
            MeworiDateFormatter.formatTime(alarmHour, alarmMinute, use24Hour)
        } else {
            null
        }
    }

    fun isLogOverLimit(log: HabitLog?): Boolean {
        if (log == null) return false
        if (habitType != HabitType.COUNTABLE || targetType != HabitTargetType.AT_MOST) return false
        if (log.status == HabitLogStatus.SKIPPED || log.status == HabitLogStatus.CUSTOM) return false
        return log.value > effectiveTargetValue + EPSILON
    }

    fun isLogEffectivelyDone(log: HabitLog?): Boolean {
        if (log == null) return false
        return when (log.status) {
            HabitLogStatus.DONE -> {
                if (habitType == HabitType.COUNTABLE) {
                    when (targetType) {
                        HabitTargetType.AT_LEAST -> log.value + EPSILON >= effectiveTargetValue
                        HabitTargetType.AT_MOST -> log.value <= effectiveTargetValue + EPSILON
                    }
                } else {
                    true
                }
            }
            HabitLogStatus.CUSTOM -> {
                val label = log.customStateLabel ?: return false
                customStates.firstOrNull { it.label.equals(label, ignoreCase = true) }?.countsAsDone == true
            }
            HabitLogStatus.SKIPPED,
            HabitLogStatus.NOT_DONE,
            -> false
        }
    }

    fun progressFraction(log: HabitLog?): Float {
        if (log == null) return 0f
        if (log.status == HabitLogStatus.SKIPPED) return 0f
        return when (habitType) {
            HabitType.YES_NO -> if (isLogEffectivelyDone(log)) 1f else 0f
            HabitType.COUNTABLE -> {
                if (log.status == HabitLogStatus.CUSTOM && isLogEffectivelyDone(log)) {
                    1f
                } else {
                    (log.value / effectiveTargetValue).toFloat().coerceIn(0f, 1f)
                }
            }
        }
    }

    companion object {
        private const val EPSILON = 1e-6
        const val MAX_COUNTABLE_VALUE = 1_000_000.0

        fun formatValue(value: Double): String {
            if (!value.isFinite()) return "0"
            val clamped = value.coerceIn(-MAX_COUNTABLE_VALUE, MAX_COUNTABLE_VALUE)
            val rounded = kotlin.math.round(clamped * 100.0) / 100.0
            return if (abs(rounded - rounded.toLong()) < EPSILON) {
                rounded.toLong().toString()
            } else {
                String.format(java.util.Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
            }
        }
    }
}

data class HabitLog(
    val habitId: Long,
    val epochDay: Long,
    val status: HabitLogStatus = HabitLogStatus.NOT_DONE,
    val value: Double = 0.0,
    val customStateLabel: String? = null,
    val note: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

data class HabitMiniDay(
    val epochDay: Long,
    val status: HabitLogStatus,
    val isDone: Boolean,
    val isPartial: Boolean,
    val isOverLimit: Boolean,
    val isScheduled: Boolean,
)

data class HabitDayEntry(
    val habit: HabitItem,
    val epochDay: Long,
    val log: HabitLog? = null,
    val currentStreak: Int = 0,
    val recentSevenDays: List<HabitMiniDay> = emptyList(),
    val periodDoneCount: Int = 0,
    val periodTargetCount: Int? = null,
) {
    val status: HabitLogStatus
        get() = log?.status ?: HabitLogStatus.NOT_DONE

    val currentValue: Double
        get() = log?.value ?: 0.0

    val customStateLabel: String?
        get() = log?.customStateLabel

    val note: String
        get() = log?.note.orEmpty()

    val isDone: Boolean
        get() = habit.isLogEffectivelyDone(log)

    val isOverLimit: Boolean
        get() = habit.isLogOverLimit(log)

    val isSkipped: Boolean
        get() = status == HabitLogStatus.SKIPPED

    val progressFraction: Float
        get() = habit.progressFraction(log)
}

data class HabitHistoryCell(
    val epochDay: Long,
    val isScheduled: Boolean,
    val status: HabitLogStatus,
    val value: Double,
    val customStateLabel: String?,
    val note: String = "",
    val isDone: Boolean,
    val isOverLimit: Boolean = false,
)

data class HabitMonthlyPoint(
    val year: Int,
    val month: Int,
    val completionRate: Float,
    val doneCount: Int,
    val totalValue: Double,
)

data class HabitWeekdayPoint(
    val dayOfWeek: DayOfWeek,
    val completionRate: Float,
    val doneCount: Int,
    val scheduledCount: Int,
)

data class HabitStats(
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val totalDoneCount: Int = 0,
    val totalSkippedCount: Int = 0,
    val scheduledCount30d: Int = 0,
    val doneCount30d: Int = 0,
    val skippedCount30d: Int = 0,
    val completionRate30d: Float = 0f,
    val totalValue30d: Double = 0.0,
    val averageValue30d: Double = 0.0,
    val historyCells: List<HabitHistoryCell> = emptyList(),
    val monthlyPoints: List<HabitMonthlyPoint> = emptyList(),
    val weekdayPoints: List<HabitWeekdayPoint> = emptyList(),
    val logsByEpochDay: Map<Long, HabitLog> = emptyMap(),
)
