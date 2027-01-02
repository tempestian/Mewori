package com.mewori.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mewori.app.domain.model.DailyMood
import com.mewori.app.domain.model.HabitItem
import com.mewori.app.domain.model.HabitType
import com.mewori.app.domain.model.PlanItemType
import com.mewori.app.domain.model.SpecialDayRepeat
import com.mewori.app.domain.model.TaskItem
import kotlinx.coroutines.flow.first

@Composable
fun ColumnScope.DayScreen(state: AppState) {
    val graph = state.graph
    val day = state.date.toEpochDay()
    val tasks by live(emptyList(), day) { graph.tasks.observeTasksForDay(day) }
    val habits by live(emptyList(), day) { graph.habits.observeHabitsForDay(day) }
    val special by live(emptyList(), day) { graph.specialDays.observeForDay(day) }
    val page by live(null, day) { graph.pages.observePage(day) }

    DateBar(state)
    MoodRow(state, DailyMood.fromId(page?.mood)) { mood -> graph.write { graph.pages.updateMood(day, mood?.id) } }
    NewTask(state)
    LazyColumn(Modifier.weight(1f)) {
        items(special, key = { "special-${it.id}" }) { Text("★ ${it.title}") }
        items(tasks, key = { "task-${it.id}" }) { task -> TaskRow(state, task, day) }
        items(habits, key = { "habit-${it.habit.id}" }) { entry ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (entry.habit.habitType == HabitType.COUNTABLE) {
                    TextButton(onClick = { graph.write { graph.habits.adjustCountableHabit(entry.habit.id, day, -entry.habit.effectiveStepValue) } }) { Text("−") }
                    TextButton(onClick = { graph.write { graph.habits.adjustCountableHabit(entry.habit.id, day, entry.habit.effectiveStepValue) } }) { Text("+") }
                    Text("↻ ${entry.habit.title}: ${HabitItem.formatValue(entry.currentValue)} / ${HabitItem.formatValue(entry.habit.effectiveTargetValue)} ${entry.habit.unit}")
                } else {
                    Checkbox(entry.isDone, onCheckedChange = { graph.write { graph.habits.toggleYesNoHabit(entry.habit.id, day) } })
                    Text("↻ ${entry.habit.title}")
                }
            }
        }
    }
    StickerBoard(state, day, StickerPage.DAY, Modifier.weight(1f)) { NoteEditor(state, day) }
}

@Composable
private fun TaskRow(state: AppState, task: TaskItem, day: Long) {
    val graph = state.graph
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (task.effectiveCheckable) {
            Checkbox(task.isCompleted, onCheckedChange = { done -> graph.write { graph.tasks.setTaskCompletedForDay(task.id, day, done) } })
        } else {
            Text("🔔  ")
        }
        val time = task.formattedAlarmTime(state.prefs.use24HourTime)
        Text(listOfNotNull(time, task.title).joinToString("  "), Modifier.weight(1f))
        if (task.isRepeating) Text(state.strings.get(task.repeatRule.labelRes))
        TextButton(onClick = {
            graph.write {
                if (task.isRepeating) graph.tasks.deleteRepeatingTaskOccurrence(task.id, day) else graph.tasks.deleteTask(task.id)
            }
        }) { Text("✕") }
        if (task.isRepeating) {
            TextButton(onClick = { graph.write { graph.tasks.deleteRepeatingTaskFromDay(task.id, day) } }) { Text("✕ ▶") }
        }
    }
}

@Composable
private fun NewTask(state: AppState) {
    var title by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf(SpecialDayRepeat.NONE) }
    var reminder by remember { mutableStateOf(false) }
    val validTime = time.isBlank() || parseTime(time) != null

    FlowRow(itemVerticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(title, { title = it }, Modifier.weight(1f).widthIn(min = 240.dp), singleLine = true, label = { Text(state.strings["task_editor_title_label"]) })
        OutlinedTextField(time, { time = it }, Modifier.width(110.dp), singleLine = true, isError = !validTime, label = { Text(state.strings["desktop_time_hint"]) })
        TextButton(onClick = { repeat = SpecialDayRepeat.entries[(repeat.ordinal + 1) % SpecialDayRepeat.entries.size] }) {
            Text(state.strings.get(repeat.labelRes))
        }
        FilterChip(reminder, onClick = { reminder = !reminder }, label = { Text("🔔") })
        Button(
            enabled = title.isNotBlank() && validTime,
            onClick = {
                val at = parseTime(time)
                val task = TaskItem(
                    epochDay = state.date.toEpochDay(),
                    title = title.trim(),
                    alarmEnabled = at != null,
                    alarmHour = at?.hour,
                    alarmMinute = at?.minute,
                    repeatRule = repeat,
                    itemType = if (reminder) PlanItemType.REMINDER else PlanItemType.TASK,
                    isCheckable = !reminder,
                )
                state.graph.write { state.graph.tasks.saveTask(task) }
                title = ""
                time = ""
            },
        ) { Text(state.strings["calendar_quick_add_task_confirm"]) }
    }
}

@Composable
private fun NoteEditor(state: AppState, day: Long) {
    var text by remember(day) { mutableStateOf("") }
    var loaded by remember(day) { mutableStateOf(false) }
    LaunchedEffect(day) {
        text = state.graph.pages.observePage(day).first().noteText
        loaded = true
    }
    OutlinedTextField(
        value = text,
        onValueChange = { value ->
            text = value
            state.graph.write { state.graph.pages.updateNoteText(day, value) }
        },
        enabled = loaded,
        label = { Text(state.strings["calendar_agenda_note_label"]) },
        modifier = Modifier.fillMaxSize(),
    )
}
