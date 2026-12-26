package com.mewori.app.feature.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mewori.app.core.alarm.AlarmPlaybackService
import com.mewori.app.domain.model.AlarmHistoryItem
import com.mewori.app.domain.repository.AlarmHistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val alarmHistoryRepository: AlarmHistoryRepository,
) : ViewModel() {

    init {
        viewModelScope.launch {
            val activeId = if (AlarmPlaybackService.isRunning) {
                AlarmPlaybackService.currentHistoryId
            } else {
                -1L
            }
            if (!AlarmPlaybackService.isRunning || activeId > 0L) {
                runCatching { alarmHistoryRepository.reconcileStaleRingingAlarms(activeId) }
            }
        }
    }

    val historyItems: StateFlow<List<AlarmHistoryItem>> = alarmHistoryRepository
        .observeHistory()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    fun markAllAsRead() {
        viewModelScope.launch {
            alarmHistoryRepository.markAllAsRead()
        }
    }

    fun onDeleteItem(id: Long) {
        viewModelScope.launch {
            alarmHistoryRepository.deleteItem(id)
        }
    }

    fun onClearAll() {
        viewModelScope.launch {
            alarmHistoryRepository.clearAll()
        }
    }
}
