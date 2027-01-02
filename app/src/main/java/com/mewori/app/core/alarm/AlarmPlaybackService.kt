package com.mewori.app.core.alarm

import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.mewori.app.R
import com.mewori.app.core.media.VoicePlaybackService
import com.mewori.app.core.media.VoiceRecordingService
import com.mewori.app.core.util.AppLocaleManager
import com.mewori.app.core.util.ThemePrefsCache
import com.mewori.app.domain.model.AlarmHistoryStatus
import com.mewori.app.domain.repository.AlarmHistoryRepository
import com.mewori.app.feature.alarm.AlarmAlertActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject

@AndroidEntryPoint
class AlarmPlaybackService : Service() {

    @Inject
    lateinit var alarmHistoryRepository: AlarmHistoryRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeGeneration = AtomicLong(0L)
    private val queue = AlarmPlaybackQueue()
    private var mediaPlayer: MediaPlayer? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    @Volatile
    private var isDestroyed = false
    private var lastStartId: Int = -1
    private val timeoutHandler = Handler(Looper.getMainLooper())
    private val autoStopRunnable = Runnable {
        handleActiveAlarmTimeout()
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        VoiceRecordingService.stop(this)
        VoicePlaybackService.stop(this)
        isDestroyed = false
        lastStartId = startId
        activeInstance = this
        isRunning = true

        val taskId = intent?.getLongExtra(AlarmExtras.EXTRA_TASK_ID, -1L) ?: -1L
        val title = intent?.getStringExtra(AlarmExtras.EXTRA_TASK_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: getString(R.string.app_name)
        val notes = intent?.getStringExtra(AlarmExtras.EXTRA_TASK_NOTES).orEmpty()
        val epochDay = intent?.getLongExtra(AlarmExtras.EXTRA_EPOCH_DAY, 0L) ?: 0L
        val soundUriString = intent?.getStringExtra(AlarmExtras.EXTRA_SOUND_URI)
        val item = AlarmPlaybackItem(
            taskId = taskId,
            title = title,
            notes = notes,
            epochDay = epochDay,
            soundUri = soundUriString,
            generation = activeGeneration.incrementAndGet(),
        )

        when (val result = queue.enqueueOrActivate(item)) {
            is AlarmEnqueueResult.ActivateNow -> {
                acquireWakeLock()
                val initialNotification = buildAlarmNotification(
                    item = item,
                    queuedCount = queue.queuedCount,
                    isUpdate = false,
                )
                val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                } else {
                    0
                }
                val foregroundStarted = runCatching {
                    ServiceCompat.startForeground(this, FOREGROUND_NOTIFICATION_ID, initialNotification, serviceType)
                    true
                }.getOrDefault(false)
                if (!foregroundStarted) {
                    queue.completeActive()
                    isRunning = false
                    activeInstance = null
                    currentSnapshot = null
                    releaseWakeLock()
                    val appContext = applicationContext
                    AlarmNotificationChannels.postMissedAlarmNotification(
                        context = appContext,
                        taskId = taskId,
                        title = title,
                        notes = notes,
                    )
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        runCatching {
                            alarmHistoryRepository.recordMissedAlarm(
                                taskId = taskId,
                                epochDay = epochDay,
                                title = title,
                                notes = notes,
                                triggeredAtMillis = System.currentTimeMillis(),
                            )
                        }
                    }
                    stopSelf(startId)
                    return START_NOT_STICKY
                }
                activateItemPlayback(item = item, alreadyStartedForeground = true)
            }

            is AlarmEnqueueResult.Queued -> {
                val active = queue.active
                if (active != null) {
                    currentSnapshot = ActiveAlarmSnapshot(active, result.queuedCount)
                    val refreshedNotification = buildAlarmNotification(
                        item = active,
                        queuedCount = result.queuedCount,
                        isUpdate = true,
                    )
                    runCatching {
                        getSystemService(NotificationManager::class.java)
                            ?.notify(FOREGROUND_NOTIFICATION_ID, refreshedNotification)
                    }
                    broadcastAlarmUpdated(active, result.queuedCount)
                }
            }

            AlarmEnqueueResult.DuplicateIgnored -> {
                // Already ringing or queued for this exact alarm.
            }
        }

        return START_NOT_STICKY
    }

    private fun activateItemPlayback(
        item: AlarmPlaybackItem,
        alreadyStartedForeground: Boolean,
    ) {
        currentHistoryId = item.historyId
        currentSnapshot = ActiveAlarmSnapshot(item, queue.queuedCount)
        acquireWakeLock()

        if (!alreadyStartedForeground) {
            val notification = buildAlarmNotification(
                item = item,
                queuedCount = queue.queuedCount,
                isUpdate = false,
            )
            runCatching {
                getSystemService(NotificationManager::class.java)
                    ?.notify(FOREGROUND_NOTIFICATION_ID, notification)
            }
        }
        broadcastAlarmUpdated(item, queue.queuedCount)

        serviceScope.launch {
            withContext(NonCancellable) {
                val historyId = runCatching {
                    alarmHistoryRepository.recordTriggeredAlarm(
                        taskId = item.taskId,
                        epochDay = item.epochDay,
                        title = item.title,
                        notes = item.notes,
                    )
                }.getOrDefault(-1L)
                if (historyId <= 0L) return@withContext
                val resolvedEarlyStatus = withContext(Dispatchers.Main.immediate) {
                    item.historyId = historyId
                    val early = item.earlyStatus.getAndSet(null)
                    if (early != null) {
                        return@withContext early
                    }
                    if (isDestroyed || queue.active?.generation != item.generation) {
                        return@withContext AlarmHistoryStatus.MISSED
                    }
                    currentHistoryId = historyId
                    currentSnapshot = ActiveAlarmSnapshot(item, queue.queuedCount)
                    val updatedNotification = buildAlarmNotification(
                        item = item,
                        queuedCount = queue.queuedCount,
                        isUpdate = true,
                    )
                    runCatching {
                        getSystemService(NotificationManager::class.java)
                            ?.notify(FOREGROUND_NOTIFICATION_ID, updatedNotification)
                    }
                    broadcastAlarmUpdated(item, queue.queuedCount)
                    null
                }
                if (resolvedEarlyStatus != null) {
                    runCatching {
                        alarmHistoryRepository.updateStatus(historyId, resolvedEarlyStatus)
                    }
                }
            }
        }

        startAlarmSound(item.soundUri)
        startVibration()

        timeoutHandler.removeCallbacks(autoStopRunnable)
        timeoutHandler.postDelayed(autoStopRunnable, AUTO_STOP_TIMEOUT_MS)
    }

    private fun handleActiveAlarmTimeout() {
        val (timedOut, next) = queue.completeActive()
        if (timedOut != null) {
            val missedId = timedOut.historyId.takeIf { it > 0L } ?: currentHistoryId
            if (missedId <= 0L) {
                timedOut.earlyStatus.set(AlarmHistoryStatus.MISSED)
            }
            if (currentHistoryId == missedId) {
                currentHistoryId = -1L
            }
            val appContext = applicationContext
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                if (missedId > 0L) {
                    runCatching {
                        alarmHistoryRepository.updateStatus(missedId, AlarmHistoryStatus.MISSED)
                    }
                }
                AlarmNotificationChannels.postMissedAlarmNotification(
                    context = appContext,
                    taskId = timedOut.taskId,
                    title = timedOut.title,
                    notes = timedOut.notes,
                )
            }
        }
        if (next != null) {
            activateItemPlayback(item = next, alreadyStartedForeground = false)
        } else {
            stopForegroundPlaybackAndSelf()
        }
    }

    internal fun completeActiveAlarm(
        status: AlarmHistoryStatus,
        expectedTaskId: Long = -1L,
        explicitHistoryId: Long = -1L,
    ): Boolean {
        val currentActive = queue.active
        if (currentActive != null &&
            expectedTaskId != -1L &&
            expectedTaskId != 0L &&
            currentActive.taskId != expectedTaskId
        ) {
            // Stale duplicate click for an already-completed alarm; do not dismiss the newly active alarm.
            return true
        }
        val (completed, next) = queue.completeActive()
        val effectiveHistoryId = when {
            explicitHistoryId > 0L -> explicitHistoryId
            completed != null && completed.historyId > 0L -> completed.historyId
            else -> currentHistoryId
        }
        if (completed != null && completed.historyId <= 0L) {
            completed.earlyStatus.set(status)
        }
        if (effectiveHistoryId > 0L && currentHistoryId == effectiveHistoryId) {
            currentHistoryId = -1L
        }
        if (effectiveHistoryId > 0L) {
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                runCatching {
                    alarmHistoryRepository.updateStatus(effectiveHistoryId, status)
                }
            }
        }
        if (next != null) {
            activateItemPlayback(item = next, alreadyStartedForeground = false)
            return true
        }
        stopForegroundPlaybackAndSelf()
        return false
    }

    internal fun dismissMatchingAlarm(
        taskId: Long,
        epochDay: Long? = null,
    ) {
        val result = queue.removeMatching(taskId = taskId, epochDay = epochDay)
        val dismissed = result.dismissedActive
        if (dismissed != null) {
            val effectiveHistoryId = dismissed.historyId.takeIf { it > 0L } ?: currentHistoryId
            if (dismissed.historyId <= 0L) {
                dismissed.earlyStatus.set(AlarmHistoryStatus.DISMISSED)
            }
            if (effectiveHistoryId > 0L && currentHistoryId == effectiveHistoryId) {
                currentHistoryId = -1L
            }
            if (effectiveHistoryId > 0L) {
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    runCatching {
                        alarmHistoryRepository.updateStatus(effectiveHistoryId, AlarmHistoryStatus.DISMISSED)
                    }
                }
            }
            if (result.nextActive != null) {
                activateItemPlayback(item = result.nextActive, alreadyStartedForeground = false)
                return
            }
            stopForegroundPlaybackAndSelf()
            return
        }

        if (result.removedQueued.isNotEmpty()) {
            val active = queue.active
            if (active != null) {
                currentSnapshot = ActiveAlarmSnapshot(active, queue.queuedCount)
                val refreshedNotification = buildAlarmNotification(
                    item = active,
                    queuedCount = queue.queuedCount,
                    isUpdate = true,
                )
                runCatching {
                    getSystemService(NotificationManager::class.java)
                        ?.notify(FOREGROUND_NOTIFICATION_ID, refreshedNotification)
                }
                broadcastAlarmUpdated(active, queue.queuedCount)
            }
        }
    }

    private fun stopForegroundPlaybackAndSelf() {
        currentSnapshot = null
        timeoutHandler.removeCallbacks(autoStopRunnable)
        stopAlarmSound()
        stopVibration()
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
        runCatching {
            getSystemService(NotificationManager::class.java)?.cancel(FOREGROUND_NOTIFICATION_ID)
        }
        stopSelfSafely()
    }

    private fun stopSelfSafely() {
        val id = lastStartId
        if (id > 0) {
            stopSelf(id)
        } else {
            stopSelf()
        }
    }

    override fun onDestroy() {
        isDestroyed = true
        isRunning = false
        if (activeInstance === this) {
            activeInstance = null
        }
        currentSnapshot = null
        val (orphanedActive, orphanedQueued) = queue.drainAll()
        val orphanedHistoryId = orphanedActive?.historyId?.takeIf { it > 0L } ?: currentHistoryId
        if (orphanedActive != null && orphanedActive.historyId <= 0L && orphanedActive.earlyStatus.get() == null) {
            orphanedActive.earlyStatus.set(AlarmHistoryStatus.MISSED)
        }
        currentHistoryId = -1L
        val appContext = applicationContext
        if (orphanedHistoryId > 0L || orphanedQueued.isNotEmpty()) {
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                if (orphanedHistoryId > 0L) {
                    runCatching {
                        alarmHistoryRepository.updateStatus(orphanedHistoryId, AlarmHistoryStatus.MISSED)
                    }
                }
                orphanedQueued.forEach { queued ->
                    runCatching {
                        alarmHistoryRepository.recordMissedAlarm(
                            taskId = queued.taskId,
                            epochDay = queued.epochDay,
                            title = queued.title,
                            notes = queued.notes,
                            triggeredAtMillis = System.currentTimeMillis(),
                        )
                    }
                    AlarmNotificationChannels.postMissedAlarmNotification(
                        context = appContext,
                        taskId = queued.taskId,
                        title = queued.title,
                        notes = queued.notes,
                    )
                }
            }
        }
        timeoutHandler.removeCallbacks(autoStopRunnable)
        stopAlarmSound()
        stopVibration()
        releaseWakeLock()
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
        runCatching {
            getSystemService(NotificationManager::class.java)?.cancel(FOREGROUND_NOTIFICATION_ID)
        }
        sendBroadcast(
            Intent(AlarmExtras.ACTION_ALARM_STOPPED).setPackage(packageName),
        )
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun broadcastAlarmUpdated(
        item: AlarmPlaybackItem,
        queuedCount: Int,
    ) {
        sendBroadcast(
            Intent(AlarmExtras.ACTION_ALARM_UPDATED).setPackage(packageName).apply {
                putExtra(AlarmExtras.EXTRA_TASK_ID, item.taskId)
                putExtra(AlarmExtras.EXTRA_HISTORY_ID, item.historyId)
                putExtra(AlarmExtras.EXTRA_TASK_TITLE, item.title)
                putExtra(AlarmExtras.EXTRA_TASK_NOTES, item.notes)
                putExtra(AlarmExtras.EXTRA_EPOCH_DAY, item.epochDay)
                putExtra(AlarmExtras.EXTRA_SOUND_URI, item.soundUri)
                putExtra(AlarmExtras.EXTRA_QUEUED_COUNT, queuedCount)
            },
        )
    }

    private fun buildAlarmNotification(
        item: AlarmPlaybackItem,
        queuedCount: Int,
        isUpdate: Boolean = false,
    ): android.app.Notification {
        val alertIntent = createFullScreenPendingIntent(
            taskId = item.taskId,
            historyId = item.historyId,
            title = item.title,
            notes = item.notes,
            epochDay = item.epochDay,
            soundUri = item.soundUri,
            queuedCount = queuedCount,
        )
        val display = AlarmPrivacy.resolveActiveDisplay(
            appLockEnabled = AlarmPrivacy.shouldRedactAlarmContent(this),
            rawTitle = item.title,
            rawNotes = item.notes,
            fallbackAppName = getString(R.string.app_name),
            defaultText = getString(R.string.alarm_notification_default_text),
            lockedTitle = getString(R.string.alarm_locked_notification_title),
            lockedText = getString(R.string.alarm_locked_notification_text),
        )
        val displayText = if (queuedCount > 0) {
            "${display.text} (${getString(R.string.alarm_queued_more_badge, queuedCount)})"
        } else {
            display.text
        }
        val builder = NotificationCompat.Builder(this, AlarmNotificationChannels.ALARM_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_alarm_notification)
            .setContentTitle(display.title)
            .setContentText(displayText)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(display.visibility)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(isUpdate)
            .setContentIntent(alertIntent)
            .setFullScreenIntent(alertIntent, true)
        if (isUpdate) {
            builder.setSilent(true)
        }
        if (display.isRedacted) {
            val publicVersion = NotificationCompat.Builder(this, AlarmNotificationChannels.ALARM_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_alarm_notification)
                .setContentTitle(display.title)
                .setContentText(displayText)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setOngoing(true)
                .setContentIntent(alertIntent)
                .build()
            builder.setPublicVersion(publicVersion)
        }
        return builder
            .addAction(
                0,
                getString(R.string.alarm_action_dismiss),
                createActionPendingIntent(
                    action = AlarmExtras.ACTION_ALARM_DISMISS,
                    requestCode = REQUEST_CODE_DISMISS,
                    taskId = item.taskId,
                    historyId = item.historyId,
                    title = item.title,
                    notes = item.notes,
                    epochDay = item.epochDay,
                    soundUri = item.soundUri,
                ),
            )
            .addAction(
                0,
                getString(R.string.alarm_action_snooze, ThemePrefsCache.readSnoozeMinutes(this)),
                createActionPendingIntent(
                    action = AlarmExtras.ACTION_ALARM_SNOOZE,
                    requestCode = REQUEST_CODE_SNOOZE,
                    taskId = item.taskId,
                    historyId = item.historyId,
                    title = item.title,
                    notes = item.notes,
                    epochDay = item.epochDay,
                    soundUri = item.soundUri,
                ),
            )
            .build()
    }

    private fun createFullScreenPendingIntent(
        taskId: Long,
        historyId: Long,
        title: String,
        notes: String,
        epochDay: Long,
        soundUri: String?,
        queuedCount: Int,
    ): PendingIntent {
        val fullScreenIntent = Intent(this, AlarmAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlarmExtras.EXTRA_TASK_ID, taskId)
            putExtra(AlarmExtras.EXTRA_HISTORY_ID, historyId)
            putExtra(AlarmExtras.EXTRA_TASK_TITLE, title)
            putExtra(AlarmExtras.EXTRA_TASK_NOTES, notes)
            putExtra(AlarmExtras.EXTRA_EPOCH_DAY, epochDay)
            putExtra(AlarmExtras.EXTRA_SOUND_URI, soundUri)
            putExtra(AlarmExtras.EXTRA_QUEUED_COUNT, queuedCount)
        }
        return PendingIntent.getActivity(
            this,
            REQUEST_CODE_FULL_SCREEN,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun createActionPendingIntent(
        action: String,
        requestCode: Int,
        taskId: Long,
        historyId: Long,
        title: String,
        notes: String,
        epochDay: Long,
        soundUri: String?,
    ): PendingIntent {
        val intent = Intent(this, AlarmReceiver::class.java).apply {
            this.action = action
            putExtra(AlarmExtras.EXTRA_TASK_ID, taskId)
            putExtra(AlarmExtras.EXTRA_HISTORY_ID, historyId)
            putExtra(AlarmExtras.EXTRA_TASK_TITLE, title)
            putExtra(AlarmExtras.EXTRA_TASK_NOTES, notes)
            putExtra(AlarmExtras.EXTRA_EPOCH_DAY, epochDay)
            putExtra(AlarmExtras.EXTRA_SOUND_URI, soundUri)
        }
        return PendingIntent.getBroadcast(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun acquireWakeLock() {
        releaseWakeLock()
        val pm = getSystemService(PowerManager::class.java) ?: return
        wakeLock = runCatching {
            pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "mewori:alarm_playback").apply {
                setReferenceCounted(false)
                acquire(AUTO_STOP_TIMEOUT_MS + 5_000L)
            }
        }.getOrNull()
    }

    private fun releaseWakeLock() {
        wakeLock?.let { lock ->
            runCatching {
                if (lock.isHeld) lock.release()
            }
        }
        wakeLock = null
    }

    private fun startAlarmSound(soundUriString: String?) {
        stopAlarmSound()
        val fallbackUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val localPath = soundUriString?.let { raw ->
            when {
                raw.startsWith("/") -> raw
                raw.startsWith("file://") -> Uri.parse(raw).path
                else -> null
            }
        }?.takeIf { java.io.File(it).let { f -> f.exists() && f.length() > 0L } }

        if (localPath != null) {
            if (!prepareAsyncLocalFile(localPath, audioAttributes, fallbackUri) && fallbackUri != null) {
                prepareAsyncPlayer(fallbackUri, audioAttributes, null)
            }
            return
        }

        val candidateUri = soundUriString?.let { Uri.parse(it) } ?: fallbackUri ?: return
        if (!prepareAsyncPlayer(candidateUri, audioAttributes, fallbackUri)) {
            if (fallbackUri != null && fallbackUri != candidateUri) {
                prepareAsyncPlayer(fallbackUri, audioAttributes, null)
            }
        }
    }

    private fun prepareAsyncLocalFile(
        filePath: String,
        audioAttributes: AudioAttributes,
        fallbackUri: Uri?,
    ): Boolean {
        val player = MediaPlayer()
        return try {
            player.setAudioAttributes(audioAttributes)
            player.setDataSource(filePath)
            player.isLooping = true
            player.setOnPreparedListener { ready ->
                if (isDestroyed || mediaPlayer !== ready) {
                    runCatching { ready.release() }
                } else {
                    runCatching { ready.start() }.onFailure {
                        stopAlarmSound()
                    }
                }
            }
            player.setOnErrorListener { failed, _, _ ->
                if (mediaPlayer !== failed) {
                    runCatching { failed.release() }
                    return@setOnErrorListener true
                }
                stopAlarmSound()
                if (!isDestroyed && fallbackUri != null) {
                    prepareAsyncPlayer(fallbackUri, audioAttributes, null)
                }
                true
            }
            requestAlarmAudioFocus(audioAttributes)
            mediaPlayer = player
            player.prepareAsync()
            true
        } catch (_: Throwable) {
            if (mediaPlayer === player) {
                mediaPlayer = null
            }
            runCatching { player.release() }
            false
        }
    }

    private fun prepareAsyncPlayer(
        uri: Uri,
        audioAttributes: AudioAttributes,
        fallbackUri: Uri?,
    ): Boolean {
        val player = MediaPlayer()
        return try {
            player.setAudioAttributes(audioAttributes)
            player.setDataSource(applicationContext, uri)
            player.isLooping = true
            player.setOnPreparedListener { ready ->
                if (isDestroyed || mediaPlayer !== ready) {
                    runCatching { ready.release() }
                } else {
                    runCatching { ready.start() }.onFailure {
                        stopAlarmSound()
                    }
                }
            }
            player.setOnErrorListener { failed, _, _ ->
                if (mediaPlayer !== failed) {
                    runCatching { failed.release() }
                    return@setOnErrorListener true
                }
                stopAlarmSound()
                if (!isDestroyed && fallbackUri != null && fallbackUri != uri) {
                    prepareAsyncPlayer(fallbackUri, audioAttributes, null)
                }
                true
            }
            requestAlarmAudioFocus(audioAttributes)
            mediaPlayer = player
            player.prepareAsync()
            true
        } catch (_: Throwable) {
            if (mediaPlayer === player) {
                mediaPlayer = null
            }
            runCatching { player.release() }
            false
        }
    }

    private fun requestAlarmAudioFocus(audioAttributes: AudioAttributes) {
        if (audioFocusRequest != null) return
        val audioManager = getSystemService(AudioManager::class.java) ?: return
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(audioAttributes)
            .setWillPauseWhenDucked(false)
            .build()
        val granted = runCatching {
            audioManager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }.getOrDefault(false)
        if (granted) {
            audioFocusRequest = request
        }
    }

    private fun abandonAlarmAudioFocus() {
        val request = audioFocusRequest ?: return
        audioFocusRequest = null
        runCatching {
            getSystemService(AudioManager::class.java)?.abandonAudioFocusRequest(request)
        }
    }

    private fun stopAlarmSound() {
        val current = mediaPlayer
        mediaPlayer = null
        current?.let { player ->
            runCatching { if (player.isPlaying) player.stop() }
            runCatching { player.release() }
        }
        abandonAlarmAudioFocus()
    }

    private fun startVibration() {
        val activeVibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Vibrator::class.java)
        } ?: return

        vibrator = activeVibrator
        if (activeVibrator.hasVibrator()) {
            val effect = VibrationEffect.createWaveform(longArrayOf(0L, 450L, 450L), 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_ALARM)
                    .build()
                activeVibrator.vibrate(effect, attrs)
            } else {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                @Suppress("DEPRECATION")
                activeVibrator.vibrate(effect, attrs)
            }
        }
    }

    private fun stopVibration() {
        vibrator?.cancel()
        vibrator = null
    }

    data class ActiveAlarmSnapshot(
        val taskId: Long,
        val historyId: Long,
        val title: String,
        val notes: String,
        val epochDay: Long,
        val soundUri: String?,
        val queuedCount: Int,
    ) {
        internal constructor(item: AlarmPlaybackItem, queuedCount: Int) : this(
            taskId = item.taskId,
            historyId = item.historyId,
            title = item.title,
            notes = item.notes,
            epochDay = item.epochDay,
            soundUri = item.soundUri,
            queuedCount = queuedCount,
        )
    }

    companion object {
        const val FOREGROUND_NOTIFICATION_ID = 4001
        private const val REQUEST_CODE_FULL_SCREEN = 4002
        private const val REQUEST_CODE_DISMISS = 4003
        private const val REQUEST_CODE_SNOOZE = 4004
        private const val AUTO_STOP_TIMEOUT_MS = 60_000L

        @Volatile
        private var activeInstance: AlarmPlaybackService? = null

        @Volatile
        var isRunning: Boolean = false

        @Volatile
        var currentHistoryId: Long = -1L

        @Volatile
        var currentSnapshot: ActiveAlarmSnapshot? = null
            private set

        fun hasQueuedAlarms(): Boolean = (currentSnapshot?.queuedCount ?: 0) > 0

        fun completeActiveAlarmIfRunning(
            status: AlarmHistoryStatus,
            expectedTaskId: Long = -1L,
            explicitHistoryId: Long = -1L,
        ): Boolean {
            val service = activeInstance ?: return false
            if (Looper.myLooper() == Looper.getMainLooper()) {
                service.completeActiveAlarm(
                    status = status,
                    expectedTaskId = expectedTaskId,
                    explicitHistoryId = explicitHistoryId,
                )
            } else {
                Handler(Looper.getMainLooper()).post {
                    activeInstance?.completeActiveAlarm(
                        status = status,
                        expectedTaskId = expectedTaskId,
                        explicitHistoryId = explicitHistoryId,
                    )
                }
            }
            return true
        }

        fun dismissActiveAlarmIfMatches(
            context: Context,
            taskId: Long,
            epochDay: Long? = null,
        ) {
            AlarmReceiver.cancelFallbackAlarmNotification(context, taskId)
            AlarmNotificationChannels.cancelMissedAlarmNotification(context, taskId)
            val service = activeInstance
            if (service != null) {
                val mainLooper = Looper.getMainLooper()
                if (mainLooper == null || Looper.myLooper() == mainLooper) {
                    service.dismissMatchingAlarm(taskId = taskId, epochDay = epochDay)
                } else {
                    Handler(mainLooper).post {
                        activeInstance?.dismissMatchingAlarm(taskId = taskId, epochDay = epochDay)
                    }
                }
                return
            }
            val snapshot = currentSnapshot
            if (snapshot != null &&
                snapshot.taskId == taskId &&
                (epochDay == null || snapshot.epochDay <= 0L || snapshot.epochDay == epochDay)
            ) {
                currentSnapshot = null
                runCatching {
                    context.getSystemService(NotificationManager::class.java)?.cancel(FOREGROUND_NOTIFICATION_ID)
                }
            }
        }
    }
}
