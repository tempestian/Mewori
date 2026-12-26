package com.mewori.app.domain.model

enum class AlarmHistoryStatus {
    RINGING,
    MISSED,
    DISMISSED,
    SNOOZED,
}

data class AlarmHistoryItem(
    val id: Long = 0L,
    val taskId: Long,
    val epochDay: Long,
    val title: String,
    val notes: String = "",
    val triggeredAtMillis: Long,
    val status: AlarmHistoryStatus = AlarmHistoryStatus.MISSED,
    val isRead: Boolean = false,
)
