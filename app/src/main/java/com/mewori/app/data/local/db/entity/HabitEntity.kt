package com.mewori.app.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "habits",
    indices = [Index(value = ["is_archived", "sort_order"])],
)
data class HabitEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "notes")
    val notes: String = "",
    @ColumnInfo(name = "habit_type")
    val habitType: String = "YES_NO",
    @ColumnInfo(name = "target_type")
    val targetType: String = "AT_LEAST",
    @ColumnInfo(name = "target_value")
    val targetValue: Double = 1.0,
    @ColumnInfo(name = "unit")
    val unit: String = "",
    @ColumnInfo(name = "step_value")
    val stepValue: Double = 1.0,
    @ColumnInfo(name = "start_epoch_day")
    val startEpochDay: Long,
    @ColumnInfo(name = "repeat_rule")
    val repeatRule: String = "DAILY",
    @ColumnInfo(name = "repeat_days_mask")
    val repeatDaysMask: Int = 0,
    @ColumnInfo(name = "frequency_mode")
    val frequencyMode: String = "FIXED_SCHEDULE",
    @ColumnInfo(name = "frequency_target_count")
    val frequencyTargetCount: Int = 3,
    @ColumnInfo(name = "color_argb")
    val colorArgb: Long? = null,
    @ColumnInfo(name = "custom_states_json")
    val customStatesJson: String = "[]",
    @ColumnInfo(name = "alarm_enabled")
    val alarmEnabled: Boolean = false,
    @ColumnInfo(name = "alarm_hour")
    val alarmHour: Int? = null,
    @ColumnInfo(name = "alarm_minute")
    val alarmMinute: Int? = null,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,
    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean = false,
    @ColumnInfo(name = "created_at_millis")
    val createdAtMillis: Long = System.currentTimeMillis(),
)
