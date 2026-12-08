package com.mewori.app.feature.calendar

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mewori.app.core.util.CalendarGridBuilder
import com.mewori.app.core.util.CycleCalculator
import com.mewori.app.core.util.CyclePeriodWindow
import com.mewori.app.core.util.CycleStatus
import com.mewori.app.data.local.datastore.UserPreferences
import com.mewori.app.data.local.datastore.UserPreferencesDataStore
import com.mewori.app.domain.model.CalendarDay
import com.mewori.app.domain.model.DailyMood
import com.mewori.app.domain.model.SpecialDay
import com.mewori.app.domain.repository.AlarmHistoryRepository
import com.mewori.app.domain.repository.CalendarRepository
import com.mewori.app.domain.repository.DailyPageRepository
import com.mewori.app.domain.repository.SpecialDayRepository
import com.mewori.app.feature.widget.MeworiWidgetProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class CalendarUiState(
    val displayedMonth: YearMonth = YearMonth.now(),
    val today: LocalDate = LocalDate.now(),
    val weekStartsOnMonday: Boolean = true,
    val pageTurnSoundEnabled: Boolean = true,
    val days: List<CalendarDay> = emptyList(),
    val monthlyMoodCounts: Map<DailyMood, Int> = emptyMap(),
    val upcomingSpecialDays: List<SpecialDay> = emptyList(),
    val nextPredictedCycle: CyclePeriodWindow? = null,
    val cycleStatus: CycleStatus? = null,
    val cycleTrackingEnabled: Boolean = false,
    val cycleColorArgb: Long = UserPreferences.DEFAULT_CYCLE_COLOR_ARGB,
    val fertileColorArgb: Long = UserPreferences.DEFAULT_FERTILE_COLOR_ARGB,
    val showOnboarding: Boolean = false,
    val unreadNotificationCount: Int = 0,
) {
    val isCurrentMonthDisplayed: Boolean
        get() = displayedMonth == YearMonth.from(today)
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CalendarViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val calendarRepository: CalendarRepository,
    private val dailyPageRepository: DailyPageRepository,
    private val specialDayRepository: SpecialDayRepository,
    private val alarmHistoryRepository: AlarmHistoryRepository,
    private val userPreferencesDataStore: UserPreferencesDataStore,
) : ViewModel() {

    private val displayedMonthFlow = MutableStateFlow(YearMonth.now())
    private val todayFlow = MutableStateFlow(LocalDate.now())

    val uiState: StateFlow<CalendarUiState> = combine(
        displayedMonthFlow,
        todayFlow,
        userPreferencesDataStore.preferencesFlow,
    ) { month, today, prefs ->
        Triple(month, today, prefs)
    }.flatMapLatest { (month, today, prefs) ->
        val (gridStart, gridEnd) = CalendarGridBuilder.gridDateRange(
            yearMonth = month,
            weekStartsOnMonday = prefs.weekStartsOnMonday,
        )
        val loggedPeriodDays = if (prefs.cycleTrackingEnabled) {
            CycleCalculator.loggedPeriodEpochDays(
                lastStartEpochDay = prefs.lastPeriodStartEpochDay,
                periodDurationDays = prefs.periodDurationDays,
            )
        } else {
            emptySet()
        }
        val predictedPeriodDays = if (prefs.cycleTrackingEnabled) {
            CycleCalculator.predictedPeriodEpochDaysInRange(
                lastStartEpochDay = prefs.lastPeriodStartEpochDay,
                cycleLengthDays = prefs.cycleLengthDays,
                periodDurationDays = prefs.periodDurationDays,
                rangeStartEpochDay = gridStart.toEpochDay(),
                rangeEndEpochDay = gridEnd.toEpochDay(),
            )
        } else {
            emptySet()
        }
        val fertileDays = if (prefs.cycleTrackingEnabled) {
            CycleCalculator.predictedFertileEpochDaysInRange(
                lastStartEpochDay = prefs.lastPeriodStartEpochDay,
                cycleLengthDays = prefs.cycleLengthDays,
                rangeStartEpochDay = gridStart.toEpochDay(),
                rangeEndEpochDay = gridEnd.toEpochDay(),
                periodDurationDays = prefs.periodDurationDays,
            )
        } else {
            emptySet()
        }
        val nextPredicted = if (prefs.cycleTrackingEnabled) {
            CycleCalculator.upcomingPredictedWindows(
                lastStartEpochDay = prefs.lastPeriodStartEpochDay,
                cycleLengthDays = prefs.cycleLengthDays,
                periodDurationDays = prefs.periodDurationDays,
                fromDate = today,
                count = 1,
            ).firstOrNull()
        } else {
            null
        }
        val cycleStatus = if (prefs.cycleTrackingEnabled) {
            CycleCalculator.currentStatus(
                lastStartEpochDay = prefs.lastPeriodStartEpochDay,
                cycleLengthDays = prefs.cycleLengthDays,
                periodDurationDays = prefs.periodDurationDays,
                today = today,
            )
        } else {
            null
        }

        combine(
            calendarRepository.observeActiveEpochDays(
                startEpochDay = gridStart.toEpochDay(),
                endEpochDay = gridEnd.toEpochDay(),
            ),
            dailyPageRepository.observeMoodsInRange(
                startEpochDay = gridStart.toEpochDay(),
                endEpochDay = gridEnd.toEpochDay(),
            ),
            specialDayRepository.observeSpecialEpochDays(
                startEpochDay = gridStart.toEpochDay(),
                endEpochDay = gridEnd.toEpochDay(),
            ),
            specialDayRepository.observeUpcoming(fromEpochDay = today.toEpochDay(), limit = 3),
            alarmHistoryRepository.observeUnreadCount(),
        ) { activeDays, moodMap, specialDays, upcomingSpecialDays, unreadCount ->
            val monthDays = CalendarGridBuilder.buildMonthDays(
                yearMonth = month,
                today = today,
                activeEpochDays = activeDays,
                specialEpochDays = specialDays,
                periodEpochDays = loggedPeriodDays,
                predictedPeriodEpochDays = predictedPeriodDays,
                fertileEpochDays = fertileDays,
                moodByEpochDay = moodMap,
                weekStartsOnMonday = prefs.weekStartsOnMonday,
            )
            val moodCounts = monthDays
                .mapNotNull { day -> if (day.isCurrentMonth) day.mood else null }
                .groupingBy { it }
                .eachCount()

            CalendarUiState(
                displayedMonth = month,
                today = today,
                weekStartsOnMonday = prefs.weekStartsOnMonday,
                pageTurnSoundEnabled = prefs.pageTurnSoundEnabled,
                days = monthDays,
                monthlyMoodCounts = moodCounts,
                upcomingSpecialDays = upcomingSpecialDays,
                nextPredictedCycle = nextPredicted,
                cycleStatus = cycleStatus,
                cycleTrackingEnabled = prefs.cycleTrackingEnabled,
                cycleColorArgb = prefs.cycleColorArgb,
                fertileColorArgb = prefs.fertileColorArgb,
                showOnboarding = !prefs.onboardingCompleted,
                unreadNotificationCount = unreadCount,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalendarUiState(
            days = CalendarGridBuilder.buildMonthDays(
                yearMonth = YearMonth.now(),
                today = LocalDate.now(),
                activeEpochDays = emptySet(),
                weekStartsOnMonday = true,
            ),
        ),
    )

    fun onCompleteOnboarding(enableCycleTracking: Boolean) {
        viewModelScope.launch {
            userPreferencesDataStore.completeOnboarding(enableCycleTracking)
            MeworiWidgetProvider.requestUpdate(appContext)
        }
    }

    fun onPreviousMonth() {
        displayedMonthFlow.value = displayedMonthFlow.value.minusMonths(1)
    }

    fun onNextMonth() {
        displayedMonthFlow.value = displayedMonthFlow.value.plusMonths(1)
    }

    fun onRefreshToday() {
        todayFlow.value = LocalDate.now()
    }

    fun onJumpToToday() {
        val now = LocalDate.now()
        todayFlow.value = now
        displayedMonthFlow.value = YearMonth.from(now)
    }
}
