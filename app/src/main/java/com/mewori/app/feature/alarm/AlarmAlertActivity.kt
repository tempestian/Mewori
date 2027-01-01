package com.mewori.app.feature.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.mewori.app.core.alarm.AlarmPlaybackService
import android.graphics.Color
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mewori.app.R
import com.mewori.app.core.alarm.AlarmExtras
import com.mewori.app.core.alarm.AlarmReceiver
import com.mewori.app.core.util.AppIconManager
import com.mewori.app.core.util.AppLocaleManager
import com.mewori.app.core.util.MeworiDateFormatter
import com.mewori.app.core.util.ThemePrefsCache
import com.mewori.app.data.local.datastore.AppIconVariant
import com.mewori.app.data.local.datastore.ThemeMode
import com.mewori.app.data.local.datastore.UserPreferences
import com.mewori.app.data.local.datastore.UserPreferencesDataStore
import com.mewori.app.feature.dailypage.components.BlackCatCornerSticker
import com.mewori.app.ui.components.AppIconPreview
import com.mewori.app.ui.theme.MeworiTheme
import com.mewori.app.ui.theme.MeworiThemeTokens
import dagger.hilt.android.AndroidEntryPoint
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.delay

@AndroidEntryPoint
class AlarmAlertActivity : ComponentActivity() {

    @Inject
    lateinit var userPreferencesDataStore: UserPreferencesDataStore

    private var alarmTaskId by mutableLongStateOf(-1L)
    private var alarmHistoryId by mutableLongStateOf(-1L)
    private var alarmTitle by mutableStateOf("")
    private var alarmNotes by mutableStateOf("")
    private var alarmEpochDay by mutableLongStateOf(0L)
    private var alarmSoundUri by mutableStateOf<String?>(null)
    private var queuedAlarmCount by mutableIntStateOf(0)

    private val alarmStatusReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                AlarmExtras.ACTION_ALARM_STOPPED -> finish()
                AlarmExtras.ACTION_ALARM_UPDATED -> {
                    setIntent(intent)
                    applyAlarmIntent(intent)
                }
            }
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    private fun applyAlarmSystemBars(darkTheme: Boolean) {
        val barStyle = if (darkTheme) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(
            statusBarStyle = barStyle,
            navigationBarStyle = barStyle,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !darkTheme
            isAppearanceLightNavigationBars = !darkTheme
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyAlarmIntent(intent)
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(alarmStatusReceiver) }
        super.onDestroy()
    }

    private fun applyAlarmIntent(intent: Intent?) {
        alarmTaskId = intent?.getLongExtra(AlarmExtras.EXTRA_TASK_ID, -1L) ?: -1L
        alarmHistoryId = intent?.getLongExtra(AlarmExtras.EXTRA_HISTORY_ID, -1L) ?: -1L
        alarmTitle = intent?.getStringExtra(AlarmExtras.EXTRA_TASK_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: getString(R.string.app_name)
        alarmNotes = intent?.getStringExtra(AlarmExtras.EXTRA_TASK_NOTES).orEmpty()
        alarmEpochDay = intent?.getLongExtra(AlarmExtras.EXTRA_EPOCH_DAY, 0L) ?: 0L
        alarmSoundUri = intent?.getStringExtra(AlarmExtras.EXTRA_SOUND_URI)
        queuedAlarmCount = (intent?.getIntExtra(AlarmExtras.EXTRA_QUEUED_COUNT, 0) ?: 0).coerceAtLeast(0)
    }

    private fun syncFromRunningServiceSnapshot() {
        val snapshot = AlarmPlaybackService.currentSnapshot ?: return
        alarmTaskId = snapshot.taskId
        alarmHistoryId = snapshot.historyId
        alarmTitle = snapshot.title.ifBlank { getString(R.string.app_name) }
        alarmNotes = snapshot.notes
        alarmEpochDay = snapshot.epochDay
        alarmSoundUri = snapshot.soundUri
        queuedAlarmCount = snapshot.queuedCount.coerceAtLeast(0)
    }

    private fun updateWindowPrivacyFlag(appLockEnabled: Boolean) {
        if (appLockEnabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setRecentsScreenshotEnabled(!appLockEnabled)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeControlStream = AudioManager.STREAM_ALARM
        configureLockScreenDisplay()
        val cachedTheme = ThemePrefsCache.read(this)
        updateWindowPrivacyFlag(cachedTheme.appLockEnabled)
        val cachedSnoozeMinutes = ThemePrefsCache.readSnoozeMinutes(this)
        val cachedUse24HourTime = ThemePrefsCache.readUse24HourTime(this)
        AppIconManager.applyTaskDescription(this, cachedTheme.resolvedAppIconVariant)
        val initialPrefs = UserPreferences(
            themeMode = cachedTheme.themeMode,
            colorTheme = cachedTheme.colorTheme,
            paperToneMode = cachedTheme.paperToneMode,
            appLockEnabled = cachedTheme.appLockEnabled,
            alarmSnoozeMinutes = cachedSnoozeMinutes,
            showCornerCat = cachedTheme.showCornerCat,
            appIconShowCat = cachedTheme.appIconShowCat,
            cornerCatStickerId = cachedTheme.cornerCatStickerId,
            use24HourTime = cachedUse24HourTime,
        )
        val systemDarkNow = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val initialDark = when (cachedTheme.themeMode) {
            ThemeMode.SYSTEM -> systemDarkNow
            ThemeMode.LIGHT -> false
            ThemeMode.DARK,
            ThemeMode.AMOLED,
            -> true
        }
        applyAlarmSystemBars(initialDark)

        applyAlarmIntent(intent)
        syncFromRunningServiceSnapshot()
        ContextCompat.registerReceiver(
            this,
            alarmStatusReceiver,
            IntentFilter().apply {
                addAction(AlarmExtras.ACTION_ALARM_STOPPED)
                addAction(AlarmExtras.ACTION_ALARM_UPDATED)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        if (!AlarmPlaybackService.isRunning) {
            finish()
            return
        }

        setContent {
            val prefs by userPreferencesDataStore.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = initialPrefs)
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (prefs.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK,
                ThemeMode.AMOLED,
                -> true
            }
            val amoledBlack = prefs.themeMode == ThemeMode.AMOLED

            LaunchedEffect(darkTheme) {
                applyAlarmSystemBars(darkTheme)
            }

            LaunchedEffect(prefs.appLockEnabled) {
                updateWindowPrivacyFlag(prefs.appLockEnabled)
            }

            val resolvedIconVariant = prefs.resolvedAppIconVariant
            LaunchedEffect(resolvedIconVariant) {
                AppIconManager.applyTaskDescription(this@AlarmAlertActivity, resolvedIconVariant)
            }

            MeworiTheme(
                darkTheme = darkTheme,
                amoledBlack = amoledBlack,
                colorTheme = prefs.colorTheme,
                paperToneMode = prefs.paperToneMode,
            ) {
                AlarmAlertScreen(
                    title = if (prefs.appLockEnabled) {
                        stringResource(id = R.string.alarm_locked_notification_title)
                    } else {
                        alarmTitle
                    },
                    notes = if (prefs.appLockEnabled) {
                        stringResource(id = R.string.alarm_locked_notification_text)
                    } else {
                        alarmNotes
                    },
                    queuedCount = queuedAlarmCount,
                    snoozeMinutes = prefs.alarmSnoozeMinutes,
                    use24HourTime = prefs.use24HourTime,
                    showCornerCat = prefs.showCornerCat,
                    cornerCatStickerId = prefs.cornerCatStickerId,
                    appIconVariant = resolvedIconVariant,
                    onDismiss = {
                        val hasQueued = AlarmPlaybackService.hasQueuedAlarms()
                        val effectiveHistoryId = if (alarmHistoryId > 0L) {
                            alarmHistoryId
                        } else {
                            AlarmPlaybackService.currentHistoryId
                        }
                        dispatchAlarmAction(
                            action = AlarmExtras.ACTION_ALARM_DISMISS,
                            taskId = alarmTaskId,
                            historyId = effectiveHistoryId,
                            title = alarmTitle,
                            notes = alarmNotes,
                            epochDay = alarmEpochDay,
                            soundUri = alarmSoundUri,
                            snoozeMinutes = prefs.alarmSnoozeMinutes,
                        )
                        if (!hasQueued) {
                            finish()
                        }
                    },
                    onSnooze = {
                        val hasQueued = AlarmPlaybackService.hasQueuedAlarms()
                        val effectiveHistoryId = if (alarmHistoryId > 0L) {
                            alarmHistoryId
                        } else {
                            AlarmPlaybackService.currentHistoryId
                        }
                        dispatchAlarmAction(
                            action = AlarmExtras.ACTION_ALARM_SNOOZE,
                            taskId = alarmTaskId,
                            historyId = effectiveHistoryId,
                            title = alarmTitle,
                            notes = alarmNotes,
                            epochDay = alarmEpochDay,
                            soundUri = alarmSoundUri,
                            snoozeMinutes = prefs.alarmSnoozeMinutes,
                        )
                        if (!hasQueued) {
                            finish()
                        }
                    },
                )
            }
        }
    }

    private fun dispatchAlarmAction(
        action: String,
        taskId: Long,
        historyId: Long,
        title: String,
        notes: String,
        epochDay: Long,
        soundUri: String?,
        snoozeMinutes: Int,
    ) {
        val actionIntent = Intent(this, AlarmReceiver::class.java).apply {
            this.action = action
            putExtra(AlarmExtras.EXTRA_TASK_ID, taskId)
            putExtra(AlarmExtras.EXTRA_HISTORY_ID, historyId)
            putExtra(AlarmExtras.EXTRA_TASK_TITLE, title)
            putExtra(AlarmExtras.EXTRA_TASK_NOTES, notes)
            putExtra(AlarmExtras.EXTRA_EPOCH_DAY, epochDay)
            putExtra(AlarmExtras.EXTRA_SOUND_URI, soundUri)
            putExtra(AlarmExtras.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
        }
        sendBroadcast(actionIntent)
    }

    override fun onResume() {
        super.onResume()
        if (!AlarmPlaybackService.isRunning) {
            finish()
        } else {
            syncFromRunningServiceSnapshot()
        }
    }

    private fun configureLockScreenDisplay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}

@Composable
private fun AlarmAlertScreen(
    title: String,
    notes: String,
    queuedCount: Int,
    snoozeMinutes: Int,
    use24HourTime: Boolean,
    showCornerCat: Boolean,
    cornerCatStickerId: String,
    appIconVariant: AppIconVariant,
    onDismiss: () -> Unit,
    onSnooze: () -> Unit,
) {
    BackHandler(enabled = true) {
        // Require explicit Dismiss or Snooze while alarm is ringing.
    }
    val colors = MeworiThemeTokens.colors
    val haptic = LocalHapticFeedback.current
    var currentTime by remember(use24HourTime) {
        mutableStateOf(MeworiDateFormatter.formatTime(LocalTime.now(), use24HourTime))
    }
    LaunchedEffect(use24HourTime) {
        while (true) {
            currentTime = MeworiDateFormatter.formatTime(LocalTime.now(), use24HourTime)
            delay(5_000L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.paperCream)
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(colors.sakuraSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Alarm,
                        contentDescription = null,
                        tint = colors.inkPrimary,
                        modifier = Modifier.size(36.dp),
                    )
                }

                Text(
                    text = currentTime,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = colors.sakuraDeep,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.semantics {
                        liveRegion = LiveRegionMode.Polite
                        heading()
                    },
                )

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = colors.paperSurface,
                    border = BorderStroke(1.dp, colors.paperLine),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.inkPrimary,
                            textAlign = TextAlign.Center,
                        )
                        if (notes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = notes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.inkSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                        if (queuedCount > 0) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = CircleShape,
                                color = colors.sakuraSoft,
                            ) {
                                Text(
                                    text = stringResource(id = R.string.alarm_queued_more_badge, queuedCount),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.sakuraDeep,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }

                if (showCornerCat) {
                    BlackCatCornerSticker(stickerId = cornerCatStickerId)
                } else {
                    AppIconPreview(
                        variant = appIconVariant,
                        size = 76.dp,
                        cornerRadius = 20.dp,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp),
                    shape = MaterialTheme.shapes.large,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.sakuraDeep,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text(
                        text = stringResource(id = R.string.alarm_action_dismiss),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSnooze()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.5.dp, colors.sakuraPink),
                ) {
                    Text(
                        text = stringResource(id = R.string.alarm_action_snooze, snoozeMinutes),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.inkPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
