package com.mewori.app.core.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import androidx.core.app.NotificationCompat
import com.mewori.app.MainActivity
import com.mewori.app.R
import com.mewori.app.core.util.AppLocaleManager

object AlarmNotificationChannels {
    private const val LEGACY_ALARM_CHANNEL_ID = "mewori_alarm_channel"
    private const val LEGACY_ALARM_CHANNEL_V2_ID = "mewori_alarm_channel_v2"
    private const val LEGACY_MISSED_ALARM_CHANNEL_ID = "mewori_missed_alarm_channel"
    const val ALARM_CHANNEL_ID = "mewori_alarm_channel_v3"
    const val MISSED_ALARM_CHANNEL_ID = "mewori_missed_alarm_channel_v2"
    private const val MISSED_NOTIFICATION_BASE_ID = 10_000

    fun createAll(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        runCatching { manager.deleteNotificationChannel(LEGACY_ALARM_CHANNEL_ID) }
        runCatching { manager.deleteNotificationChannel(LEGACY_ALARM_CHANNEL_V2_ID) }
        runCatching { manager.deleteNotificationChannel(LEGACY_MISSED_ALARM_CHANNEL_ID) }

        val alarmAudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        // Leave channel lockscreenVisibility at default (VISIBILITY_NO_OVERRIDE) so each
        // notification's VISIBILITY_PRIVATE (when App Lock is on) or VISIBILITY_PUBLIC is honored.
        val alarmChannel = NotificationChannel(
            ALARM_CHANNEL_ID,
            context.getString(R.string.channel_alarms_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.channel_alarms_desc)
            setSound(null, alarmAudioAttributes)
            enableVibration(false)
            setBypassDnd(true)
        }

        val missedChannel = NotificationChannel(
            MISSED_ALARM_CHANNEL_ID,
            context.getString(R.string.channel_missed_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.channel_missed_desc)
        }

        manager.createNotificationChannel(alarmChannel)
        manager.createNotificationChannel(missedChannel)
    }

    fun postMissedAlarmNotification(
        context: Context,
        taskId: Long,
        title: String,
        notes: String,
    ) {
        createAll(context)
        val localizedContext = AppLocaleManager.wrapForWidgets(context)
        val safeTitle = title.ifBlank { localizedContext.getString(R.string.app_name) }
        val notificationId = MISSED_NOTIFICATION_BASE_ID + AlarmScheduler.notificationBucketOffset(taskId)
        val display = AlarmPrivacy.resolveMissedDisplay(
            appLockEnabled = AlarmPrivacy.shouldRedactAlarmContent(context),
            formattedMissedTitle = localizedContext.getString(R.string.alarm_missed_notification_title, safeTitle),
            rawNotes = notes,
            defaultMissedText = localizedContext.getString(R.string.alarm_missed_notification_text),
            lockedMissedTitle = localizedContext.getString(R.string.alarm_missed_locked_notification_title),
            lockedMissedText = localizedContext.getString(R.string.alarm_missed_locked_notification_text),
        )

        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, MISSED_ALARM_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_alarm_notification)
            .setContentTitle(display.title)
            .setContentText(display.text)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(display.visibility)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)

        if (display.isRedacted) {
            val publicVersion = NotificationCompat.Builder(context, MISSED_ALARM_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_alarm_notification)
                .setContentTitle(display.title)
                .setContentText(display.text)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .build()
            builder.setPublicVersion(publicVersion)
        }

        runCatching {
            context.getSystemService(NotificationManager::class.java)?.notify(notificationId, builder.build())
        }
    }

    fun cancelMissedAlarmNotification(context: Context, taskId: Long) {
        val notificationId = MISSED_NOTIFICATION_BASE_ID + AlarmScheduler.notificationBucketOffset(taskId)
        runCatching {
            context.getSystemService(NotificationManager::class.java)?.cancel(notificationId)
        }
    }
}
