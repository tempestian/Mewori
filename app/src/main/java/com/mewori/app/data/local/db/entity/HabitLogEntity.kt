package com.mewori.app.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index

@Entity(
    tableName = "habit_logs",
    primaryKeys = ["habit_id", "epoch_day"],
    indices = [
        Index(value = ["epoch_day"]),
        Index(value = ["habit_id"]),
    ],
)
data class HabitLogEntity(
    @ColumnInfo(name = "habit_id")
    val habitId: Long,
    @ColumnInfo(name = "epoch_day")
    val epochDay: Long,
    @ColumnInfo(name = "status")
    val status: String = "NOT_DONE",
    @ColumnInfo(name = "value")
    val value: Double = 0.0,
    @ColumnInfo(name = "custom_state_label")
    val customStateLabel: String? = null,
    @ColumnInfo(name = "note")
    val note: String = "",
    @ColumnInfo(name = "updated_at_millis")
    val updatedAtMillis: Long = System.currentTimeMillis(),
)
