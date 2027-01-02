package com.mewori.app.feature.upcoming

import com.mewori.app.core.util.CyclePeriodWindow
import com.mewori.app.data.local.datastore.UpcomingSortMode
import com.mewori.app.domain.model.HabitDayEntry
import com.mewori.app.domain.model.HabitItem
import com.mewori.app.domain.model.HabitLog
import com.mewori.app.domain.model.HabitLogStatus
import com.mewori.app.domain.model.PlanItemType
import com.mewori.app.domain.model.SpecialDay
import com.mewori.app.domain.model.TaskItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class UpcomingTimelineOrganizerTest {

    private val today = LocalDate.of(2027, 1, 2)
    private val todayEpoch = today.toEpochDay()

    private fun task(
        id: Long,
        epochDay: Long,
        hour: Int? = null,
        minute: Int? = null,
        alarmEnabled: Boolean = hour != null,
        completed: Boolean = false,
        sortOrder: Int = 0,
        createdAt: Long = id * 1000L,
        type: PlanItemType = PlanItemType.REMINDER,
    ): UpcomingTimelineItem.PlannedTask = UpcomingTimelineItem.PlannedTask(
        task = TaskItem(
            id = id,
            epochDay = epochDay,
            title = "Task $id",
            isCompleted = completed,
            alarmEnabled = alarmEnabled,
            alarmHour = hour,
            alarmMinute = minute,
            sortOrder = sortOrder,
            itemType = type,
            isCheckable = type == PlanItemType.TASK,
            createdAtMillis = createdAt,
        ),
        sortEpochDay = epochDay,
    )

    private fun habit(
        id: Long,
        epochDay: Long,
        hour: Int? = null,
        minute: Int? = null,
        done: Boolean = false,
        sortOrder: Int = 0,
    ): UpcomingTimelineItem.PlannedHabit = UpcomingTimelineItem.PlannedHabit(
        entry = HabitDayEntry(
            habit = HabitItem(
                id = id,
                title = "Habit $id",
                alarmEnabled = hour != null,
                alarmHour = hour,
                alarmMinute = minute,
                sortOrder = sortOrder,
                createdAtMillis = id * 1000L,
            ),
            epochDay = epochDay,
            log = if (done) {
                HabitLog(habitId = id, epochDay = epochDay, status = HabitLogStatus.DONE, value = 1.0)
            } else {
                null
            },
        ),
        sortEpochDay = epochDay,
    )

    private fun event(
        id: Long,
        epochDay: Long,
        remindMe: Boolean,
        hour: Int = 9,
        minute: Int = 0,
    ): UpcomingTimelineItem.PlannedEvent = UpcomingTimelineItem.PlannedEvent(
        specialDay = SpecialDay(
            id = id,
            epochDay = epochDay,
            title = "Event $id",
            remindMe = remindMe,
            remindHour = hour,
            remindMinute = minute,
            createdAtMillis = id * 1000L,
        ),
        sortEpochDay = epochDay,
    )

    @Test
    fun chronologicalSort_ordersByDateThenTimeOfDayAcrossAllItemTypes() {
        val items = listOf(
            task(id = 1, epochDay = todayEpoch, hour = 15, minute = 0, sortOrder = 0),
            task(id = 2, epochDay = todayEpoch, hour = null, minute = null, sortOrder = 0, type = PlanItemType.TASK),
            task(id = 3, epochDay = todayEpoch, hour = 6, minute = 15, sortOrder = 5),
            habit(id = 4, epochDay = todayEpoch, hour = 7, minute = 30, sortOrder = 3),
            event(id = 5, epochDay = todayEpoch, remindMe = true, hour = 11, minute = 0),
            task(id = 6, epochDay = todayEpoch, hour = 6, minute = 0, sortOrder = 9),
            task(id = 7, epochDay = todayEpoch, hour = 6, minute = 30, completed = true, type = PlanItemType.TASK),
            task(id = 8, epochDay = todayEpoch + 1, hour = 8, minute = 0),
        )

        val sorted = UpcomingTimelineOrganizer.sortItems(items, UpcomingSortMode.CHRONOLOGICAL)
        val ids = sorted.map {
            when (it) {
                is UpcomingTimelineItem.PlannedTask -> "T${it.task.id}"
                is UpcomingTimelineItem.PlannedHabit -> "H${it.entry.habit.id}"
                is UpcomingTimelineItem.PlannedEvent -> "E${it.specialDay.id}"
                is UpcomingTimelineItem.PredictedCycle -> "C"
            }
        }

        // Today active timed (06:00, 06:15, 07:30, 11:00, 15:00) -> Today active untimed -> Today completed -> Tomorrow
        assertEquals(listOf("T6", "T3", "H4", "E5", "T1", "T2", "T7", "T8"), ids)
    }

    @Test
    fun creationOrderSort_preservesManualSortOrderInsteadOfTime() {
        val lateFirst = task(id = 1, epochDay = todayEpoch, hour = 18, minute = 0, sortOrder = 0)
        val earlySecond = task(id = 2, epochDay = todayEpoch, hour = 6, minute = 0, sortOrder = 1)

        val sorted = UpcomingTimelineOrganizer.sortItems(
            listOf(earlySecond, lateFirst),
            UpcomingSortMode.CREATION_ORDER,
        )
        assertEquals(listOf(1L, 2L), sorted.map { (it as UpcomingTimelineItem.PlannedTask).task.id })
    }

    @Test
    fun groupByPeriod_bucketsIntoTodayTomorrowThisWeekAndLaterAndSkipsEmpty() {
        val items = listOf(
            task(id = 1, epochDay = todayEpoch, hour = 8, minute = 0),
            task(id = 2, epochDay = todayEpoch + 1, hour = 9, minute = 0),
            task(id = 3, epochDay = todayEpoch + 2, hour = 10, minute = 0),
            task(id = 4, epochDay = todayEpoch + 6, hour = 12, minute = 0),
            UpcomingTimelineItem.PredictedCycle(
                window = CyclePeriodWindow(todayEpoch + 10, todayEpoch + 14, isPredicted = true),
                sortEpochDay = todayEpoch + 10,
            ),
        )
        val sorted = UpcomingTimelineOrganizer.sortItems(items, UpcomingSortMode.CHRONOLOGICAL)
        val sections = UpcomingTimelineOrganizer.groupByPeriod(sorted, today)

        assertEquals(
            listOf(
                UpcomingPeriodGroup.TODAY,
                UpcomingPeriodGroup.TOMORROW,
                UpcomingPeriodGroup.THIS_WEEK,
                UpcomingPeriodGroup.LATER,
            ),
            sections.map { it.period },
        )
        assertEquals(1, sections[0].items.size)
        assertEquals(1, sections[1].items.size)
        assertEquals(2, sections[2].items.size)
        assertEquals(1, sections[3].items.size)

        // Empty periods are omitted
        val onlyLater = UpcomingTimelineOrganizer.groupByPeriod(listOf(items.last()), today)
        assertEquals(listOf(UpcomingPeriodGroup.LATER), onlyLater.map { it.period })
    }

    @Test
    fun upcomingSortMode_fromNameDefaultsToChronological() {
        assertEquals(UpcomingSortMode.CHRONOLOGICAL, UpcomingSortMode.fromName(null))
        assertEquals(UpcomingSortMode.CHRONOLOGICAL, UpcomingSortMode.fromName("UNKNOWN"))
        assertEquals(UpcomingSortMode.CREATION_ORDER, UpcomingSortMode.fromName("CREATION_ORDER"))
    }

    @Test
    fun reorderHabitInBucket_respectsTimeBucketInChronologicalMode() {
        val h1 = habit(id = 1, epochDay = todayEpoch, hour = 8, minute = 0, sortOrder = 0)
        val h2 = habit(id = 2, epochDay = todayEpoch, hour = 9, minute = 0, sortOrder = 1)
        val h3 = habit(id = 3, epochDay = todayEpoch, hour = 9, minute = 0, sortOrder = 2)

        // In chronological mode, h2 (09:00) cannot swap above h1 (08:00), but can swap with h3 (09:00)
        assertNull(
            UpcomingEventsViewModel.reorderHabitInBucket(
                items = listOf(h1, h2, h3),
                habitId = 2L,
                moveUp = true,
                sortMode = UpcomingSortMode.CHRONOLOGICAL,
            ),
        )
        assertEquals(
            listOf(1L, 3L, 2L),
            UpcomingEventsViewModel.reorderHabitInBucket(
                items = listOf(h1, h2, h3),
                habitId = 2L,
                moveUp = false,
                sortMode = UpcomingSortMode.CHRONOLOGICAL,
            ),
        )

        // In creation/custom order, h2 can freely swap above h1
        assertEquals(
            listOf(2L, 1L, 3L),
            UpcomingEventsViewModel.reorderHabitInBucket(
                items = listOf(h1, h2, h3),
                habitId = 2L,
                moveUp = true,
                sortMode = UpcomingSortMode.CREATION_ORDER,
            ),
        )
    }
}
