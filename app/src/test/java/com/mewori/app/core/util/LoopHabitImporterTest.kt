package com.mewori.app.core.util

import com.mewori.app.domain.model.HabitFrequencyMode
import com.mewori.app.domain.model.HabitItem
import com.mewori.app.domain.model.HabitLogStatus
import com.mewori.app.domain.model.HabitTargetType
import com.mewori.app.domain.model.HabitType
import com.mewori.app.domain.model.SpecialDayRepeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class LoopHabitImporterTest {

    @Test
    fun parseCsvZip_importsBooleanAndCountableHabitsWithCheckmarksAndSkips() {
        val habitsCsv = """
            Position,Name,Question,Description,NumRepetitions,Interval,Color,Type,TargetValue,Unit
            1,Meditate,"Did you meditate?",Morning mindfulness,1,1,#388E3C,YES_NO,1,
            2,Read Books,"How many pages?",Before sleep,1,1,#1976D2,NUMERICAL,20,pages
            3,Weekly Review,"Review week?",,1,7,#8E24AA,YES_NO,1,
        """.trimIndent()

        val checkmarksCsv = """
            Date,Meditate,Read Books,Weekly Review
            2026-06-10,YES_MANUAL,25,YES_MANUAL
            2026-06-11,SKIP,10,NO
            2026-06-12,2,20,UNKNOWN
        """.trimIndent()

        val zipBytes = ByteArrayOutputStream().use { bos ->
            ZipOutputStream(bos).use { zos ->
                zos.putNextEntry(ZipEntry("Habits.csv"))
                zos.write(habitsCsv.toByteArray())
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("Checkmarks.csv"))
                zos.write(checkmarksCsv.toByteArray())
                zos.closeEntry()
            }
            bos.toByteArray()
        }

        val payload = LoopHabitImporter.parseCsvZip(ByteArrayInputStream(zipBytes))
        assertEquals(3, payload.habitsWithLogs.size)

        val (meditate, meditateLogs) = payload.habitsWithLogs[0]
        assertEquals("Meditate", meditate.title)
        assertEquals(HabitType.YES_NO, meditate.habitType)
        assertEquals(SpecialDayRepeat.DAILY, meditate.repeatRule)
        assertEquals(3, meditateLogs.size)
        assertEquals(HabitLogStatus.DONE, meditateLogs[0].status)
        assertEquals(HabitLogStatus.SKIPPED, meditateLogs[1].status)
        assertEquals(HabitLogStatus.DONE, meditateLogs[2].status)
        assertEquals(LocalDate.of(2026, 6, 10).toEpochDay(), meditate.startEpochDay)

        val (read, readLogs) = payload.habitsWithLogs[1]
        assertEquals("Read Books", read.title)
        assertEquals(HabitType.COUNTABLE, read.habitType)
        assertEquals(20.0, read.targetValue, 0.001)
        assertEquals("pages", read.unit)
        assertEquals(3, readLogs.size)
        assertEquals(HabitLogStatus.DONE, readLogs[0].status)
        assertEquals(25.0, readLogs[0].value, 0.001)
        assertEquals(HabitLogStatus.NOT_DONE, readLogs[1].status)
        assertEquals(10.0, readLogs[1].value, 0.001)
        assertEquals(HabitLogStatus.DONE, readLogs[2].status)

        val (weekly, weeklyLogs) = payload.habitsWithLogs[2]
        assertEquals(SpecialDayRepeat.WEEKLY, weekly.repeatRule)
        assertEquals(1, weeklyLogs.size)
    }

    @Test
    fun mapLoopRepetitionValue_scalesNumericalValuesBy1000AndMapsSkips() {
        val countable = HabitItem(
            title = "Water",
            habitType = HabitType.COUNTABLE,
            targetValue = 8.0,
            unit = "glasses",
        )
        val epoch = LocalDate.of(2026, 6, 15).toEpochDay()

        val doneLog = LoopHabitImporter.mapLoopRepetitionValue(countable, epoch, 8500)
        assertNotNull(doneLog)
        assertEquals(HabitLogStatus.DONE, doneLog!!.status)
        assertEquals(8.5, doneLog.value, 0.001)

        val partialLog = LoopHabitImporter.mapLoopRepetitionValue(countable, epoch, 3000)
        assertNotNull(partialLog)
        assertEquals(HabitLogStatus.NOT_DONE, partialLog!!.status)
        assertEquals(3.0, partialLog.value, 0.001)

        val skipLog = LoopHabitImporter.mapLoopRepetitionValue(countable, epoch, -3)
        assertNotNull(skipLog)
        assertEquals(HabitLogStatus.SKIPPED, skipLog!!.status)

        assertNull(LoopHabitImporter.mapLoopRepetitionValue(countable, epoch, 0))
    }

    @Test
    fun mapFrequencyToRepeatRule_mapsIntervalsAccurately() {
        assertEquals(SpecialDayRepeat.DAILY, LoopHabitImporter.mapFrequencyToRepeatRule(1, 1))
        assertEquals(SpecialDayRepeat.WEEKLY, LoopHabitImporter.mapFrequencyToRepeatRule(3, 7))
        assertEquals(SpecialDayRepeat.MONTHLY, LoopHabitImporter.mapFrequencyToRepeatRule(1, 30))
        assertEquals(SpecialDayRepeat.YEARLY, LoopHabitImporter.mapFrequencyToRepeatRule(1, 365))

        val (_, flexWeekMode, flexWeekCount) = LoopHabitImporter.mapLoopFrequency(3, 7)
        assertEquals(HabitFrequencyMode.FLEXIBLE_WEEKLY, flexWeekMode)
        assertEquals(3, flexWeekCount)

        val (_, flexMonthMode, flexMonthCount) = LoopHabitImporter.mapLoopFrequency(5, 30)
        assertEquals(HabitFrequencyMode.FLEXIBLE_MONTHLY, flexMonthMode)
        assertEquals(5, flexMonthCount)
    }

    @Test
    fun parseCsvRows_handlesQuotedCommasAndEscapedQuotes() {
        val rows = LoopHabitImporter.parseCsvRows(
            "Name,Notes\n\"Read, Learn\",\"She said \"\"hello\"\"\"\n",
        )
        assertEquals(2, rows.size)
        assertEquals("Read, Learn", rows[1][0])
        assertEquals("She said \"hello\"", rows[1][1])
    }

    @Test
    fun mapLoopRepetitionValue_handlesAtMostZeroAndOverLimitAndIgnoresYesAuto() {
        val epoch = LocalDate.of(2026, 6, 15).toEpochDay()
        val atMost = HabitItem(
            title = "Coffee",
            habitType = HabitType.COUNTABLE,
            targetType = HabitTargetType.AT_MOST,
            targetValue = 2.0,
            unit = "cups",
        )

        val zeroLog = LoopHabitImporter.mapLoopRepetitionValue(atMost, epoch, 0)
        assertNotNull(zeroLog)
        assertEquals(HabitLogStatus.DONE, zeroLog!!.status)
        assertEquals(0.0, zeroLog.value, 0.001)

        val underLimit = LoopHabitImporter.mapLoopRepetitionValue(atMost, epoch, 1000)
        assertEquals(HabitLogStatus.DONE, underLimit!!.status)
        assertEquals(1.0, underLimit.value, 0.001)

        val overLimit = LoopHabitImporter.mapLoopRepetitionValue(atMost, epoch, 5000)
        assertEquals(HabitLogStatus.NOT_DONE, overLimit!!.status)
        assertEquals(5.0, overLimit.value, 0.001)

        val yesNo = HabitItem(title = "Run", habitType = HabitType.YES_NO)
        assertNull(LoopHabitImporter.mapLoopRepetitionValue(yesNo, epoch, 1)) // YES_AUTO ignored
        assertEquals(HabitLogStatus.DONE, LoopHabitImporter.mapLoopRepetitionValue(yesNo, epoch, 2)!!.status)
    }

    @Test
    fun parseCsvZip_handlesWrapperFolderAtMostConsistent1000xScaleAndFractionalValues() {
        val habitsCsv = """
            Position,Name,Question,Description,NumRepetitions,Interval,Color,Type,TargetType,TargetValue,Unit
            1,Coffee,"Limit coffee?",,1,1,#795548,NUMERICAL,AT_MOST,2,cups
            2,ReadPages,"Pages?",,1,1,#1976D2,NUMERICAL,AT_LEAST,100,pages
            3,Study,"Hours?",,1,1,#388E3C,NUMERICAL,AT_LEAST,0.5,h
            4,Gym,"Workout?",,3,7,#D32F2F,YES_NO,,1,
        """.trimIndent()

        val checkmarksCsv = """
            Date,Coffee,ReadPages,Study,Gym
            2026-06-10,0,100000,0.5,YES_MANUAL
            2026-06-11,5,4000,1.5,YES_AUTO
        """.trimIndent()

        val zipBytes = ByteArrayOutputStream().use { bos ->
            ZipOutputStream(bos).use { zos ->
                zos.putNextEntry(ZipEntry("Loop Habits CSV 2026-06-15/Habits.csv"))
                zos.write(habitsCsv.toByteArray())
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("Loop Habits CSV 2026-06-15/Checkmarks.csv"))
                zos.write(checkmarksCsv.toByteArray())
                zos.closeEntry()
            }
            bos.toByteArray()
        }

        val payload = LoopHabitImporter.parseCsvZip(ByteArrayInputStream(zipBytes))
        assertEquals(4, payload.habitsWithLogs.size)

        val (coffee, coffeeLogs) = payload.habitsWithLogs[0]
        assertEquals(HabitTargetType.AT_MOST, coffee.targetType)
        assertEquals(2, coffeeLogs.size)
        assertEquals(HabitLogStatus.DONE, coffeeLogs[0].status)
        assertEquals(0.0, coffeeLogs[0].value, 0.001)
        assertEquals(HabitLogStatus.NOT_DONE, coffeeLogs[1].status)
        assertEquals(5.0, coffeeLogs[1].value, 0.001)

        val (_, readLogs) = payload.habitsWithLogs[1]
        assertEquals(2, readLogs.size)
        assertEquals(100.0, readLogs[0].value, 0.001)
        assertEquals(HabitLogStatus.DONE, readLogs[0].status)
        assertEquals(4.0, readLogs[1].value, 0.001)
        assertEquals(HabitLogStatus.NOT_DONE, readLogs[1].status)

        val (study, studyLogs) = payload.habitsWithLogs[2]
        assertEquals(0.5, study.targetValue, 0.001)
        assertEquals(2, studyLogs.size)
        assertEquals(HabitLogStatus.DONE, studyLogs[0].status)
        assertEquals(1.5, studyLogs[1].value, 0.001)

        val (_, gymLogs) = payload.habitsWithLogs[3]
        assertEquals(1, gymLogs.size) // YES_AUTO must not inflate completions
    }
}
