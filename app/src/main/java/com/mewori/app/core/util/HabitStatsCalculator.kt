package com.mewori.app.core.util

import com.mewori.app.domain.model.HabitFrequencyMode
import com.mewori.app.domain.model.HabitHistoryCell
import com.mewori.app.domain.model.HabitItem
import com.mewori.app.domain.model.HabitLog
import com.mewori.app.domain.model.HabitLogStatus
import com.mewori.app.domain.model.HabitMiniDay
import com.mewori.app.domain.model.HabitMonthlyPoint
import com.mewori.app.domain.model.HabitStats
import com.mewori.app.domain.model.HabitType
import com.mewori.app.domain.model.HabitWeekdayPoint
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

/**
 * Pure domain calculator for habit streaks, flexible period progress, 30-day metrics,
 * 7-day mini strips, 8-week heatmaps, 6-month trend bars, and weekday consistency bars.
 */
object HabitStatsCalculator {

    private const val MAX_LOOKBACK_DAYS = 730L
    private const val WEEKDAY_LOOKBACK_DAYS = 90L

    private fun isScheduledOnDate(habit: HabitItem, date: LocalDate): Boolean {
        if (date.isBefore(habit.startDate)) return false
        return if (habit.isFlexible) true else habit.recurrence.occursOn(date)
    }

    fun buildRecentSevenDays(
        habit: HabitItem,
        logsByEpochDay: Map<Long, HabitLog>,
        endDate: LocalDate = LocalDate.now(),
    ): List<HabitMiniDay> {
        return buildList(7) {
            for (offset in 6L downTo 0L) {
                val date = endDate.minusDays(offset)
                val epoch = date.toEpochDay()
                val log = logsByEpochDay[epoch]
                val scheduled = isScheduledOnDate(habit, date)
                val isDone = habit.isLogEffectivelyDone(log)
                val isOverLimit = habit.isLogOverLimit(log)
                val isPartial = !isDone && !isOverLimit &&
                    habit.habitType == HabitType.COUNTABLE &&
                    log != null &&
                    log.status != HabitLogStatus.SKIPPED &&
                    log.value > 0.0
                add(
                    HabitMiniDay(
                        epochDay = epoch,
                        status = log?.status ?: HabitLogStatus.NOT_DONE,
                        isDone = isDone,
                        isPartial = isPartial,
                        isOverLimit = isOverLimit,
                        isScheduled = scheduled,
                    ),
                )
            }
        }
    }

    fun calculateFlexiblePeriodProgress(
        habit: HabitItem,
        logsByEpochDay: Map<Long, HabitLog>,
        referenceDate: LocalDate = LocalDate.now(),
        weekStartsOnMonday: Boolean = true,
    ): Pair<Int, Int>? {
        return when (habit.frequencyMode) {
            HabitFrequencyMode.FIXED_SCHEDULE -> null
            HabitFrequencyMode.FLEXIBLE_WEEKLY -> {
                val firstDay = if (weekStartsOnMonday) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
                val weekStart = referenceDate.with(TemporalAdjusters.previousOrSame(firstDay))
                val weekEnd = weekStart.plusDays(6)
                val done = countDoneInRange(habit, logsByEpochDay, weekStart, weekEnd)
                done to habit.effectiveFrequencyTargetCount
            }
            HabitFrequencyMode.FLEXIBLE_MONTHLY -> {
                val ym = YearMonth.from(referenceDate)
                val done = countDoneInRange(habit, logsByEpochDay, ym.atDay(1), ym.atEndOfMonth())
                done to habit.effectiveFrequencyTargetCount
            }
        }
    }

    fun calculateCurrentStreak(
        habit: HabitItem,
        logsByEpochDay: Map<Long, HabitLog>,
        today: LocalDate = LocalDate.now(),
        weekStartsOnMonday: Boolean = true,
    ): Int {
        val start = habit.startDate
        if (today.isBefore(start)) return 0
        return when (habit.frequencyMode) {
            HabitFrequencyMode.FIXED_SCHEDULE -> calculateFixedCurrentStreak(habit, logsByEpochDay, today)
            HabitFrequencyMode.FLEXIBLE_WEEKLY -> calculateFlexibleWeeklyStreak(
                habit = habit,
                logsByEpochDay = logsByEpochDay,
                today = today,
                weekStartsOnMonday = weekStartsOnMonday,
            ).first
            HabitFrequencyMode.FLEXIBLE_MONTHLY -> calculateFlexibleMonthlyStreak(
                habit = habit,
                logsByEpochDay = logsByEpochDay,
                today = today,
            ).first
        }
    }

    private fun calculateFixedCurrentStreak(
        habit: HabitItem,
        logsByEpochDay: Map<Long, HabitLog>,
        today: LocalDate,
    ): Int {
        val lookbackStart = maxOf(habit.startDate, today.minusDays(MAX_LOOKBACK_DAYS))
        val scheduled = habit.recurrence.occurrencesInRange(lookbackStart, today)
        if (scheduled.isEmpty()) return 0

        var streak = 0
        for (index in scheduled.lastIndex downTo 0) {
            val date = scheduled[index]
            val log = logsByEpochDay[date.toEpochDay()]
            val isDone = habit.isLogEffectivelyDone(log)
            when {
                isDone -> streak++
                log?.status == HabitLogStatus.SKIPPED -> {
                    // Preserves streak without adding to it
                }
                date == today && (log == null || (log.status == HabitLogStatus.NOT_DONE && !habit.isLogOverLimit(log))) -> {
                    // Today is still in progress
                }
                else -> break
            }
        }
        return streak
    }

    private fun calculateFlexibleWeeklyStreak(
        habit: HabitItem,
        logsByEpochDay: Map<Long, HabitLog>,
        today: LocalDate,
        weekStartsOnMonday: Boolean,
    ): Pair<Int, Int> {
        val firstDay = if (weekStartsOnMonday) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
        val startWeek = maxOf(habit.startDate, today.minusDays(MAX_LOOKBACK_DAYS))
            .with(TemporalAdjusters.previousOrSame(firstDay))
        val currentWeek = today.with(TemporalAdjusters.previousOrSame(firstDay))
        val target = habit.effectiveFrequencyTargetCount

        val weeks = mutableListOf<LocalDate>()
        var cursor = startWeek
        while (!cursor.isAfter(currentWeek)) {
            weeks += cursor
            cursor = cursor.plusWeeks(1)
        }
        if (weeks.isEmpty()) return 0 to 0

        var best = 0
        var running = 0
        for (weekStart in weeks) {
            val done = countDoneInRange(habit, logsByEpochDay, weekStart, weekStart.plusDays(6))
            if (done >= target) {
                running++
                if (running > best) best = running
            } else if (weekStart != currentWeek) {
                running = 0
            }
        }

        var current = 0
        for (idx in weeks.lastIndex downTo 0) {
            val weekStart = weeks[idx]
            val done = countDoneInRange(habit, logsByEpochDay, weekStart, weekStart.plusDays(6))
            if (done >= target) {
                current++
            } else if (weekStart == currentWeek) {
                // Current week still in progress
            } else {
                break
            }
        }
        return current to maxOf(best, current)
    }

    private fun calculateFlexibleMonthlyStreak(
        habit: HabitItem,
        logsByEpochDay: Map<Long, HabitLog>,
        today: LocalDate,
    ): Pair<Int, Int> {
        val startYm = YearMonth.from(maxOf(habit.startDate, today.minusDays(MAX_LOOKBACK_DAYS)))
        val currentYm = YearMonth.from(today)
        val target = habit.effectiveFrequencyTargetCount

        val months = mutableListOf<YearMonth>()
        var cursor = startYm
        while (!cursor.isAfter(currentYm)) {
            months += cursor
            cursor = cursor.plusMonths(1)
        }
        if (months.isEmpty()) return 0 to 0

        var best = 0
        var running = 0
        for (ym in months) {
            val done = countDoneInRange(habit, logsByEpochDay, ym.atDay(1), ym.atEndOfMonth())
            if (done >= target) {
                running++
                if (running > best) best = running
            } else if (ym != currentYm) {
                running = 0
            }
        }

        var current = 0
        for (idx in months.lastIndex downTo 0) {
            val ym = months[idx]
            val done = countDoneInRange(habit, logsByEpochDay, ym.atDay(1), ym.atEndOfMonth())
            if (done >= target) {
                current++
            } else if (ym == currentYm) {
                // Current month still in progress
            } else {
                break
            }
        }
        return current to maxOf(best, current)
    }

    private fun countDoneInRange(
        habit: HabitItem,
        logsByEpochDay: Map<Long, HabitLog>,
        startDate: LocalDate,
        endDate: LocalDate,
    ): Int {
        var count = 0
        var cursor = startDate
        while (!cursor.isAfter(endDate)) {
            if (habit.isLogEffectivelyDone(logsByEpochDay[cursor.toEpochDay()])) {
                count++
            }
            cursor = cursor.plusDays(1)
        }
        return count
    }

    fun calculateStats(
        habit: HabitItem,
        logs: List<HabitLog>,
        today: LocalDate = LocalDate.now(),
        historyDays: Int = 56,
        weekStartsOnMonday: Boolean = true,
    ): HabitStats {
        val logsByDay = logs.associateBy { it.epochDay }
        val start = habit.startDate
        val clampedHistoryDays = historyDays.coerceIn(7, 365)

        val historyStart = today.minusDays(clampedHistoryDays.toLong() - 1L)
        val historyCells = buildList(clampedHistoryDays) {
            var cursor = historyStart
            while (!cursor.isAfter(today)) {
                val epoch = cursor.toEpochDay()
                val log = logsByDay[epoch]
                val scheduled = isScheduledOnDate(habit, cursor)
                add(
                    HabitHistoryCell(
                        epochDay = epoch,
                        isScheduled = scheduled,
                        status = log?.status ?: HabitLogStatus.NOT_DONE,
                        value = log?.value ?: 0.0,
                        customStateLabel = log?.customStateLabel,
                        note = log?.note.orEmpty(),
                        isDone = habit.isLogEffectivelyDone(log),
                        isOverLimit = habit.isLogOverLimit(log),
                    ),
                )
                cursor = cursor.plusDays(1)
            }
        }

        val (currentStreak, bestStreak) = when (habit.frequencyMode) {
            HabitFrequencyMode.FLEXIBLE_WEEKLY -> calculateFlexibleWeeklyStreak(
                habit = habit,
                logsByEpochDay = logsByDay,
                today = today,
                weekStartsOnMonday = weekStartsOnMonday,
            )
            HabitFrequencyMode.FLEXIBLE_MONTHLY -> calculateFlexibleMonthlyStreak(
                habit = habit,
                logsByEpochDay = logsByDay,
                today = today,
            )
            HabitFrequencyMode.FIXED_SCHEDULE -> {
                val cur = calculateFixedCurrentStreak(habit, logsByDay, today)
                val best = if (today.isBefore(start)) {
                    0
                } else {
                    val lookbackStart = maxOf(start, today.minusDays(MAX_LOOKBACK_DAYS))
                    val scheduledAll = habit.recurrence.occurrencesInRange(lookbackStart, today)
                    var maxRun = 0
                    var running = 0
                    for (date in scheduledAll) {
                        val log = logsByDay[date.toEpochDay()]
                        when {
                            habit.isLogEffectivelyDone(log) -> {
                                running++
                                if (running > maxRun) maxRun = running
                            }
                            log?.status == HabitLogStatus.SKIPPED -> {
                                // Preserves streak
                            }
                            else -> running = 0
                        }
                    }
                    maxOf(maxRun, cur)
                }
                cur to best
            }
        }

        val totalDoneCount = logs.count { habit.isLogEffectivelyDone(it) }
        val totalSkippedCount = logs.count { it.status == HabitLogStatus.SKIPPED }

        // Last 30 days metrics
        val windowStart = maxOf(start, today.minusDays(29L))
        val scheduled30d = if (today.isBefore(windowStart)) {
            emptyList()
        } else {
            habit.recurrence.occurrencesInRange(windowStart, today)
        }
        var done30d = 0
        var skipped30d = 0
        var valueSum30d = 0.0
        var countedValueDays30d = 0
        for (date in scheduled30d) {
            val log = logsByDay[date.toEpochDay()]
            if (habit.isLogEffectivelyDone(log)) done30d++
            if (log?.status == HabitLogStatus.SKIPPED) skipped30d++
            if (habit.habitType == HabitType.COUNTABLE && log != null && log.status != HabitLogStatus.SKIPPED) {
                valueSum30d += log.value.coerceAtLeast(0.0)
                if (log.value > 0.0 || habit.isLogEffectivelyDone(log)) countedValueDays30d++
            }
        }
        val effectiveDenominator = when (habit.frequencyMode) {
            HabitFrequencyMode.FIXED_SCHEDULE -> (scheduled30d.size - skipped30d).coerceAtLeast(0)
            HabitFrequencyMode.FLEXIBLE_WEEKLY -> {
                val activeDays = scheduled30d.size.coerceAtLeast(1)
                kotlin.math.ceil((activeDays / 7.0) * habit.effectiveFrequencyTargetCount).toInt().coerceAtLeast(1)
            }
            HabitFrequencyMode.FLEXIBLE_MONTHLY -> habit.effectiveFrequencyTargetCount
        }
        val rate30d = if (effectiveDenominator == 0) {
            0f
        } else {
            (done30d.toFloat() / effectiveDenominator.toFloat()).coerceIn(0f, 1f)
        }
        val avg30d = if (countedValueDays30d > 0) valueSum30d / countedValueDays30d else 0.0

        val monthlyPoints = computeMonthlyPoints(habit, logsByDay, today, monthsBack = 6)
        val weekdayPoints = computeWeekdayPoints(habit, logsByDay, today)

        return HabitStats(
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            totalDoneCount = totalDoneCount,
            totalSkippedCount = totalSkippedCount,
            scheduledCount30d = scheduled30d.size,
            doneCount30d = done30d,
            skippedCount30d = skipped30d,
            completionRate30d = rate30d,
            totalValue30d = valueSum30d,
            averageValue30d = avg30d,
            historyCells = historyCells,
            monthlyPoints = monthlyPoints,
            weekdayPoints = weekdayPoints,
            logsByEpochDay = logsByDay,
        )
    }

    private fun computeMonthlyPoints(
        habit: HabitItem,
        logsByDay: Map<Long, HabitLog>,
        today: LocalDate,
        monthsBack: Int,
    ): List<HabitMonthlyPoint> {
        val currentYm = YearMonth.from(today)
        val start = habit.startDate
        return buildList(monthsBack) {
            for (offset in (monthsBack - 1) downTo 0) {
                val ym = currentYm.minusMonths(offset.toLong())
                val rangeStart = maxOf(start, ym.atDay(1))
                val rangeEnd = minOf(today, ym.atEndOfMonth())
                if (rangeEnd.isBefore(rangeStart)) {
                    add(HabitMonthlyPoint(ym.year, ym.monthValue, 0f, 0, 0.0))
                    continue
                }
                val scheduled = habit.recurrence.occurrencesInRange(rangeStart, rangeEnd)
                var done = 0
                var skipped = 0
                var valueSum = 0.0
                for (date in scheduled) {
                    val log = logsByDay[date.toEpochDay()]
                    if (habit.isLogEffectivelyDone(log)) done++
                    if (log?.status == HabitLogStatus.SKIPPED) skipped++
                    if (habit.habitType == HabitType.COUNTABLE && log != null && log.status != HabitLogStatus.SKIPPED) {
                        valueSum += log.value.coerceAtLeast(0.0)
                    }
                }
                val denom = when (habit.frequencyMode) {
                    HabitFrequencyMode.FIXED_SCHEDULE -> (scheduled.size - skipped).coerceAtLeast(0)
                    HabitFrequencyMode.FLEXIBLE_WEEKLY -> {
                        val days = scheduled.size.coerceAtLeast(1)
                        kotlin.math.ceil((days / 7.0) * habit.effectiveFrequencyTargetCount).toInt().coerceAtLeast(1)
                    }
                    HabitFrequencyMode.FLEXIBLE_MONTHLY -> habit.effectiveFrequencyTargetCount
                }
                val rate = if (denom == 0) 0f else (done.toFloat() / denom.toFloat()).coerceIn(0f, 1f)
                add(
                    HabitMonthlyPoint(
                        year = ym.year,
                        month = ym.monthValue,
                        completionRate = rate,
                        doneCount = done,
                        totalValue = valueSum,
                    ),
                )
            }
        }
    }

    private fun computeWeekdayPoints(
        habit: HabitItem,
        logsByDay: Map<Long, HabitLog>,
        today: LocalDate,
    ): List<HabitWeekdayPoint> {
        val rangeStart = maxOf(habit.startDate, today.minusDays(WEEKDAY_LOOKBACK_DAYS - 1L))
        val scheduled = if (today.isBefore(rangeStart)) {
            emptyList()
        } else {
            habit.recurrence.occurrencesInRange(rangeStart, today)
        }
        val byWeekday = scheduled.groupBy { it.dayOfWeek }
        return DayOfWeek.entries.map { dow ->
            val dates = byWeekday[dow].orEmpty()
            var done = 0
            var skipped = 0
            for (d in dates) {
                val log = logsByDay[d.toEpochDay()]
                if (habit.isLogEffectivelyDone(log)) done++
                if (log?.status == HabitLogStatus.SKIPPED) skipped++
            }
            val denom = (dates.size - skipped).coerceAtLeast(0)
            val rate = if (denom == 0) 0f else (done.toFloat() / denom.toFloat()).coerceIn(0f, 1f)
            HabitWeekdayPoint(
                dayOfWeek = dow,
                completionRate = rate,
                doneCount = done,
                scheduledCount = denom,
            )
        }
    }
}
