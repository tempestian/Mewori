package com.mewori.app.domain.repository

import com.mewori.app.domain.model.HabitDayEntry
import com.mewori.app.domain.model.HabitItem
import com.mewori.app.domain.model.HabitLog
import com.mewori.app.domain.model.HabitLogStatus
import com.mewori.app.domain.model.HabitStats
import kotlinx.coroutines.flow.Flow

data class HabitAlarmCompletions(
    val completedOrSkippedEpochDays: Set<Long> = emptySet(),
    val completedEpochDays: Set<Long> = emptySet(),
)

interface HabitRepository {
    fun observeHabitsForDay(epochDay: Long): Flow<List<HabitDayEntry>>
    fun observeAllActiveHabitsWithTodayStatus(todayEpochDay: Long): Flow<List<HabitDayEntry>>
    fun observeAllHabits(includeArchived: Boolean = false): Flow<List<HabitItem>>
    fun observeHabitStats(habitId: Long, todayEpochDay: Long, historyDays: Int = 56): Flow<HabitStats>
    fun observeActiveHabitEpochDays(startEpochDay: Long, endEpochDay: Long): Flow<Set<Long>>
    suspend fun getHabitById(habitId: Long): HabitItem?
    suspend fun getAllActiveAlarmHabits(): List<HabitItem>
    suspend fun getLogsForHabit(habitId: Long): List<HabitLog>
    suspend fun getCompletedOrSkippedEpochDaysFrom(habitId: Long, fromEpochDay: Long): Set<Long>
    suspend fun getAlarmCompletionsFrom(habitId: Long, fromEpochDay: Long): HabitAlarmCompletions
    suspend fun saveHabit(habit: HabitItem): Long
    suspend fun setHabitArchived(habitId: Long, archived: Boolean)
    suspend fun updateHabitSortOrders(orderedHabitIds: List<Long>)
    suspend fun deleteHabit(habitId: Long)
    suspend fun toggleYesNoHabit(habitId: Long, epochDay: Long)
    suspend fun setHabitStatus(
        habitId: Long,
        epochDay: Long,
        status: HabitLogStatus,
        customStateLabel: String? = null,
    )
    suspend fun adjustCountableHabit(habitId: Long, epochDay: Long, delta: Double)
    suspend fun setCountableHabitValue(habitId: Long, epochDay: Long, value: Double)
    suspend fun setHabitDayNote(habitId: Long, epochDay: Long, note: String)
}
