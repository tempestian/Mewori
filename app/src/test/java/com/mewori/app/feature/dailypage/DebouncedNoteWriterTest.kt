package com.mewori.app.feature.dailypage

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList

class DebouncedNoteWriterTest {

    @Test
    fun schedule_coalescesRapidKeystrokesIntoSingleWrite() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val writes = CopyOnWriteArrayList<Triple<Long, Int, String>>()
            val writer = DebouncedNoteWriter(
                scope = scope,
                debounceMillis = 80L,
                persist = { epochDay, pageIndex, text ->
                    writes += Triple(epochDay, pageIndex, text)
                },
            )

            writer.schedule(20_500L, 0, "H")
            writer.schedule(20_500L, 0, "He")
            writer.schedule(20_500L, 0, "Hel")
            writer.schedule(20_500L, 0, "Hello")

            delay(180L)
            assertEquals(listOf(Triple(20_500L, 0, "Hello")), writes.toList())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun flushAll_immediatelyPersistsLatestPendingTextWithoutDuplicateTimerWrite() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val writes = CopyOnWriteArrayList<Triple<Long, Int, String>>()
            val writer = DebouncedNoteWriter(
                scope = scope,
                debounceMillis = 500L,
                persist = { epochDay, pageIndex, text ->
                    writes += Triple(epochDay, pageIndex, text)
                },
            )

            writer.schedule(20_500L, 0, "Draft 1")
            writer.schedule(20_500L, 0, "Final main")
            writer.schedule(20_500L, 1, "Final extra")
            assertEquals("Final main", writer.latestPendingText(20_500L, 0))
            assertEquals("Final extra", writer.latestPendingText(20_500L, 1))

            writer.flushAll()?.join()
            assertNull(writer.latestPendingText(20_500L, 0))
            assertEquals(
                listOf(
                    Triple(20_500L, 0, "Final main"),
                    Triple(20_500L, 1, "Final extra"),
                ),
                writes.toList(),
            )

            // Subsequent flush is a no-op and cancelled debounce timer does not fire again
            assertNull(writer.flushAll())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun cancel_dropsPendingWriteForDeletedPage() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val writes = CopyOnWriteArrayList<Triple<Long, Int, String>>()
            val writer = DebouncedNoteWriter(
                scope = scope,
                debounceMillis = 80L,
                persist = { epochDay, pageIndex, text ->
                    writes += Triple(epochDay, pageIndex, text)
                },
            )

            writer.schedule(20_500L, 2, "Will be deleted")
            writer.cancel(20_500L, 2)
            delay(150L)

            assertEquals(emptyList<Triple<Long, Int, String>>(), writes.toList())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun persistImmediately_serializesWritesAndDropsSupersededEntries() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val writes = CopyOnWriteArrayList<String>()
            val writer = DebouncedNoteWriter(
                scope = scope,
                debounceMillis = 120L,
                persist = { _, _, text ->
                    delay(40L)
                    writes += text
                },
            )

            writer.schedule(20_500L, 0, "Stale timer write")
            val j1 = writer.persistImmediately(20_500L, 0, "First immediate")
            val j2 = writer.persistImmediately(20_500L, 0, "Latest immediate")
            j1.join()
            j2.join()
            delay(160L)

            assertEquals("Latest immediate", writes.last())
            assertEquals(false, writes.contains("Stale timer write"))
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun flushAll_waitsForInFlightTimerWriteAndNeverDropsFinalTextOnExit() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val writes = CopyOnWriteArrayList<String>()
            val writer = DebouncedNoteWriter(
                scope = scope,
                debounceMillis = 30L,
                persist = { _, _, text ->
                    delay(60L)
                    writes += text
                },
            )

            writer.schedule(20_500L, 0, "First draft")
            // Let debounce timer fire and start executing persist (60ms)
            delay(45L)
            // Calling flushAll while persist is in-flight must wait until persist completes
            writer.flushAll()?.join()
            assertEquals(listOf("First draft"), writes.toList())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun scheduleRacingWithTimerAndFlush_alwaysPersistsFinalTextWithoutDataLoss() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            repeat(20) { iteration ->
                val writes = CopyOnWriteArrayList<String>()
                val writer = DebouncedNoteWriter(
                    scope = scope,
                    debounceMillis = 15L,
                    persist = { _, _, text ->
                        delay(5L)
                        writes += text
                    },
                )

                val finalText = "Final text on exit #$iteration"
                writer.schedule(20_500L, 0, "Draft A #$iteration")
                delay(14L) // Intentionally collide with debounce timer boundary
                writer.schedule(20_500L, 0, finalText)
                writer.flushAll()?.join()

                assertEquals(finalText, writes.lastOrNull())
            }
        } finally {
            scope.cancel()
        }
    }
}
