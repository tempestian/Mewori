package com.mewori.app.core.alarm

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class PendingSnooze(
    val taskId: Long,
    val title: String,
    val notes: String = "",
    val epochDay: Long = 0L,
    val soundUri: String? = null,
    val triggerAtMillis: Long,
)

internal enum class SnoozeRecoveryAction {
    RESCHEDULE,
    MARK_MISSED,
    DROP_EXPIRED,
}

object PendingSnoozeStore {

    private const val PREFS_NAME = "mewori_pending_snoozes"
    private const val KEY_ENTRIES_JSON = "entries_json_v1"
    private val lock = Any()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun save(context: Context, snooze: PendingSnooze) {
        synchronized(lock) {
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val current = deserialize(sp.getString(KEY_ENTRIES_JSON, null))
            val updated = upsert(current, snooze)
            sp.edit().putString(KEY_ENTRIES_JSON, serialize(updated)).commit()
        }
    }

    fun remove(context: Context, taskId: Long) {
        synchronized(lock) {
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = sp.getString(KEY_ENTRIES_JSON, null) ?: return
            val current = deserialize(raw)
            val updated = removeByTaskId(current, taskId)
            if (updated.size != current.size) {
                sp.edit().putString(KEY_ENTRIES_JSON, serialize(updated)).commit()
            }
        }
    }

    fun getAll(context: Context): List<PendingSnooze> {
        synchronized(lock) {
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return deserialize(sp.getString(KEY_ENTRIES_JSON, null))
        }
    }

    fun clearAll(context: Context) {
        synchronized(lock) {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_ENTRIES_JSON)
                .commit()
        }
    }

    internal fun serialize(entries: List<PendingSnooze>): String {
        return runCatching { json.encodeToString(entries) }.getOrDefault("[]")
    }

    internal fun deserialize(raw: String?): List<PendingSnooze> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<PendingSnooze>>(raw) }
            .getOrDefault(emptyList())
            .filter { it.triggerAtMillis > 0L }
    }

    internal fun upsert(entries: List<PendingSnooze>, snooze: PendingSnooze): List<PendingSnooze> {
        return entries.filterNot { it.taskId == snooze.taskId } + snooze
    }

    internal fun removeByTaskId(entries: List<PendingSnooze>, taskId: Long): List<PendingSnooze> {
        return entries.filterNot { it.taskId == taskId }
    }

    internal fun classifyForRecovery(
        snooze: PendingSnooze,
        nowMillis: Long,
        maxLookbackMillis: Long = AlarmScheduler.MISSED_ALARM_LOOKBACK_MS,
    ): SnoozeRecoveryAction {
        if (snooze.triggerAtMillis > nowMillis) {
            return SnoozeRecoveryAction.RESCHEDULE
        }
        val elapsed = nowMillis - snooze.triggerAtMillis
        return if (elapsed <= maxLookbackMillis) {
            SnoozeRecoveryAction.MARK_MISSED
        } else {
            SnoozeRecoveryAction.DROP_EXPIRED
        }
    }
}
