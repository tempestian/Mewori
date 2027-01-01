package com.mewori.app.core.alarm

import com.mewori.app.domain.model.AlarmHistoryStatus
import java.util.concurrent.atomic.AtomicReference

internal data class AlarmPlaybackItem(
    val taskId: Long,
    val title: String,
    val notes: String,
    val epochDay: Long,
    val soundUri: String?,
    val generation: Long,
    @Volatile var historyId: Long = -1L,
    val earlyStatus: AtomicReference<AlarmHistoryStatus?> = AtomicReference(null),
) {
    val dedupKey: Pair<Long, Long>?
        get() = if (taskId != -1L && taskId != 0L) taskId to epochDay else null
}

internal sealed interface AlarmEnqueueResult {
    data class ActivateNow(val item: AlarmPlaybackItem) : AlarmEnqueueResult
    data class Queued(val item: AlarmPlaybackItem, val queuedCount: Int) : AlarmEnqueueResult
    data object DuplicateIgnored : AlarmEnqueueResult
}

internal class AlarmPlaybackQueue {

    private var activeItem: AlarmPlaybackItem? = null
    private val pending = ArrayDeque<AlarmPlaybackItem>()

    val active: AlarmPlaybackItem?
        get() = activeItem

    val queuedCount: Int
        get() = pending.size

    val hasQueued: Boolean
        get() = pending.isNotEmpty()

    fun enqueueOrActivate(item: AlarmPlaybackItem): AlarmEnqueueResult {
        val current = activeItem
        if (current == null) {
            activeItem = item
            return AlarmEnqueueResult.ActivateNow(item)
        }
        val key = item.dedupKey
        if (key != null && (current.dedupKey == key || pending.any { it.dedupKey == key })) {
            return AlarmEnqueueResult.DuplicateIgnored
        }
        pending.addLast(item)
        return AlarmEnqueueResult.Queued(item = item, queuedCount = pending.size)
    }

    fun completeActive(): Pair<AlarmPlaybackItem?, AlarmPlaybackItem?> {
        val completed = activeItem
        val next = if (pending.isNotEmpty()) pending.removeFirst() else null
        activeItem = next
        return completed to next
    }

    fun drainAll(): Pair<AlarmPlaybackItem?, List<AlarmPlaybackItem>> {
        val current = activeItem
        val remaining = pending.toList()
        activeItem = null
        pending.clear()
        return current to remaining
    }
}
