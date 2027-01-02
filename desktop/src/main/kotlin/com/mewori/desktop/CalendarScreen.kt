package com.mewori.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mewori.app.core.util.CalendarGridBuilder
import com.mewori.app.core.util.CalendarMonthKey
import com.mewori.app.core.util.CycleCalculator
import com.mewori.app.core.util.MeworiDateFormatter
import java.time.LocalDate
import java.time.format.TextStyle

@Composable
fun ColumnScope.CalendarScreen(state: AppState) {
    val prefs = state.prefs
    var month by remember(prefs.calendarSystem) {
        mutableStateOf(CalendarMonthKey.fromDate(state.date, prefs.calendarSystem))
    }
    val (from, to) = CalendarGridBuilder.gridDateRange(month, prefs.weekStartsOnMonday)
    val start = from.toEpochDay()
    val end = to.toEpochDay()
    val active by live(emptySet(), start, end) { state.graph.calendar.observeActiveEpochDays(start, end) }
    val special by live(emptySet(), start, end) { state.graph.specialDays.observeSpecialEpochDays(start, end) }
    val moods by live(emptyMap(), start, end) { state.graph.pages.observeMoodsInRange(start, end) }
    val logs by live(emptyList()) { state.graph.cycle.observeAllLogs() }

    val lastStart = CycleCalculator.effectiveLastStartEpochDay(logs, prefs.lastPeriodStartEpochDay)
    val tracking = prefs.cycleTrackingEnabled
    val days = CalendarGridBuilder.buildMonthDays(
        monthKey = month,
        today = LocalDate.now(),
        activeEpochDays = active,
        specialEpochDays = special,
        periodEpochDays = if (tracking) {
            CycleCalculator.loggedPeriodEpochDays(logs, prefs.lastPeriodStartEpochDay, prefs.periodDurationDays)
        } else {
            emptySet()
        },
        predictedPeriodEpochDays = if (tracking) {
            CycleCalculator.predictedPeriodEpochDaysInRange(lastStart, prefs.cycleLengthDays, prefs.periodDurationDays, start, end)
        } else {
            emptySet()
        },
        moodByEpochDay = moods,
        weekStartsOnMonday = prefs.weekStartsOnMonday,
    )

    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { month = month.minusMonths(1) }) { Arrow(false) }
        Title(MeworiDateFormatter.formatMonthYear(month, state.strings.locale))
        TextButton(onClick = { month = month.plusMonths(1) }) { Arrow(true) }
    }
    Row(Modifier.fillMaxWidth()) {
        days.take(7).forEach {
            Text(it.date.dayOfWeek.getDisplayName(TextStyle.SHORT, state.strings.locale), Modifier.weight(1f), textAlign = TextAlign.Center)
        }
    }
    days.chunked(7).forEach { week ->
        Row(Modifier.fillMaxWidth().weight(1f)) {
            week.forEach { day ->
                val tint = when {
                    day.isPeriodDay -> Color(prefs.cycleColorArgb).copy(alpha = 0.35f)
                    day.isPredictedPeriodDay -> Color(prefs.cycleColorArgb).copy(alpha = 0.15f)
                    else -> Color.Transparent
                }
                Column(
                    Modifier.weight(1f).fillMaxHeight().padding(2.dp)
                        .background(tint)
                        .border(
                            if (day.isToday) 2.dp else 1.dp,
                            if (day.isToday) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.25f),
                        )
                        .clickable {
                            state.selectDate(day.date)
                            state.open(Screen.DAY)
                        }
                        .padding(6.dp),
                ) {
                    Text(
                        "${MeworiDateFormatter.dayOfMonth(day.date, prefs.calendarSystem)}",
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (day.isCurrentMonth) 1f else 0.35f),
                    )
                    Text(
                        listOfNotNull(day.mood?.emoji, "•".takeIf { day.hasContent }, "★".takeIf { day.hasSpecialDay })
                            .joinToString(" "),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}
