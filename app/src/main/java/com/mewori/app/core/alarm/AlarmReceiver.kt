package com.mewori.app.core.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.mewori.app.domain.model.AlarmHistoryStatus
import com.mewori.app.domain.model.SpecialDayRepeat
import com.mewori.app.domain.repository.AlarmHistoryRepository
import com.mewori.app.domain.repository.SpecialDayRepository
import com.mewori.app.domain.repository.TaskRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {

    @Inject
    lateinit var alarmScheduler: AlarmScheduler

    @Inject
    lateinit var alarmHistoryRepository: AlarmHistoryRepository

    @Inject
    lateinit var specialDayRepository: SpecialDayRepository

    @Inject
    lateinit var taskRepository: TaskRepository

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(AlarmExtras.EXTRA_TASK_ID, -1L)
        val historyId = intent.getLongExtra(AlarmExtras.EXTRA_HISTORY_ID, -1L)
        val title = intent.getStringExtra(AlarmExtras.EXTRA_TASK_TITLE).orEmpty()
        val notes = intent.getStringExtra(AlarmExtras.EXTRA_TASK_NOTES).orEmpty()
        val epochDay = intent.getLongExtra(AlarmExtras.EXTRA_EPOCH_DAY, 0L)
        val soundUri = intent.getStringExtra(AlarmExtras.EXTRA_SOUND_URI)

        when (intent.action) {
            AlarmExtras.ACTION_ALARM_TRIGGER -> {
                val serviceIntent = Intent(context, AlarmPlaybackService::class.java).apply {
                    action = AlarmExtras.ACTION_ALARM_TRIGGER
                    putExtra(AlarmExtras.EXTRA_TASK_ID, taskId)
                    putExtra(AlarmExtras.EXTRA_TASK_TITLE, title)
                    putExtra(AlarmExtras.EXTRA_TASK_NOTES, notes)
                    putExtra(AlarmExtras.EXTRA_EPOCH_DAY, epochDay)
                    putExtra(AlarmExtras.EXTRA_SOUND_URI, soundUri)
                }
                runCatching {
                    ContextCompat.startForegroundService(context, serviceIntent)
                }

                if (taskId < 0L && intent.hasExtra(AlarmExtras.EXTRA_TASK_ID)) {
                    val specialDayId = -taskId
                    val isOccurrenceDay = epochDay == LocalDate.now().toEpochDay()
                    if (isOccurrenceDay) {
                        val pendingResult = goAsync()
                        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                            try {
                                val specialDay = specialDayRepository.getById(specialDayId)
                                if (specialDay != null && specialDay.repeatRule != SpecialDayRepeat.NONE) {
                                    alarmScheduler.scheduleNextRepeatingSpecialDayReminder(specialDay)
                                }
                            } catch (_: Throwable) {
                                // Ignore DB/scheduling failure in broadcast receiver
                            } finally {
                                pendingResult.finish()
                            }
                        }
                    }
                } else if (taskId > 0L) {
                    val pendingResult = goAsync()
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        try {
                            val task = taskRepository.getTaskById(taskId)
                            if (task != null && task.isRepeating) {
                                alarmScheduler.scheduleNextRepeatingTaskAlarm(task)
                            }
                        } catch (_: Throwable) {
                            // Ignore DB/scheduling failure in broadcast receiver
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }

            AlarmExtras.ACTION_ALARM_DISMISS -> {
                val effectiveHistoryId = if (historyId > 0L) historyId else AlarmPlaybackService.currentHistoryId
                context.stopService(Intent(context, AlarmPlaybackService::class.java))
                if (effectiveHistoryId > 0L) {
                    val pendingResult = goAsync()
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        try {
                            alarmHistoryRepository.updateStatus(effectiveHistoryId, AlarmHistoryStatus.DISMISSED)
                        } catch (_: Throwable) {
                            // Ignore DB update failure
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }

            AlarmExtras.ACTION_ALARM_SNOOZE -> {
                val effectiveHistoryId = if (historyId > 0L) historyId else AlarmPlaybackService.currentHistoryId
                context.stopService(Intent(context, AlarmPlaybackService::class.java))
                if (taskId != 0L && intent.hasExtra(AlarmExtras.EXTRA_TASK_ID)) {
                    alarmScheduler.scheduleSnooze(
                        taskId = taskId,
                        title = title,
                        notes = notes,
                        epochDay = epochDay,
                        soundUri = soundUri,
                    )
                }
                if (effectiveHistoryId > 0L) {
                    val pendingResult = goAsync()
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        try {
                            alarmHistoryRepository.updateStatus(effectiveHistoryId, AlarmHistoryStatus.SNOOZED)
                        } catch (_: Throwable) {
                            // Ignore DB update failure
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
        }
    }
}
