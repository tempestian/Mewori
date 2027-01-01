package com.mewori.app.core.alarm

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class PendingScheduledAlarm(
    val taskId: Long,
    val title: String,
    val notes: String = "",
    val epochDay: Long = 0L,
    val triggerAtMillis: Long,
    val reminderOffset: Int = 0,
)

internal enum class ScheduledAlarmRecoveryAction {
    KEEP_FUTURE,
    CHECK_MISSED,
    DROP_EXPIRED,
}

object PendingAlarmStore {

    private const val PREFS_NAME = "mewori_pending_scheduled_alarms"
    private const val KEY_ENTRIES_JSON = "entries_json_v1"
    private val lock = Any()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun save(context: Context, alarm: PendingScheduledAlarm) {
        synchronized(lock) {
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val current = deserialize(sp.getString(KEY_ENTRIES_JSON, null))
            val updated = upsert(current, alarm)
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

    fun getAll(context: Context): List<PendingScheduledAlarm> {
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

    internal fun serialize(entries: List<PendingScheduledAlarm>): String {
        return runCatching { json.encodeToString(entries) }.getOrDefault("[]")
    }

    internal fun deserialize(raw: String?): List<PendingScheduledAlarm> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<PendingScheduledAlarm>>(raw) }
            .getOrDefault(emptyList())
            .filter { it.triggerAtMillis > 0L }
    }

    internal fun upsert(
        entries: List<PendingScheduledAlarm>,
        alarm: PendingScheduledAlarm,
    ): List<PendingScheduledAlarm> {
        return entries.filterNot { it.taskId == alarm.taskId } + alarm
    }

    internal fun removeByTaskId(
        entries: List<PendingScheduledAlarm>,
        taskId: Long,
    ): List<PendingScheduledAlarm> {
        return entries.filterNot { it.taskId == taskId }
    }

    internal fun applyScheduleUpdate(
        entries: List<PendingScheduledAlarm>,
        taskId: Long,
        alarm: PendingScheduledAlarm?,
    ): List<PendingScheduledAlarm> {
        return if (alarm != null) {
            upsert(entries, alarm)
        } else {
            removeByTaskId(entries, taskId)
        }
    }

    internal fun classifyForRecovery(
        alarm: PendingScheduledAlarm,
        nowMillis: Long,
        maxLookbackMillis: Long = AlarmScheduler.MISSED_ALARM_LOOKBACK_MS,
    ): ScheduledAlarmRecoveryAction {
        if (alarm.triggerAtMillis > nowMillis) {
            return ScheduledAlarmRecoveryAction.KEEP_FUTURE
        }
        val elapsed = nowMillis - alarm.triggerAtMillis
        return if (elapsed <= maxLookbackMillis) {
            ScheduledAlarmRecoveryAction.CHECK_MISSED
        } else {
            ScheduledAlarmRecoveryAction.DROP_EXPIRED
        }
    }
}
