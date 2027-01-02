package com.mewori.app.feature.upcoming

import com.mewori.app.data.local.datastore.UpcomingSortMode
import java.time.LocalDate

enum class UpcomingPeriodGroup {
    TODAY,
    TOMORROW,
    THIS_WEEK,
    LATER,
}

data class UpcomingTimelineSection(
    val period: UpcomingPeriodGroup,
    val items: List<UpcomingTimelineItem>,
)

object UpcomingTimelineOrganizer {

    fun timeOfDayMinutes(item: UpcomingTimelineItem): Int? = when (item) {
        is UpcomingTimelineItem.PlannedTask -> {
            val task = item.task
            if (task.alarmEnabled && task.alarmHour != null && task.alarmMinute != null) {
                task.alarmHour * 60 + task.alarmMinute
            } else {
                null
            }
        }
        is UpcomingTimelineItem.PlannedHabit -> {
            val habit = item.entry.habit
            if (habit.alarmEnabled && habit.alarmHour != null && habit.alarmMinute != null) {
                habit.alarmHour * 60 + habit.alarmMinute
            } else {
                null
            }
        }
        is UpcomingTimelineItem.PlannedEvent -> {
            val event = item.specialDay
            if (event.remindMe) {
                event.remindHour * 60 + event.remindMinute
            } else {
                null
            }
        }
        is UpcomingTimelineItem.PredictedCycle -> null
    }

    fun isCompletedOrSkipped(item: UpcomingTimelineItem): Boolean = when (item) {
        is UpcomingTimelineItem.PlannedTask -> item.task.effectiveCheckable && item.task.isCompleted
        is UpcomingTimelineItem.PlannedHabit -> item.entry.isDone || item.entry.isSkipped
        is UpcomingTimelineItem.PlannedEvent -> false
        is UpcomingTimelineItem.PredictedCycle -> false
    }

    fun classifyPeriod(sortEpochDay: Long, today: LocalDate): UpcomingPeriodGroup {
        val diff = sortEpochDay - today.toEpochDay()
        return when {
            diff <= 0L -> UpcomingPeriodGroup.TODAY
            diff == 1L -> UpcomingPeriodGroup.TOMORROW
            diff in 2L..6L -> UpcomingPeriodGroup.THIS_WEEK
            else -> UpcomingPeriodGroup.LATER
        }
    }

    fun sortItems(
        items: List<UpcomingTimelineItem>,
        sortMode: UpcomingSortMode,
    ): List<UpcomingTimelineItem> {
        return when (sortMode) {
            UpcomingSortMode.CHRONOLOGICAL -> items.sortedWith(
                compareBy<UpcomingTimelineItem>(
                    { it.sortEpochDay },
                    { if (isCompletedOrSkipped(it)) 1 else 0 },
                    { if (timeOfDayMinutes(it) != null) 0 else 1 },
                    { timeOfDayMinutes(it) ?: Int.MAX_VALUE },
                    { sortOrderOf(it) },
                    { createdAtOf(it) },
                    { stableIdOf(it) },
                ),
            )
            UpcomingSortMode.CREATION_ORDER -> items.sortedWith(
                compareBy<UpcomingTimelineItem>(
                    { it.sortEpochDay },
                    {
                        when (it) {
                            is UpcomingTimelineItem.PlannedTask ->
                                if (it.task.effectiveCheckable && it.task.isCompleted) 2 else 0
                            is UpcomingTimelineItem.PlannedHabit ->
                                if (it.entry.isDone || it.entry.isSkipped) 2 else 0
                            is UpcomingTimelineItem.PlannedEvent -> 1
                            is UpcomingTimelineItem.PredictedCycle -> 1
                        }
                    },
                    { sortOrderOf(it) },
                    { createdAtOf(it) },
                    { stableIdOf(it) },
                ),
            )
        }
    }

    fun groupByPeriod(
        sortedItems: List<UpcomingTimelineItem>,
        today: LocalDate,
    ): List<UpcomingTimelineSection> {
        if (sortedItems.isEmpty()) return emptyList()
        val buckets = linkedMapOf<UpcomingPeriodGroup, MutableList<UpcomingTimelineItem>>()
        sortedItems.forEach { item ->
            val period = classifyPeriod(item.sortEpochDay, today)
            buckets.getOrPut(period) { mutableListOf() }.add(item)
        }
        return UpcomingPeriodGroup.entries.mapNotNull { period ->
            val periodItems = buckets[period]
            if (periodItems.isNullOrEmpty()) null else UpcomingTimelineSection(period, periodItems)
        }
    }

    private fun sortOrderOf(item: UpcomingTimelineItem): Int = when (item) {
        is UpcomingTimelineItem.PlannedTask -> item.task.sortOrder
        is UpcomingTimelineItem.PlannedHabit -> item.entry.habit.sortOrder
        is UpcomingTimelineItem.PlannedEvent -> 0
        is UpcomingTimelineItem.PredictedCycle -> 0
    }

    private fun createdAtOf(item: UpcomingTimelineItem): Long = when (item) {
        is UpcomingTimelineItem.PlannedTask -> item.task.createdAtMillis
        is UpcomingTimelineItem.PlannedHabit -> item.entry.habit.createdAtMillis
        is UpcomingTimelineItem.PlannedEvent -> item.specialDay.createdAtMillis
        is UpcomingTimelineItem.PredictedCycle -> 0L
    }

    private fun stableIdOf(item: UpcomingTimelineItem): Long = when (item) {
        is UpcomingTimelineItem.PlannedTask -> item.task.id
        is UpcomingTimelineItem.PlannedHabit -> item.entry.habit.id
        is UpcomingTimelineItem.PlannedEvent -> item.specialDay.id
        is UpcomingTimelineItem.PredictedCycle -> item.window.startEpochDay
    }
}
