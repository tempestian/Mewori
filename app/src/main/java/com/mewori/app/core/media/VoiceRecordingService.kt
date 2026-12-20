package com.mewori.app.core.media

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.mewori.app.R
import com.mewori.app.core.util.AppLocaleManager
import com.mewori.app.domain.model.VoiceNoteItem
import com.mewori.app.domain.repository.VoiceNoteRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

data class ActiveVoiceRecording(
    val epochDay: Long,
    val pageIndex: Int,
)

/** Process-wide view of the recording held by [VoiceRecordingService], observed by the screens. */
object VoiceRecordingSession {
    private val _active = MutableStateFlow<ActiveVoiceRecording?>(null)
    val active: StateFlow<ActiveVoiceRecording?> = _active.asStateFlow()

    internal fun update(value: ActiveVoiceRecording?) {
        _active.value = value
    }
}

/**
 * Owns microphone recording in a `microphone` foreground service so it keeps running when the
 * screen turns off or the app goes to the background, and saves the voice note itself on stop.
 */
@AndroidEntryPoint
class VoiceRecordingService : Service() {

    @Inject
    lateinit var voiceNoteRepository: VoiceNoteRepository

    private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var saving = false
    private val recorder by lazy { VoiceNoteRecorder(this) }
    private var current: ActiveVoiceRecording? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> handleStart(
                epochDay = intent.getLongExtra(EXTRA_EPOCH_DAY, 0L),
                pageIndex = intent.getIntExtra(EXTRA_PAGE_INDEX, 0),
            )
            ACTION_STOP -> handleStop()
            else -> if (current == null && !saving) stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun handleStart(epochDay: Long, pageIndex: Int) {
        if (current != null || saving) return
        ensureChannel()
        val inForeground = runCatching {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                buildNotification(),
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                } else {
                    0
                },
            )
        }.isSuccess
        if (!inForeground || !recorder.startRecording(epochDay)) {
            shutdown()
            return
        }
        current = ActiveVoiceRecording(epochDay, pageIndex)
        VoiceRecordingSession.update(current)
    }

    private fun handleStop() {
        if (!saving && current == null) shutdown() else finishAndPersist()
    }

    /** Stops the recorder and saves the result; never discards a recording that produced a file. */
    private fun finishAndPersist() {
        val recording = current ?: return
        current = null
        VoiceRecordingSession.update(null)
        val result = recorder.stopRecording() ?: return shutdown()
        val timeLabel = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
        val item = VoiceNoteItem(
            epochDay = recording.epochDay,
            pageIndex = recording.pageIndex,
            title = getString(R.string.voice_note_default_title, timeLabel),
            filePath = result.filePath,
            durationMillis = result.durationMillis,
        )
        saving = true
        persistScope.launch {
            try {
                voiceNoteRepository.addVoiceNote(item)
            } catch (error: Exception) {
                android.util.Log.e("VoiceRecordingService", "Could not save voice note", error)
            } finally {
                saving = false
                shutdown()
            }
        }
    }

    private fun shutdown() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        finishAndPersist()
        super.onDestroy()
    }

    private fun ensureChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.channel_voice_recording_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.channel_voice_recording_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): android.app.Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_mic_notification)
            .setContentTitle(getString(R.string.voice_recording_notification_title))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setUsesChronometer(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openAppIntent())
            .addAction(0, getString(R.string.voice_note_stop), serviceIntent(ACTION_STOP, REQUEST_STOP))
            .build()
    }

    private fun serviceIntent(action: String, requestCode: Int): PendingIntent = PendingIntent.getService(
        this,
        requestCode,
        Intent(this, VoiceRecordingService::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun openAppIntent(): PendingIntent? {
        val launch = packageManager.getLaunchIntentForPackage(packageName) ?: return null
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return PendingIntent.getActivity(
            this,
            REQUEST_OPEN,
            launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        private const val ACTION_START = "com.mewori.app.voice.START"
        private const val ACTION_STOP = "com.mewori.app.voice.STOP"
        private const val EXTRA_EPOCH_DAY = "epoch_day"
        private const val EXTRA_PAGE_INDEX = "page_index"
        private const val CHANNEL_ID = "mewori_voice_recording_channel"
        private const val NOTIFICATION_ID = 7301
        private const val REQUEST_STOP = 7302
        private const val REQUEST_OPEN = 7303

        /** Must be called while the app is in the foreground and RECORD_AUDIO is granted. */
        fun start(context: Context, epochDay: Long, pageIndex: Int) {
            val intent = Intent(context, VoiceRecordingService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_EPOCH_DAY, epochDay)
                .putExtra(EXTRA_PAGE_INDEX, pageIndex)
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun stop(context: Context) {
            if (VoiceRecordingSession.active.value == null) return
            val intent = Intent(context, VoiceRecordingService::class.java).setAction(ACTION_STOP)
            runCatching { context.startService(intent) }
        }
    }
}
