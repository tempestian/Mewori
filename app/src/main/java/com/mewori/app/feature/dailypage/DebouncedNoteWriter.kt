package com.mewori.app.feature.dailypage

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class DebouncedNoteWriter(
    private val scope: CoroutineScope,
    private val debounceMillis: Long,
    private val persist: suspend (epochDay: Long, pageIndex: Int, text: String) -> Unit,
) {
    private val lock = Any()
    private val persistMutex = Mutex()
    private val pending = LinkedHashMap<Pair<Long, Int>, Pair<Long, String>>()
    private val jobs = HashMap<Pair<Long, Int>, Job>()
    private val inFlightWrites = LinkedHashSet<Job>()
    private val latestVersion = HashMap<Pair<Long, Int>, Long>()
    private var versionCounter = 0L

    fun schedule(epochDay: Long, pageIndex: Int, text: String) {
        val key = epochDay to pageIndex
        synchronized(lock) {
            val ver = ++versionCounter
            latestVersion[key] = ver
            pending[key] = ver to text
            jobs.remove(key)?.cancel()
            jobs[key] = scope.launch {
                delay(debounceMillis)
                val writeJob = synchronized(lock) {
                    if (!isActive) return@synchronized null
                    val current = pending[key]
                    if (current == null || current.first != ver) return@synchronized null
                    jobs.remove(key)
                    pending.remove(key)
                    launchTrackedWriteLocked(epochDay, pageIndex, current.first, current.second)
                }
                writeJob?.join()
            }
        }
    }

    fun persistImmediately(epochDay: Long, pageIndex: Int, text: String): Job {
        val key = epochDay to pageIndex
        return synchronized(lock) {
            val nextVer = ++versionCounter
            latestVersion[key] = nextVer
            jobs.remove(key)?.cancel()
            pending.remove(key)
            launchTrackedWriteLocked(epochDay, pageIndex, nextVer, text)
        }
    }

    fun cancel(epochDay: Long, pageIndex: Int) {
        val key = epochDay to pageIndex
        synchronized(lock) {
            latestVersion[key] = ++versionCounter
            jobs.remove(key)?.cancel()
            pending.remove(key)
        }
    }

    fun latestPendingText(epochDay: Long, pageIndex: Int): String? {
        return synchronized(lock) { pending[epochDay to pageIndex]?.second }
    }

    fun flushAll(): Job? {
        val snapshot: List<Triple<Pair<Long, Int>, Long, String>>
        val activeInFlight: List<Job>
        synchronized(lock) {
            jobs.values.forEach { it.cancel() }
            jobs.clear()
            snapshot = pending.entries.map { Triple(it.key, it.value.first, it.value.second) }
            pending.clear()
            activeInFlight = inFlightWrites.toList()
        }
        if (snapshot.isEmpty() && activeInFlight.isEmpty()) return null
        return synchronized(lock) {
            val flushJob = scope.launch {
                withContext(NonCancellable) {
                    activeInFlight.forEach { runCatching { it.join() } }
                    snapshot.forEach { (key, ver, text) ->
                        persistIfLatest(key.first, key.second, ver, text)
                    }
                }
            }
            if (snapshot.isNotEmpty()) {
                inFlightWrites.add(flushJob)
                flushJob.invokeOnCompletion {
                    synchronized(lock) { inFlightWrites.remove(flushJob) }
                }
            }
            flushJob
        }
    }

    private fun launchTrackedWriteLocked(
        epochDay: Long,
        pageIndex: Int,
        version: Long,
        text: String,
    ): Job {
        val job = scope.launch {
            withContext(NonCancellable) {
                persistIfLatest(epochDay, pageIndex, version, text)
            }
        }
        inFlightWrites.add(job)
        job.invokeOnCompletion {
            synchronized(lock) { inFlightWrites.remove(job) }
        }
        return job
    }

    private suspend fun persistIfLatest(
        epochDay: Long,
        pageIndex: Int,
        version: Long,
        text: String,
    ) {
        val key = epochDay to pageIndex
        persistMutex.withLock {
            val stillCurrent = synchronized(lock) { latestVersion[key] == version }
            if (!stillCurrent) return
            persist(epochDay, pageIndex, text)
        }
    }
}
