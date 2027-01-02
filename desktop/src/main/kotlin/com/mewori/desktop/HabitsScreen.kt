package com.mewori.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mewori.app.domain.model.HabitItem
import com.mewori.app.domain.model.HabitType
import java.time.LocalDate

@Composable
fun ColumnScope.HabitsScreen(state: AppState) {
    val habits by live(emptyList()) { state.graph.habits.observeAllHabits(true) }
    var title by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("") }
    // Turkish and most European keyboards type a decimal comma.
    val count = target.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 }
    val validTarget = target.isBlank() || count != null
    val validTime = time.isBlank() || parseTime(time) != null

    Title(state.strings["habit_badge_label"])
    FlowRow(itemVerticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(title, { title = it }, Modifier.width(260.dp), singleLine = true, label = { Text(state.strings["habit_editor_title_label"]) })
        OutlinedTextField(target, { target = it }, Modifier.width(140.dp), singleLine = true, isError = !validTarget, label = { Text(state.strings["habit_target_label"]) })
        OutlinedTextField(time, { time = it }, Modifier.width(110.dp), singleLine = true, isError = !validTime, label = { Text(state.strings["desktop_time_hint"]) })
        Button(enabled = title.isNotBlank() && validTarget && validTime, onClick = {
            val at = parseTime(time)
            val habit = HabitItem(
                title = title.trim(),
                habitType = if (count != null) HabitType.COUNTABLE else HabitType.YES_NO,
                targetValue = count ?: 1.0,
                alarmEnabled = at != null,
                alarmHour = at?.hour,
                alarmMinute = at?.minute,
            )
            state.graph.write { state.graph.habits.saveHabit(habit) }
            title = ""
            target = ""
            time = ""
        }) { Text(state.strings["calendar_quick_add_task_confirm"]) }
    }
    LazyColumn(Modifier.weight(1f)) {
        items(habits, key = { it.id }) { habit ->
            val today = LocalDate.now().toEpochDay()
            val stats by live(null, habit.id, today) { state.graph.habits.observeHabitStats(habit.id, today) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(habit.title + if (habit.isArchived) " (${state.strings["habit_archived_badge"]})" else "", Modifier.weight(1f))
                stats?.let { Text("🔥 ${it.currentStreak}   ${state.strings["habit_stat_best_streak"]}: ${it.bestStreak}   ${state.strings["habit_stat_rate_30d"]}: ${(it.completionRate30d * 100).toInt()}%") }
                TextButton(onClick = { state.graph.write { state.graph.habits.setHabitArchived(habit.id, !habit.isArchived) } }) {
                    Text(state.strings[if (habit.isArchived) "habit_action_restore" else "habit_action_archive"])
                }
                TextButton(onClick = { state.graph.write { state.graph.habits.deleteHabit(habit.id) } }) { Text("✕") }
            }
        }
    }
}
