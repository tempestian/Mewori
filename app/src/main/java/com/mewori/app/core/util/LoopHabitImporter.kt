package com.mewori.app.core.util

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.mewori.app.domain.model.HabitFrequencyMode
import com.mewori.app.domain.model.HabitItem
import com.mewori.app.domain.model.HabitLog
import com.mewori.app.domain.model.HabitLogStatus
import com.mewori.app.domain.model.HabitTargetType
import com.mewori.app.domain.model.HabitType
import com.mewori.app.domain.model.SpecialDayRepeat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.zip.ZipInputStream

data class LoopHabitImportPayload(
    val habitsWithLogs: List<Pair<HabitItem, List<HabitLog>>>,
    val totalLogCount: Int,
)

sealed interface LoopHabitImportOutcome {
    data class Success(
        val importedHabits: Int,
        val importedLogs: Int,
    ) : LoopHabitImportOutcome

    data object Empty : LoopHabitImportOutcome
    data object InvalidFormat : LoopHabitImportOutcome
    data object TooLarge : LoopHabitImportOutcome
}

/**
 * Security-hardened importer for Loop Habit Tracker (`iSoron/uhabits`) exports.
 *
 * Supported formats:
 * 1. Loop SQLite backup (`.db`) containing `Habits` and `Repetitions` tables.
 * 2. Loop CSV ZIP export (`.zip`) containing `Habits.csv` and `Checkmarks.csv` (or per-habit folders).
 * 3. Standalone CSV (`Habits.csv` or `Checkmarks.csv`).
 */
object LoopHabitImporter {

    private const val MAX_INPUT_BYTES = 50L * 1024L * 1024L
    private const val MAX_ZIP_ENTRIES = 500
    private const val MAX_EXTRACTED_CSV_BYTES = 20L * 1024L * 1024L
    private const val SQLITE_MAGIC = "SQLite format 3\u0000"

    // Loop Habit Tracker Entry constants (org.isoron.uhabits.core.models.Entry)
    private const val LOOP_YES_AUTO = 1
    private const val LOOP_YES_MANUAL = 2
    private const val LOOP_SKIP = 3
    private const val LOOP_NUMERICAL_SCALE = 1000.0

    // Friendly palette mapping for Loop Habit Tracker 0..19 color indices
    private val LOOP_PALETTE_ARGB: List<Long> = listOf(
        0xFFD32F2FL, 0xFFE64A19L, 0xFFF57C00L, 0xFFFF8F00L,
        0xFFAFB42BL, 0xFF689F38L, 0xFF388E3CL, 0xFF00897BL,
        0xFF00ACC1L, 0xFF039BE5L, 0xFF1976D2L, 0xFF303F9FL,
        0xFF5E35B1L, 0xFF8E24AAL, 0xFFD81B60L, 0xFF6D4C41L,
        0xFF546E7AL, 0xFF757575L, 0xFF26A69AL, 0xFFEC407AL,
    )

    suspend fun parseFromUri(
        context: Context,
        uri: Uri,
    ): Result<LoopHabitImportPayload> = withContext(Dispatchers.IO) {
        val tempFile = File(context.cacheDir, "loop_import_${System.nanoTime()}.tmp")
        try {
            val copiedBytes = context.contentResolver.openInputStream(uri)?.use { input ->
                copyWithLimit(input, tempFile, MAX_INPUT_BYTES)
            } ?: return@withContext Result.failure(IllegalArgumentException("Unable to open input stream"))

            if (copiedBytes <= 0L) {
                return@withContext Result.failure(IllegalArgumentException("Empty file"))
            }

            val header = ByteArray(16)
            val headerRead = tempFile.inputStream().use { it.read(header) }
            val isSqlite = headerRead >= 16 &&
                String(header, 0, 16, StandardCharsets.US_ASCII) == SQLITE_MAGIC
            val isZip = headerRead >= 4 &&
                header[0] == 0x50.toByte() &&
                header[1] == 0x4B.toByte() &&
                (header[2] == 0x03.toByte() || header[2] == 0x05.toByte())

            val payload = when {
                isSqlite -> parseSqliteDatabaseFile(tempFile)
                isZip -> tempFile.inputStream().use { parseCsvZip(it) }
                else -> {
                    val csvText = tempFile.readText(StandardCharsets.UTF_8)
                    parseStandaloneCsv(csvText)
                }
            }
            Result.success(payload)
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            tempFile.delete()
            File("${tempFile.absolutePath}-wal").delete()
            File("${tempFile.absolutePath}-shm").delete()
            File("${tempFile.absolutePath}-journal").delete()
        }
    }

    internal fun parseSqliteDatabaseFile(dbFile: File): LoopHabitImportPayload {
        val db = SQLiteDatabase.openDatabase(
            dbFile.absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY,
        )
        try {
            val tables = mutableSetOf<String>()
            db.rawQuery("SELECT name FROM sqlite_master WHERE type = 'table'", null).use { c ->
                while (c.moveToNext()) {
                    tables += c.getString(0)
                }
            }
            val habitsTable = tables.firstOrNull { it.equals("Habits", ignoreCase = true) }
                ?: throw IllegalArgumentException("Missing Habits table")
            val repsTable = tables.firstOrNull { it.equals("Repetitions", ignoreCase = true) }

            val habitCols = mutableSetOf<String>()
            db.rawQuery("PRAGMA table_info(`$habitsTable`)", null).use { c ->
                val nameIdx = c.getColumnIndex("name")
                while (c.moveToNext()) {
                    if (nameIdx >= 0) habitCols += c.getString(nameIdx).lowercase()
                }
            }

            val habitMap = linkedMapOf<Long, HabitItem>()
            db.rawQuery("SELECT * FROM `$habitsTable`", null).use { c ->
                val idIdx = c.getColumnIndex("_id").takeIf { it >= 0 } ?: c.getColumnIndex("id")
                val nameIdx = c.getColumnIndex("name")
                val descIdx = c.getColumnIndex("description")
                val questionIdx = c.getColumnIndex("question")
                val typeIdx = c.getColumnIndex("type")
                val targetTypeIdx = c.getColumnIndex("target_type")
                val targetIdx = c.getColumnIndex("target_value")
                val unitIdx = c.getColumnIndex("unit")
                val freqNumIdx = c.getColumnIndex("freq_num")
                val freqDenIdx = c.getColumnIndex("freq_den")
                val colorIdx = c.getColumnIndex("color")
                val archivedIdx = c.getColumnIndex("archived")
                val reminderHourIdx = c.getColumnIndex("reminder_hour")
                val reminderMinIdx = c.getColumnIndex("reminder_min")

                while (c.moveToNext()) {
                    val rawId = if (idIdx >= 0) c.getLong(idIdx) else habitMap.size.toLong() + 1L
                    val title = if (nameIdx >= 0 && !c.isNull(nameIdx)) c.getString(nameIdx).trim() else ""
                    if (title.isEmpty()) continue

                    val desc = if (descIdx >= 0 && !c.isNull(descIdx)) c.getString(descIdx).trim() else ""
                    val question = if (questionIdx >= 0 && !c.isNull(questionIdx)) c.getString(questionIdx).trim() else ""
                    val notes = listOf(question, desc).filter { it.isNotEmpty() }.joinToString("\n")

                    val rawType = if (typeIdx >= 0 && !c.isNull(typeIdx)) c.getInt(typeIdx) else 0
                    val habitType = if (rawType == 1) HabitType.COUNTABLE else HabitType.YES_NO
                    val rawTargetType = if (targetTypeIdx >= 0 && !c.isNull(targetTypeIdx)) c.getInt(targetTypeIdx) else 0
                    val targetType = if (rawTargetType == 1) HabitTargetType.AT_MOST else HabitTargetType.AT_LEAST
                    val targetValue = if (habitType == HabitType.COUNTABLE && targetIdx >= 0 && !c.isNull(targetIdx)) {
                        c.getDouble(targetIdx).coerceAtLeast(1.0)
                    } else {
                        1.0
                    }
                    val unit = if (unitIdx >= 0 && !c.isNull(unitIdx)) c.getString(unitIdx).trim() else ""
                    val freqNum = if (freqNumIdx >= 0 && !c.isNull(freqNumIdx)) c.getInt(freqNumIdx) else 1
                    val freqDen = if (freqDenIdx >= 0 && !c.isNull(freqDenIdx)) c.getInt(freqDenIdx) else 1
                    val (repeatRule, freqMode, freqCount) = mapLoopFrequency(freqNum, freqDen)

                    val colorIndex = if (colorIdx >= 0 && !c.isNull(colorIdx)) c.getInt(colorIdx) else -1
                    val colorArgb = mapLoopColor(colorIndex)
                    val archived = archivedIdx >= 0 && !c.isNull(archivedIdx) && c.getInt(archivedIdx) != 0

                    val reminderHour = if (reminderHourIdx >= 0 && !c.isNull(reminderHourIdx)) {
                        c.getInt(reminderHourIdx).takeIf { it in 0..23 }
                    } else null
                    val reminderMin = if (reminderMinIdx >= 0 && !c.isNull(reminderMinIdx)) {
                        c.getInt(reminderMinIdx).takeIf { it in 0..59 }
                    } else null
                    val hasReminder = reminderHour != null && reminderMin != null

                    habitMap[rawId] = HabitItem(
                        title = title,
                        notes = notes,
                        habitType = habitType,
                        targetType = targetType,
                        targetValue = targetValue,
                        unit = unit,
                        stepValue = 1.0,
                        startEpochDay = LocalDate.now().toEpochDay(),
                        repeatRule = repeatRule,
                        frequencyMode = freqMode,
                        frequencyTargetCount = freqCount,
                        colorArgb = colorArgb,
                        alarmEnabled = hasReminder,
                        alarmHour = reminderHour,
                        alarmMinute = reminderMin,
                        isArchived = archived,
                    )
                }
            }

            val logsByHabitId = mutableMapOf<Long, MutableList<HabitLog>>()
            if (repsTable != null && habitMap.isNotEmpty()) {
                db.rawQuery("SELECT * FROM `$repsTable`", null).use { c ->
                    val habitIdIdx = c.getColumnIndex("habit")
                    val tsIdx = c.getColumnIndex("timestamp")
                    val valIdx = c.getColumnIndex("value")
                    val noteIdx = c.getColumnIndex("notes")
                    if (habitIdIdx >= 0 && tsIdx >= 0 && valIdx >= 0) {
                        while (c.moveToNext()) {
                            val rawHabitId = c.getLong(habitIdIdx)
                            val habit = habitMap[rawHabitId] ?: continue
                            val timestampMillis = c.getLong(tsIdx)
                            val rawValue = c.getInt(valIdx)
                            val repNote = if (noteIdx >= 0 && !c.isNull(noteIdx)) c.getString(noteIdx).trim() else ""
                            val epochDay = Instant.ofEpochMilli(timestampMillis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toEpochDay()
                            val parsedLog = mapLoopRepetitionValue(habit, epochDay, rawValue)?.copy(note = repNote)
                                ?: continue
                            logsByHabitId.getOrPut(rawHabitId) { mutableListOf() }.add(parsedLog)
                        }
                    }
                }
            }

            return finalizePayload(habitMap, logsByHabitId)
        } finally {
            db.close()
        }
    }

    internal fun parseCsvZip(inputStream: InputStream): LoopHabitImportPayload {
        var habitsCsv: String? = null
        var rootCheckmarksCsv: String? = null
        val perHabitCheckmarks = linkedMapOf<String, String>()

        var entryCount = 0
        var totalBytes = 0L
        ZipInputStream(BufferedInputStream(inputStream)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entryCount++
                if (entryCount > MAX_ZIP_ENTRIES) {
                    throw IllegalArgumentException("Too many entries in archive")
                }
                val entryName = entry.name.replace('\\', '/')
                if (!entry.isDirectory && !entryName.contains("..")) {
                    val fileName = entryName.substringAfterLast('/')
                    if (fileName.equals("Habits.csv", ignoreCase = true) ||
                        fileName.equals("Checkmarks.csv", ignoreCase = true)
                    ) {
                        val content = readBoundedUtf8(zis, MAX_EXTRACTED_CSV_BYTES - totalBytes)
                        totalBytes += content.toByteArray(StandardCharsets.UTF_8).size
                        when {
                            fileName.equals("Habits.csv", ignoreCase = true) -> habitsCsv = content
                            !entryName.contains('/') -> rootCheckmarksCsv = content
                            else -> {
                                val folderName = entryName.substringBeforeLast('/').substringAfterLast('/')
                                perHabitCheckmarks[folderName] = content
                            }
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        return parseCsvBundle(
            habitsCsv = habitsCsv,
            rootCheckmarksCsv = rootCheckmarksCsv,
            perHabitCheckmarks = perHabitCheckmarks,
        )
    }

    internal fun parseStandaloneCsv(csvText: String): LoopHabitImportPayload {
        val rows = parseCsvRows(csvText)
        if (rows.isEmpty()) return LoopHabitImportPayload(emptyList(), 0)
        val header = rows.first().map { it.trim().lowercase() }
        return if (header.firstOrNull() == "date") {
            parseCsvBundle(habitsCsv = null, rootCheckmarksCsv = csvText, perHabitCheckmarks = emptyMap())
        } else if (header.any { it == "name" || it == "position" }) {
            parseCsvBundle(habitsCsv = csvText, rootCheckmarksCsv = null, perHabitCheckmarks = emptyMap())
        } else {
            throw IllegalArgumentException("Unrecognized CSV header")
        }
    }

    internal fun parseCsvBundle(
        habitsCsv: String?,
        rootCheckmarksCsv: String?,
        perHabitCheckmarks: Map<String, String>,
    ): LoopHabitImportPayload {
        val habitByKey = linkedMapOf<Long, HabitItem>()
        val nameToKey = linkedMapOf<String, Long>()

        if (!habitsCsv.isNullOrBlank()) {
            val rows = parseCsvRows(habitsCsv)
            if (rows.size >= 2) {
                val headers = rows.first().map { it.trim().lowercase() }
                val nameCol = headers.indexOfFirst { it == "name" }
                val questionCol = headers.indexOfFirst { it == "question" }
                val descCol = headers.indexOfFirst { it == "description" }
                val numRepsCol = headers.indexOfFirst { it == "numrepetitions" || it == "freq_num" }
                val intervalCol = headers.indexOfFirst { it == "interval" || it == "freq_den" }
                val colorCol = headers.indexOfFirst { it == "color" }
                val typeCol = headers.indexOfFirst { it == "type" }
                val targetCol = headers.indexOfFirst { it == "targetvalue" || it == "target" || it == "target_value" }
                val unitCol = headers.indexOfFirst { it == "unit" }
                val archivedCol = headers.indexOfFirst { it == "archived" }

                if (nameCol >= 0) {
                    rows.drop(1).forEachIndexed { idx, row ->
                        val title = row.getOrNull(nameCol)?.trim().orEmpty()
                        if (title.isEmpty()) return@forEachIndexed
                        val question = row.getOrNull(questionCol)?.trim().orEmpty()
                        val desc = row.getOrNull(descCol)?.trim().orEmpty()
                        val notes = listOf(question, desc).filter { it.isNotEmpty() }.joinToString("\n")
                        val freqNum = row.getOrNull(numRepsCol)?.trim()?.toIntOrNull() ?: 1
                        val freqDen = row.getOrNull(intervalCol)?.trim()?.toIntOrNull() ?: 1
                        val rawType = row.getOrNull(typeCol)?.trim().orEmpty()
                        val parsedTarget = row.getOrNull(targetCol)?.trim()?.toDoubleOrNull()
                        val unit = row.getOrNull(unitCol)?.trim().orEmpty()
                        val isCountable = rawType.equals("NUMERICAL", ignoreCase = true) ||
                            rawType == "1" ||
                            (parsedTarget != null && parsedTarget > 1.0) ||
                            unit.isNotEmpty()
                        val colorRaw = row.getOrNull(colorCol)?.trim().orEmpty()
                        val colorArgb = parseHexOrPaletteColor(colorRaw)
                        val archived = row.getOrNull(archivedCol)?.trim().let {
                            it == "1" || it.equals("true", ignoreCase = true)
                        }

                        val key = (idx + 1).toLong()
                        val (repeatRule, freqMode, freqCount) = mapLoopFrequency(freqNum, freqDen)
                        habitByKey[key] = HabitItem(
                            title = title,
                            notes = notes,
                            habitType = if (isCountable) HabitType.COUNTABLE else HabitType.YES_NO,
                            targetValue = if (isCountable) (parsedTarget ?: 1.0).coerceAtLeast(1.0) else 1.0,
                            unit = unit,
                            stepValue = 1.0,
                            startEpochDay = LocalDate.now().toEpochDay(),
                            repeatRule = repeatRule,
                            frequencyMode = freqMode,
                            frequencyTargetCount = freqCount,
                            colorArgb = colorArgb,
                            isArchived = archived,
                        )
                        nameToKey[title.lowercase()] = key
                    }
                }
            }
        }

        val logsByKey = mutableMapOf<Long, MutableList<HabitLog>>()

        if (!rootCheckmarksCsv.isNullOrBlank()) {
            val rows = parseCsvRows(rootCheckmarksCsv)
            if (rows.size >= 2) {
                val headers = rows.first().map { it.trim() }
                if (headers.firstOrNull().equals("Date", ignoreCase = true)) {
                    val colToKey = mutableMapOf<Int, Long>()
                    for (col in 1 until headers.size) {
                        val colName = headers[col].trim()
                        if (colName.isEmpty()) continue
                        val existingKey = nameToKey[colName.lowercase()]
                        val resolvedKey = existingKey ?: run {
                            val newKey = (habitByKey.size + 1).toLong()
                            habitByKey[newKey] = HabitItem(
                                title = colName,
                                startEpochDay = LocalDate.now().toEpochDay(),
                                repeatRule = SpecialDayRepeat.DAILY,
                            )
                            nameToKey[colName.lowercase()] = newKey
                            newKey
                        }
                        colToKey[col] = resolvedKey
                    }

                    rows.drop(1).forEach { row ->
                        val dateStr = row.firstOrNull()?.trim().orEmpty()
                        val date = runCatching { LocalDate.parse(dateStr) }.getOrNull() ?: return@forEach
                        val epochDay = date.toEpochDay()
                        colToKey.forEach { (colIdx, habitKey) ->
                            val rawCell = row.getOrNull(colIdx)?.trim().orEmpty()
                            if (rawCell.isEmpty()) return@forEach
                            val habit = habitByKey[habitKey] ?: return@forEach
                            val (updatedHabit, log) = parseCsvCheckmarkCell(habit, epochDay, rawCell)
                            if (updatedHabit != habit) {
                                habitByKey[habitKey] = updatedHabit
                            }
                            if (log != null) {
                                logsByKey.getOrPut(habitKey) { mutableListOf() }.add(log)
                            }
                        }
                    }
                }
            }
        } else if (perHabitCheckmarks.isNotEmpty()) {
            perHabitCheckmarks.forEach { (folderName, csv) ->
                val cleanName = folderName.replace(Regex("^\\d+\\s+"), "").trim()
                val key = nameToKey[cleanName.lowercase()]
                    ?: nameToKey.entries.firstOrNull { (name, _) ->
                        cleanName.contains(name, ignoreCase = true) || name.contains(cleanName, ignoreCase = true)
                    }?.value
                    ?: run {
                        if (cleanName.isEmpty()) return@forEach
                        val newKey = (habitByKey.size + 1).toLong()
                        habitByKey[newKey] = HabitItem(
                            title = cleanName,
                            startEpochDay = LocalDate.now().toEpochDay(),
                            repeatRule = SpecialDayRepeat.DAILY,
                        )
                        nameToKey[cleanName.lowercase()] = newKey
                        newKey
                    }
                val rows = parseCsvRows(csv)
                rows.drop(1).forEach { row ->
                    val date = runCatching { LocalDate.parse(row.getOrNull(0)?.trim().orEmpty()) }.getOrNull()
                        ?: return@forEach
                    val rawCell = row.getOrNull(1)?.trim().orEmpty()
                    if (rawCell.isEmpty()) return@forEach
                    val habit = habitByKey[key] ?: return@forEach
                    val (updatedHabit, log) = parseCsvCheckmarkCell(habit, date.toEpochDay(), rawCell)
                    if (updatedHabit != habit) habitByKey[key] = updatedHabit
                    if (log != null) {
                        logsByKey.getOrPut(key) { mutableListOf() }.add(log)
                    }
                }
            }
        }

        return finalizePayload(habitByKey, logsByKey)
    }

    private fun finalizePayload(
        habitMap: Map<Long, HabitItem>,
        logsByKey: Map<Long, List<HabitLog>>,
    ): LoopHabitImportPayload {
        val result = mutableListOf<Pair<HabitItem, List<HabitLog>>>()
        var totalLogs = 0
        habitMap.forEach { (key, habit) ->
            val logs = logsByKey[key]
                .orEmpty()
                .associateBy { it.epochDay }
                .values
                .sortedBy { it.epochDay }
            val earliestLogDay = logs.firstOrNull()?.epochDay
            val adjustedStart = if (earliestLogDay != null && earliestLogDay < habit.startEpochDay) {
                earliestLogDay
            } else {
                habit.startEpochDay
            }
            result += habit.copy(startEpochDay = adjustedStart) to logs
            totalLogs += logs.size
        }
        return LoopHabitImportPayload(
            habitsWithLogs = result,
            totalLogCount = totalLogs,
        )
    }

    internal fun mapLoopFrequency(
        freqNum: Int,
        freqDen: Int,
    ): Triple<SpecialDayRepeat, HabitFrequencyMode, Int> {
        if (freqDen <= 1 || freqNum >= freqDen) {
            return Triple(SpecialDayRepeat.DAILY, HabitFrequencyMode.FIXED_SCHEDULE, 1)
        }
        return when {
            freqDen == 7 && freqNum in 2..6 -> Triple(
                SpecialDayRepeat.DAILY,
                HabitFrequencyMode.FLEXIBLE_WEEKLY,
                freqNum,
            )
            freqDen in 28..31 && freqNum in 2..30 -> Triple(
                SpecialDayRepeat.DAILY,
                HabitFrequencyMode.FLEXIBLE_MONTHLY,
                freqNum,
            )
            else -> Triple(
                mapFrequencyToRepeatRule(freqNum, freqDen),
                HabitFrequencyMode.FIXED_SCHEDULE,
                1,
            )
        }
    }

    internal fun mapFrequencyToRepeatRule(freqNum: Int, freqDen: Int): SpecialDayRepeat {
        if (freqDen <= 1) return SpecialDayRepeat.DAILY
        return when {
            freqDen in 2..7 -> if (freqNum >= freqDen) SpecialDayRepeat.DAILY else SpecialDayRepeat.WEEKLY
            freqDen in 8..31 -> SpecialDayRepeat.MONTHLY
            freqDen > 31 -> SpecialDayRepeat.YEARLY
            else -> SpecialDayRepeat.DAILY
        }
    }

    internal fun mapLoopRepetitionValue(
        habit: HabitItem,
        epochDay: Long,
        rawValue: Int,
    ): HabitLog? {
        if (habit.habitType == HabitType.YES_NO) {
            return when (rawValue) {
                LOOP_YES_MANUAL, LOOP_YES_AUTO -> HabitLog(
                    habitId = 0L,
                    epochDay = epochDay,
                    status = HabitLogStatus.DONE,
                    value = 1.0,
                )
                LOOP_SKIP -> HabitLog(
                    habitId = 0L,
                    epochDay = epochDay,
                    status = HabitLogStatus.SKIPPED,
                    value = 0.0,
                )
                else -> null
            }
        } else {
            if (rawValue == -3) {
                return HabitLog(
                    habitId = 0L,
                    epochDay = epochDay,
                    status = HabitLogStatus.SKIPPED,
                    value = 0.0,
                )
            }
            if (rawValue <= 0) return null
            val scaled = rawValue / LOOP_NUMERICAL_SCALE
            val status = if (scaled + 1e-6 >= habit.effectiveTargetValue) {
                HabitLogStatus.DONE
            } else {
                HabitLogStatus.NOT_DONE
            }
            return HabitLog(
                habitId = 0L,
                epochDay = epochDay,
                status = status,
                value = scaled,
            )
        }
    }

    private fun parseCsvCheckmarkCell(
        habit: HabitItem,
        epochDay: Long,
        rawCell: String,
    ): Pair<HabitItem, HabitLog?> {
        val upper = rawCell.uppercase()
        return when (upper) {
            "YES_MANUAL", "YES_AUTO", "YES", "TRUE" -> {
                habit to HabitLog(
                    habitId = 0L,
                    epochDay = epochDay,
                    status = HabitLogStatus.DONE,
                    value = habit.effectiveTargetValue,
                )
            }
            "SKIP", "SKIPPED" -> {
                habit to HabitLog(
                    habitId = 0L,
                    epochDay = epochDay,
                    status = HabitLogStatus.SKIPPED,
                    value = 0.0,
                )
            }
            "NO", "UNKNOWN", "FALSE", "0", "-1" -> habit to null
            else -> {
                val numeric = rawCell.toDoubleOrNull() ?: return habit to null
                if (habit.habitType == HabitType.YES_NO) {
                    val intVal = numeric.toInt()
                    when (intVal) {
                        LOOP_YES_MANUAL, LOOP_YES_AUTO -> habit to HabitLog(
                            habitId = 0L,
                            epochDay = epochDay,
                            status = HabitLogStatus.DONE,
                            value = 1.0,
                        )
                        LOOP_SKIP -> habit to HabitLog(
                            habitId = 0L,
                            epochDay = epochDay,
                            status = HabitLogStatus.SKIPPED,
                            value = 0.0,
                        )
                        else -> {
                            // Likely a numerical habit exported without explicit Type column
                            val scaled = if (numeric >= 100.0 && numeric % 100.0 == 0.0) {
                                numeric / LOOP_NUMERICAL_SCALE
                            } else {
                                numeric
                            }
                            if (scaled <= 0.0) return habit to null
                            val upgraded = habit.copy(
                                habitType = HabitType.COUNTABLE,
                                targetValue = maxOf(habit.targetValue, 1.0),
                            )
                            val status = if (scaled + 1e-6 >= upgraded.effectiveTargetValue) {
                                HabitLogStatus.DONE
                            } else {
                                HabitLogStatus.NOT_DONE
                            }
                            upgraded to HabitLog(
                                habitId = 0L,
                                epochDay = epochDay,
                                status = status,
                                value = scaled,
                            )
                        }
                    }
                } else {
                    if (numeric <= 0.0) return habit to null
                    val value = if (numeric >= 1000.0 && numeric > habit.effectiveTargetValue * 50.0) {
                        numeric / LOOP_NUMERICAL_SCALE
                    } else {
                        numeric
                    }
                    val status = if (value + 1e-6 >= habit.effectiveTargetValue) {
                        HabitLogStatus.DONE
                    } else {
                        HabitLogStatus.NOT_DONE
                    }
                    habit to HabitLog(
                        habitId = 0L,
                        epochDay = epochDay,
                        status = status,
                        value = value,
                    )
                }
            }
        }
    }

    private fun mapLoopColor(index: Int): Long? {
        if (index < 0) return null
        return LOOP_PALETTE_ARGB[index % LOOP_PALETTE_ARGB.size]
    }

    private fun parseHexOrPaletteColor(raw: String): Long? {
        if (raw.isEmpty()) return null
        raw.toIntOrNull()?.let { return mapLoopColor(it) }
        val hex = raw.removePrefix("#")
        return when (hex.length) {
            6 -> hex.toLongOrNull(16)?.let { 0xFF000000L or it }
            8 -> hex.toLongOrNull(16)
            else -> null
        }
    }

    internal fun parseCsvRows(csvText: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        val text = csvText.removePrefix("\uFEFF")
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < text.length && text[i + 1] == '"') {
                            field.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        field.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == ',' -> {
                    currentRow += field.toString()
                    field.setLength(0)
                }
                ch == '\r' -> {
                    // Handled on \n or standalone \r
                    if (i + 1 >= text.length || text[i + 1] != '\n') {
                        currentRow += field.toString()
                        field.setLength(0)
                        if (currentRow.any { it.isNotBlank() }) rows += currentRow.toList()
                        currentRow.clear()
                    }
                }
                ch == '\n' -> {
                    currentRow += field.toString()
                    field.setLength(0)
                    if (currentRow.any { it.isNotBlank() }) rows += currentRow.toList()
                    currentRow.clear()
                }
                else -> field.append(ch)
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow += field.toString()
            if (currentRow.any { it.isNotBlank() }) rows += currentRow.toList()
        }
        return rows
    }

    private fun copyWithLimit(input: InputStream, target: File, maxBytes: Long): Long {
        var total = 0L
        val buffer = ByteArray(16 * 1024)
        FileOutputStream(target).use { out ->
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                total += read
                if (total > maxBytes) {
                    throw IllegalStateException("Import file exceeds maximum allowed size")
                }
                out.write(buffer, 0, read)
            }
        }
        return total
    }

    private fun readBoundedUtf8(input: InputStream, maxBytes: Long): String {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > maxBytes) {
                throw IllegalStateException("Archive content exceeds maximum allowed size")
            }
            out.write(buffer, 0, read)
        }
        return out.toString(StandardCharsets.UTF_8.name())
    }
}
