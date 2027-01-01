package com.mewori.app.core.alarm

import android.content.Context
import androidx.core.app.NotificationCompat
import com.mewori.app.core.util.ThemePrefsCache

internal data class AlarmNotificationDisplay(
    val title: String,
    val text: String,
    val visibility: Int,
    val isRedacted: Boolean,
)

internal object AlarmPrivacy {

    fun shouldRedactAlarmContent(context: Context): Boolean {
        return runCatching { ThemePrefsCache.read(context).appLockEnabled }.getOrDefault(false)
    }

    fun resolveActiveDisplay(
        appLockEnabled: Boolean,
        rawTitle: String,
        rawNotes: String,
        fallbackAppName: String,
        defaultText: String,
        lockedTitle: String,
        lockedText: String,
    ): AlarmNotificationDisplay {
        return if (appLockEnabled) {
            AlarmNotificationDisplay(
                title = lockedTitle,
                text = lockedText,
                visibility = NotificationCompat.VISIBILITY_PRIVATE,
                isRedacted = true,
            )
        } else {
            AlarmNotificationDisplay(
                title = rawTitle.ifBlank { fallbackAppName },
                text = rawNotes.ifBlank { defaultText },
                visibility = NotificationCompat.VISIBILITY_PUBLIC,
                isRedacted = false,
            )
        }
    }

    fun resolveMissedDisplay(
        appLockEnabled: Boolean,
        formattedMissedTitle: String,
        rawNotes: String,
        defaultMissedText: String,
        lockedMissedTitle: String,
        lockedMissedText: String,
    ): AlarmNotificationDisplay {
        return if (appLockEnabled) {
            AlarmNotificationDisplay(
                title = lockedMissedTitle,
                text = lockedMissedText,
                visibility = NotificationCompat.VISIBILITY_PRIVATE,
                isRedacted = true,
            )
        } else {
            AlarmNotificationDisplay(
                title = formattedMissedTitle,
                text = rawNotes.ifBlank { defaultMissedText },
                visibility = NotificationCompat.VISIBILITY_PUBLIC,
                isRedacted = false,
            )
        }
    }
}
