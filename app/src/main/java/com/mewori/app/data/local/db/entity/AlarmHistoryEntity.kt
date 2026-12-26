package com.mewori.app.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "alarm_history",
    indices = [Index(value = ["triggered_at_millis"])],
)
data class AlarmHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "task_id")
    val taskId: Long,
    @ColumnInfo(name = "epoch_day")
    val epochDay: Long,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "notes")
    val notes: String = "",
    @ColumnInfo(name = "triggered_at_millis")
    val triggeredAtMillis: Long,
    @ColumnInfo(name = "status")
    val status: String = STATUS_MISSED,
    @ColumnInfo(name = "is_read")
    val isRead: Boolean = false,
) {
    companion object {
        const val STATUS_RINGING = "RINGING"
        const val STATUS_MISSED = "MISSED"
        const val STATUS_DISMISSED = "DISMISSED"
        const val STATUS_SNOOZED = "SNOOZED"
    }
}
