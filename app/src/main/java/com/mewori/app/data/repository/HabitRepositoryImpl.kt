package com.mewori.app.data.repository

import androidx.room.withTransaction
import com.mewori.app.core.util.HabitStatsCalculator
import com.mewori.app.data.local.datastore.UserPreferencesDataStore
import com.mewori.app.data.local.db.MeworiDatabase
import com.mewori.app.data.local.db.dao.HabitDao
import com.mewori.app.data.local.db.dao.HabitLogDao
import com.mewori.app.data.local.db.entity.HabitEntity
import com.mewori.app.data.local.db.entity.HabitLogEntity
import com.mewori.app.domain.model.HabitCustomState
import com.mewori.app.domain.model.HabitDayEntry
import com.mewori.app.domain.model.HabitFrequencyMode
import com.mewori.app.domain.model.HabitItem
import com.mewori.app.domain.model.HabitLog
import com.mewori.app.domain.model.HabitLogStatus
import com.mewori.app.domain.model.HabitStats
import com.mewori.app.domain.model.HabitTargetType
import com.mewori.app.domain.model.HabitType
import com.mewori.app.domain.model.SpecialDayRepeat
import com.mewori.app.domain.repository.HabitRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HabitRepositoryImpl @Inject constructor(
    private val database: MeworiDatabase,
    private val habitDao: HabitDao,
    private val habitLogDao: HabitLogDao,
    private val userPreferencesDataStore: UserPreferencesDataStore,
) : HabitRepository {

    private val weekStartsOnMondayFlow: Flow<Boolean> = userPreferencesDataStore.preferencesFlow
        .map { it.weekStartsOnMonday }
        .distinctUntilChanged()

    override fun observeHabitsForDay(epochDay: Long): Flow<List<HabitDayEntry>> {
        val targetDate = LocalDate.ofEpochDay(epochDay)
        val lookbackStart = targetDate.minusDays(STREAK_LOOKBACK_DAYS).toEpochDay()
        val lookaheadEnd = targetDate.plusDays(31L).toEpochDay()
        return combine(
            habitDao.observeActive(),
            habitLogDao.observeForRange(lookbackStart, lookaheadEnd),
            weekStartsOnMondayFlow,
        ) { habitEntities, logEntities, weekStartsOnMonday ->
            val logsByHabit = logEntities.groupBy { it.habitId }
                .mapValues { (_, list) -> list.associate { it.epochDay to it.toDomain() } }
            habitEntities
                .map { it.toDomain() }
                .filter { it.occursOn(targetDate) }
                .map { habit ->
                    val habitLogs = logsByHabit[habit.id].orEmpty()
                    val dayLog = habitLogs[epochDay]
                    val streak = HabitStatsCalculator.calculateCurrentStreak(
                        habit = habit,
                        logsByEpochDay = habitLogs,
                        today = targetDate,
                        weekStartsOnMonday = weekStartsOnMonday,
                    )
                    val periodProgress = HabitStatsCalculator.calculateFlexiblePeriodProgress(
                        habit = habit,
                        logsByEpochDay = habitLogs,
                        referenceDate = targetDate,
                        weekStartsOnMonday = weekStartsOnMonday,
                    )
                    HabitDayEntry(
                        habit = habit,
                        epochDay = epochDay,
                        log = dayLog,
                        currentStreak = streak,
                        recentSevenDays = HabitStatsCalculator.buildRecentSevenDays(habit, habitLogs, targetDate),
                        periodDoneCount = periodProgress?.first ?: 0,
                        periodTargetCount = periodProgress?.second,
                    )
                }
                .sortedWith(
                    compareBy<HabitDayEntry>(
                        { if (it.isDone || it.isSkipped) 1 else 0 },
                        { it.habit.sortOrder },
                        { it.habit.createdAtMillis },
                    ),
                )
        }
    }

    override fun observeAllActiveHabitsWithTodayStatus(todayEpochDay: Long): Flow<List<HabitDayEntry>> {
        val today = LocalDate.ofEpochDay(todayEpochDay)
        val lookbackStart = today.minusDays(STREAK_LOOKBACK_DAYS).toEpochDay()
        val lookaheadEnd = today.plusDays(366L).toEpochDay()
        return combine(
            habitDao.observeActive(),
            habitLogDao.observeForRange(lookbackStart, lookaheadEnd),
            weekStartsOnMondayFlow,
        ) { habitEntities, logEntities, weekStartsOnMonday ->
            val logsByHabit = logEntities.groupBy { it.habitId }
                .mapValues { (_, list) -> list.associate { it.epochDay to it.toDomain() } }
            habitEntities
                .map { it.toDomain() }
                .map { habit ->
                    val habitLogs = logsByHabit[habit.id].orEmpty()
                    val nextDate = habit.nextOccurrenceOnOrAfter(today)
                    val displayEpoch = nextDate?.toEpochDay() ?: todayEpochDay
                    val dayLog = habitLogs[displayEpoch]
                    val streak = HabitStatsCalculator.calculateCurrentStreak(
                        habit = habit,
                        logsByEpochDay = habitLogs,
                        today = today,
                        weekStartsOnMonday = weekStartsOnMonday,
                    )
                    val periodProgress = HabitStatsCalculator.calculateFlexiblePeriodProgress(
                        habit = habit,
                        logsByEpochDay = habitLogs,
                        referenceDate = today,
                        weekStartsOnMonday = weekStartsOnMonday,
                    )
                    HabitDayEntry(
                        habit = habit,
                        epochDay = displayEpoch,
                        log = dayLog,
                        currentStreak = streak,
                        recentSevenDays = HabitStatsCalculator.buildRecentSevenDays(habit, habitLogs, today),
                        periodDoneCount = periodProgress?.first ?: 0,
                        periodTargetCount = periodProgress?.second,
                    )
                }
        }
    }

    override fun observeAllHabits(includeArchived: Boolean): Flow<List<HabitItem>> {
        val source = if (includeArchived) habitDao.observeAll() else habitDao.observeActive()
        return source.map { list -> list.map { it.toDomain() } }
    }

    override fun observeHabitStats(
        habitId: Long,
        todayEpochDay: Long,
        historyDays: Int,
    ): Flow<HabitStats> {
        val today = LocalDate.ofEpochDay(todayEpochDay)
        return combine(
            habitDao.observeAll(),
            habitLogDao.observeForHabit(habitId),
            weekStartsOnMondayFlow,
        ) { habits, logs, weekStartsOnMonday ->
            val habit = habits.firstOrNull { it.id == habitId }?.toDomain()
                ?: return@combine HabitStats()
            HabitStatsCalculator.calculateStats(
                habit = habit,
                logs = logs.map { it.toDomain() },
                today = today,
                historyDays = historyDays,
                weekStartsOnMonday = weekStartsOnMonday,
            )
        }
    }

    override fun observeActiveHabitEpochDays(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<Set<Long>> {
        val startDate = LocalDate.ofEpochDay(startEpochDay)
        val endDate = LocalDate.ofEpochDay(endEpochDay)
        return combine(
            habitDao.observeActive(),
            habitLogDao.observeForRange(startEpochDay, endEpochDay),
        ) { entities, logEntities ->
            val days = HashSet<Long>()
            val activeHabitsById = HashMap<Long, HabitItem>(entities.size)
            entities.forEach { entity ->
                val habit = entity.toDomain()
                activeHabitsById[habit.id] = habit
                if (!habit.isFlexible) {
                    habit.occurrencesInRange(startDate, endDate).forEach { date ->
                        days += date.toEpochDay()
                    }
                }
            }
            logEntities.forEach { logEntity ->
                val habit = activeHabitsById[logEntity.habitId] ?: return@forEach
                if (habit.isFlexible) {
                    val log = logEntity.toDomain()
                    if (habit.isLogEffectivelyDone(log) || log.value > 0.0 || log.note.isNotBlank()) {
                        days += log.epochDay
                    }
                }
            }
            days.toSet()
        }.distinctUntilChanged()
    }

    override suspend fun getHabitById(habitId: Long): HabitItem? {
        return habitDao.getById(habitId)?.toDomain()
    }

    override suspend fun getAllActiveAlarmHabits(): List<HabitItem> {
        return habitDao.getAllActiveAlarmHabits().map { it.toDomain() }
    }

    override suspend fun getLogsForHabit(habitId: Long): List<HabitLog> {
        return habitLogDao.getForHabit(habitId).map { it.toDomain() }
    }

    override suspend fun getCompletedOrSkippedEpochDaysFrom(
        habitId: Long,
        fromEpochDay: Long,
    ): Set<Long> {
        val habit = habitDao.getById(habitId)?.toDomain() ?: return emptySet()
        return habitLogDao.getForHabit(habitId)
            .asSequence()
            .filter { it.epochDay >= fromEpochDay }
            .map { it.toDomain() }
            .filter { habit.isLogEffectivelyDone(it) || it.status == HabitLogStatus.SKIPPED }
            .map { it.epochDay }
            .toSet()
    }

    override suspend fun saveHabit(habit: HabitItem): Long {
        return database.withTransaction {
            val previous = if (habit.id != 0L) habitDao.getById(habit.id)?.toDomain() else null
            val normalized = if (habit.id == 0L && habit.sortOrder == 0) {
                habit.copy(sortOrder = habitDao.getMaxSortOrder() + 1)
            } else {
                habit
            }
            val upsertedId = habitDao.upsert(normalized.toEntity())
            val resolvedId = if (upsertedId > 0L) upsertedId else normalized.id
            if (previous != null &&
                normalized.habitType == HabitType.COUNTABLE &&
                (
                    previous.habitType != normalized.habitType ||
                        previous.targetType != normalized.targetType ||
                        previous.effectiveTargetValue != normalized.effectiveTargetValue
                    )
            ) {
                val now = System.currentTimeMillis()
                habitLogDao.getForHabit(resolvedId).forEach { entity ->
                    val currentStatus = HabitLogStatus.fromName(entity.status)
                    if (currentStatus == HabitLogStatus.DONE || currentStatus == HabitLogStatus.NOT_DONE) {
                        val recomputed = when (normalized.targetType) {
                            HabitTargetType.AT_LEAST -> if (entity.value + 1e-6 >= normalized.effectiveTargetValue) {
                                HabitLogStatus.DONE
                            } else {
                                HabitLogStatus.NOT_DONE
                            }
                            HabitTargetType.AT_MOST -> if (entity.value <= normalized.effectiveTargetValue + 1e-6) {
                                HabitLogStatus.DONE
                            } else {
                                HabitLogStatus.NOT_DONE
                            }
                        }
                        if (recomputed != currentStatus) {
                            habitLogDao.upsert(entity.copy(status = recomputed.name, updatedAtMillis = now))
                        }
                    }
                }
            }
            resolvedId
        }
    }

    override suspend fun setHabitArchived(habitId: Long, archived: Boolean) {
        habitDao.setArchived(habitId, archived)
    }

    override suspend fun updateHabitSortOrders(orderedHabitIds: List<Long>) {
        if (orderedHabitIds.isEmpty()) return
        database.withTransaction {
            orderedHabitIds.forEachIndexed { index, habitId ->
                habitDao.updateSortOrder(habitId = habitId, sortOrder = index)
            }
        }
    }

    override suspend fun deleteHabit(habitId: Long) {
        database.withTransaction {
            habitLogDao.deleteForHabit(habitId)
            habitDao.deleteById(habitId)
        }
    }

    override suspend fun toggleYesNoHabit(habitId: Long, epochDay: Long) {
        database.withTransaction {
            val habit = habitDao.getById(habitId)?.toDomain() ?: return@withTransaction
            val existingEntity = habitLogDao.getForHabitAndDay(habitId, epochDay)
            val existing = existingEntity?.toDomain()
            val preservedNote = existingEntity?.note.orEmpty()
            if (habit.isLogEffectivelyDone(existing)) {
                if (preservedNote.isBlank()) {
                    habitLogDao.deleteForDay(habitId, epochDay)
                } else {
                    habitLogDao.upsert(
                        HabitLogEntity(
                            habitId = habitId,
                            epochDay = epochDay,
                            status = HabitLogStatus.NOT_DONE.name,
                            value = 0.0,
                            customStateLabel = null,
                            note = preservedNote,
                            updatedAtMillis = System.currentTimeMillis(),
                        ),
                    )
                }
            } else {
                habitLogDao.upsert(
                    HabitLogEntity(
                        habitId = habitId,
                        epochDay = epochDay,
                        status = HabitLogStatus.DONE.name,
                        value = habit.effectiveTargetValue,
                        customStateLabel = null,
                        note = preservedNote,
                        updatedAtMillis = System.currentTimeMillis(),
                    ),
                )
            }
        }
    }

    override suspend fun setHabitStatus(
        habitId: Long,
        epochDay: Long,
        status: HabitLogStatus,
        customStateLabel: String?,
    ) {
        database.withTransaction {
            val habit = habitDao.getById(habitId)?.toDomain() ?: return@withTransaction
            val existing = habitLogDao.getForHabitAndDay(habitId, epochDay)
            val preservedNote = existing?.note.orEmpty()
            when (status) {
                HabitLogStatus.NOT_DONE -> {
                    if (preservedNote.isBlank()) {
                        habitLogDao.deleteForDay(habitId, epochDay)
                    } else {
                        habitLogDao.upsert(
                            HabitLogEntity(
                                habitId = habitId,
                                epochDay = epochDay,
                                status = HabitLogStatus.NOT_DONE.name,
                                value = 0.0,
                                customStateLabel = null,
                                note = preservedNote,
                                updatedAtMillis = System.currentTimeMillis(),
                            ),
                        )
                    }
                }
                HabitLogStatus.DONE -> {
                    val resolvedValue = if (habit.habitType == HabitType.COUNTABLE) {
                        when (habit.targetType) {
                            HabitTargetType.AT_LEAST -> maxOf(existing?.value ?: 0.0, habit.effectiveTargetValue)
                            HabitTargetType.AT_MOST -> (existing?.value ?: 0.0).coerceAtMost(habit.effectiveTargetValue)
                        }
                    } else {
                        1.0
                    }
                    habitLogDao.upsert(
                        HabitLogEntity(
                            habitId = habitId,
                            epochDay = epochDay,
                            status = HabitLogStatus.DONE.name,
                            value = resolvedValue,
                            customStateLabel = null,
                            note = preservedNote,
                            updatedAtMillis = System.currentTimeMillis(),
                        ),
                    )
                }
                HabitLogStatus.SKIPPED -> {
                    habitLogDao.upsert(
                        HabitLogEntity(
                            habitId = habitId,
                            epochDay = epochDay,
                            status = HabitLogStatus.SKIPPED.name,
                            value = 0.0,
                            customStateLabel = null,
                            note = preservedNote,
                            updatedAtMillis = System.currentTimeMillis(),
                        ),
                    )
                }
                HabitLogStatus.CUSTOM -> {
                    val cleanLabel = customStateLabel?.trim()?.takeIf { it.isNotEmpty() }
                        ?: return@withTransaction
                    val existingValue = existing?.value ?: 0.0
                    habitLogDao.upsert(
                        HabitLogEntity(
                            habitId = habitId,
                            epochDay = epochDay,
                            status = HabitLogStatus.CUSTOM.name,
                            value = existingValue,
                            customStateLabel = cleanLabel,
                            note = preservedNote,
                            updatedAtMillis = System.currentTimeMillis(),
                        ),
                    )
                }
            }
        }
    }

    override suspend fun adjustCountableHabit(habitId: Long, epochDay: Long, delta: Double) {
        database.withTransaction {
            val habit = habitDao.getById(habitId)?.toDomain() ?: return@withTransaction
            val existing = habitLogDao.getForHabitAndDay(habitId, epochDay)
            val currentValue = if (existing?.status == HabitLogStatus.SKIPPED.name) {
                0.0
            } else {
                existing?.value ?: 0.0
            }
            val nextValue = (currentValue + delta).coerceAtLeast(0.0)
            persistCountableValue(habit, epochDay, nextValue, existing?.note.orEmpty())
        }
    }

    override suspend fun setCountableHabitValue(habitId: Long, epochDay: Long, value: Double) {
        database.withTransaction {
            val habit = habitDao.getById(habitId)?.toDomain() ?: return@withTransaction
            val existingNote = habitLogDao.getForHabitAndDay(habitId, epochDay)?.note.orEmpty()
            persistCountableValue(habit, epochDay, value.coerceAtLeast(0.0), existingNote)
        }
    }

    override suspend fun setHabitDayNote(habitId: Long, epochDay: Long, note: String) {
        database.withTransaction {
            val trimmed = note.trim()
            val existing = habitLogDao.getForHabitAndDay(habitId, epochDay)
            if (existing == null) {
                if (trimmed.isEmpty()) return@withTransaction
                habitLogDao.upsert(
                    HabitLogEntity(
                        habitId = habitId,
                        epochDay = epochDay,
                        status = HabitLogStatus.NOT_DONE.name,
                        value = 0.0,
                        customStateLabel = null,
                        note = trimmed,
                        updatedAtMillis = System.currentTimeMillis(),
                    ),
                )
            } else {
                val isEmptyRow = trimmed.isEmpty() &&
                    existing.status == HabitLogStatus.NOT_DONE.name &&
                    existing.value <= 0.0 &&
                    existing.customStateLabel.isNullOrBlank()
                if (isEmptyRow) {
                    habitLogDao.deleteForDay(habitId, epochDay)
                } else {
                    habitLogDao.upsert(
                        existing.copy(
                            note = trimmed,
                            updatedAtMillis = System.currentTimeMillis(),
                        ),
                    )
                }
            }
        }
    }

    private suspend fun persistCountableValue(
        habit: HabitItem,
        epochDay: Long,
        value: Double,
        preservedNote: String,
    ) {
        val safeValue = value.takeIf { it.isFinite() }?.coerceIn(0.0, HabitItem.MAX_COUNTABLE_VALUE) ?: 0.0
        val rounded = kotlin.math.round(safeValue * 100.0) / 100.0
        if (habit.targetType == HabitTargetType.AT_LEAST && rounded <= 0.0) {
            if (preservedNote.isBlank()) {
                habitLogDao.deleteForDay(habit.id, epochDay)
            } else {
                habitLogDao.upsert(
                    HabitLogEntity(
                        habitId = habit.id,
                        epochDay = epochDay,
                        status = HabitLogStatus.NOT_DONE.name,
                        value = 0.0,
                        customStateLabel = null,
                        note = preservedNote,
                        updatedAtMillis = System.currentTimeMillis(),
                    ),
                )
            }
            return
        }
        val status = when (habit.targetType) {
            HabitTargetType.AT_LEAST -> if (rounded + 1e-6 >= habit.effectiveTargetValue) {
                HabitLogStatus.DONE
            } else {
                HabitLogStatus.NOT_DONE
            }
            HabitTargetType.AT_MOST -> if (rounded <= habit.effectiveTargetValue + 1e-6) {
                HabitLogStatus.DONE
            } else {
                HabitLogStatus.NOT_DONE
            }
        }
        habitLogDao.upsert(
            HabitLogEntity(
                habitId = habit.id,
                epochDay = epochDay,
                status = status.name,
                value = rounded,
                customStateLabel = null,
                note = preservedNote,
                updatedAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun importHabitsWithLogs(items: List<Pair<HabitItem, List<HabitLog>>>): Int {
        if (items.isEmpty()) return 0
        return database.withTransaction {
            val existingByKey = habitDao.getAll()
                .associateBy { it.title.trim().lowercase() to it.habitType }
                .toMutableMap()
            var nextSort = habitDao.getMaxSortOrder() + 1
            var processedCount = 0
            for ((habit, logs) in items) {
                val cleanTitle = habit.title.trim()
                if (cleanTitle.isEmpty()) continue
                val key = cleanTitle.lowercase() to habit.habitType.name
                val existing = existingByKey[key]
                val targetHabitId = if (existing != null) {
                    val earlierStart = minOf(existing.startEpochDay, habit.startEpochDay)
                    if (earlierStart != existing.startEpochDay) {
                        val updated = existing.copy(startEpochDay = earlierStart)
                        habitDao.upsert(updated)
                        existingByKey[key] = updated
                    }
                    existing.id
                } else {
                    val entity = habit.copy(
                        id = 0L,
                        title = cleanTitle,
                        sortOrder = nextSort++,
                    ).toEntity()
                    val insertedId = habitDao.upsert(entity)
                    if (insertedId > 0L) {
                        existingByKey[key] = entity.copy(id = insertedId)
                    }
                    insertedId
                }

                if (targetHabitId > 0L) {
                    val logEntities = logs.map { log ->
                        HabitLogEntity(
                            habitId = targetHabitId,
                            epochDay = log.epochDay,
                            status = log.status.name,
                            value = log.value,
                            customStateLabel = log.customStateLabel,
                            note = log.note,
                            updatedAtMillis = log.updatedAtMillis,
                        )
                    }
                    if (logEntities.isNotEmpty()) {
                        habitLogDao.upsertAll(logEntities)
                    }
                    processedCount++
                }
            }
            processedCount
        }
    }

    companion object {
        private const val STREAK_LOOKBACK_DAYS = 730L
        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun encodeCustomStates(states: List<HabitCustomState>): String {
            val cleaned = states
                .mapNotNull { state ->
                    val label = state.label.trim()
                    if (label.isEmpty()) null else state.copy(label = label)
                }
                .distinctBy { it.label.lowercase() }
            return runCatching { json.encodeToString(cleaned) }.getOrDefault("[]")
        }

        fun decodeCustomStates(raw: String?): List<HabitCustomState> {
            if (raw.isNullOrBlank() || raw == "[]") return emptyList()
            return runCatching { json.decodeFromString<List<HabitCustomState>>(raw) }
                .getOrDefault(emptyList())
                .filter { it.label.isNotBlank() }
        }

        fun HabitEntity.toDomain(): HabitItem = HabitItem(
            id = id,
            title = title,
            notes = notes,
            habitType = HabitType.fromName(habitType),
            targetType = HabitTargetType.fromName(targetType),
            targetValue = targetValue,
            unit = unit,
            stepValue = stepValue,
            startEpochDay = startEpochDay,
            repeatRule = runCatching { SpecialDayRepeat.valueOf(repeatRule) }
                .getOrDefault(SpecialDayRepeat.DAILY),
            repeatDaysMask = repeatDaysMask,
            frequencyMode = HabitFrequencyMode.fromName(frequencyMode),
            frequencyTargetCount = frequencyTargetCount,
            colorArgb = colorArgb,
            customStates = decodeCustomStates(customStatesJson),
            alarmEnabled = alarmEnabled,
            alarmHour = alarmHour,
            alarmMinute = alarmMinute,
            sortOrder = sortOrder,
            isArchived = isArchived,
            createdAtMillis = createdAtMillis,
        )

        fun HabitItem.toEntity(): HabitEntity = HabitEntity(
            id = id,
            title = title,
            notes = notes,
            habitType = habitType.name,
            targetType = targetType.name,
            targetValue = effectiveTargetValue,
            unit = unit.trim(),
            stepValue = effectiveStepValue,
            startEpochDay = startEpochDay,
            repeatRule = effectiveRepeatRule.name,
            repeatDaysMask = if (isFlexible) 0 else repeatDaysMask,
            frequencyMode = frequencyMode.name,
            frequencyTargetCount = effectiveFrequencyTargetCount,
            colorArgb = colorArgb,
            customStatesJson = encodeCustomStates(customStates),
            alarmEnabled = alarmEnabled,
            alarmHour = alarmHour,
            alarmMinute = alarmMinute,
            sortOrder = sortOrder,
            isArchived = isArchived,
            createdAtMillis = createdAtMillis,
        )

        fun HabitLogEntity.toDomain(): HabitLog = HabitLog(
            habitId = habitId,
            epochDay = epochDay,
            status = HabitLogStatus.fromName(status),
            value = value,
            customStateLabel = customStateLabel,
            note = note,
            updatedAtMillis = updatedAtMillis,
        )
    }
}
