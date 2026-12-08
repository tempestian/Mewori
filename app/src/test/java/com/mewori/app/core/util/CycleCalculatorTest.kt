package com.mewori.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CycleCalculatorTest {

    @Test
    fun fertileWindow_matchesCurrentStatusExactlyFor28DayCycle() {
        val lastStart = LocalDate.of(2026, 1, 1)
        val lastStartEpoch = lastStart.toEpochDay()
        val cycleLen = 28
        val duration = 5

        val predictedFertile = CycleCalculator.predictedFertileEpochDaysInRange(
            lastStartEpochDay = lastStartEpoch,
            cycleLengthDays = cycleLen,
            rangeStartEpochDay = lastStartEpoch,
            rangeEndEpochDay = lastStartEpoch + cycleLen - 1,
            periodDurationDays = duration,
        )

        val statusFertile = (0 until cycleLen)
            .map { lastStart.plusDays(it.toLong()) }
            .filter { day ->
                CycleCalculator.currentStatus(lastStartEpoch, cycleLen, duration, day)?.phase == CyclePhase.FERTILE
            }
            .map { it.toEpochDay() }
            .toSet()

        assertEquals(statusFertile, predictedFertile)
        assertEquals(6, predictedFertile.size)
    }

    @Test
    fun fertileWindow_respectsPeriodDurationForShortCycle() {
        val lastStart = LocalDate.of(2026, 3, 1)
        val lastStartEpoch = lastStart.toEpochDay()
        val cycleLen = 21
        val duration = 7

        val predictedFertile = CycleCalculator.predictedFertileEpochDaysInRange(
            lastStartEpochDay = lastStartEpoch,
            cycleLengthDays = cycleLen,
            rangeStartEpochDay = lastStartEpoch,
            rangeEndEpochDay = lastStartEpoch + cycleLen - 1,
            periodDurationDays = duration,
        )

        val statusFertile = (0 until cycleLen)
            .map { lastStart.plusDays(it.toLong()) }
            .filter { day ->
                CycleCalculator.currentStatus(lastStartEpoch, cycleLen, duration, day)?.phase == CyclePhase.FERTILE
            }
            .map { it.toEpochDay() }
            .toSet()

        assertEquals(statusFertile, predictedFertile)
    }

    @Test
    fun predictions_workBeyond120CyclesWithoutReturningPastWindows() {
        val lastStart = LocalDate.of(2010, 1, 1)
        val fromDate = LocalDate.of(2026, 6, 1)

        val windows = CycleCalculator.upcomingPredictedWindows(
            lastStartEpochDay = lastStart.toEpochDay(),
            cycleLengthDays = 28,
            periodDurationDays = 5,
            fromDate = fromDate,
            count = 3,
        )

        assertEquals(3, windows.size)
        assertTrue(windows.first().endEpochDay >= fromDate.toEpochDay())

        val rangeStart = fromDate.toEpochDay()
        val rangeEnd = fromDate.plusDays(40).toEpochDay()
        val periods = CycleCalculator.predictedPeriodEpochDaysInRange(
            lastStartEpochDay = lastStart.toEpochDay(),
            cycleLengthDays = 28,
            periodDurationDays = 5,
            rangeStartEpochDay = rangeStart,
            rangeEndEpochDay = rangeEnd,
        )
        val fertiles = CycleCalculator.predictedFertileEpochDaysInRange(
            lastStartEpochDay = lastStart.toEpochDay(),
            cycleLengthDays = 28,
            rangeStartEpochDay = rangeStart,
            rangeEndEpochDay = rangeEnd,
            periodDurationDays = 5,
        )
        assertTrue(periods.isNotEmpty())
        assertTrue(fertiles.isNotEmpty())
    }
}
