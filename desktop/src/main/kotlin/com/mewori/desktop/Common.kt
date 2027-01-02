package com.mewori.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mewori.app.core.util.MeworiDateFormatter
import com.mewori.app.domain.model.DailyMood
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalTime

/** Collects a repository flow, restarting it only when one of the keys changes. */
@Composable
fun <T> live(initial: T, vararg keys: Any?, flow: () -> Flow<T>): State<T> =
    remember(*keys) { flow() }.collectAsState(initial)

fun AppState.formatDate(date: LocalDate): String =
    MeworiDateFormatter.formatFullDateWithWeekday(date, prefs.calendarSystem, strings.locale)

/** "HH:MM" to a time, or null when blank or invalid. */
fun parseTime(text: String): LocalTime? = runCatching {
    val (hour, minute) = text.trim().split(":")
    LocalTime.of(hour.toInt(), minute.toInt())
}.getOrNull()

@Composable
fun Title(text: String) = Text(text, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)

@Composable
fun Section(text: String) = Text(text, style = MaterialTheme.typography.titleMedium)

/** Previous/next arrow that follows the reading direction. */
@Composable
fun Arrow(next: Boolean) = Text(if (next == (LocalLayoutDirection.current == LayoutDirection.Ltr)) "▶" else "◀")

@Composable
fun DateBar(state: AppState) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { state.selectDate(state.date.minusDays(1)) }) { Arrow(false) }
        Title(state.formatDate(state.date))
        TextButton(onClick = { state.selectDate(state.date.plusDays(1)) }) { Arrow(true) }
        TextButton(onClick = { state.selectDate(LocalDate.now()) }) { Text(state.strings["calendar_today_pill"]) }
    }
}

@Composable
fun MoodRow(state: AppState, selected: DailyMood?, onSelect: (DailyMood?) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        DailyMood.entries.forEach { mood ->
            FilterChip(
                selected = mood == selected,
                onClick = { onSelect(if (mood == selected) null else mood) },
                label = { Text("${mood.emoji} ${state.strings.get(mood.labelRes)}") },
            )
        }
    }
}
