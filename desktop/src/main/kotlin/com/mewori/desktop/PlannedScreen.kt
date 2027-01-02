package com.mewori.desktop

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import com.mewori.app.domain.model.SpecialDay
import com.mewori.app.domain.model.SpecialDayRepeat
import java.time.LocalDate

@Composable
fun ColumnScope.PlannedScreen(state: AppState) {
    val today = LocalDate.now().toEpochDay()
    val tasks by live(emptyList(), today) { state.graph.tasks.observeUpcoming(today, 200, false) }
    val special by live(emptyList(), today) { state.graph.specialDays.observeUpcoming(today, 50) }
    var title by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf(SpecialDayRepeat.YEARLY) }

    Title(state.strings["upcoming_title"])
    FlowRow(itemVerticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(title, { title = it }, Modifier.width(320.dp), singleLine = true, label = { Text(state.strings["special_day_dialog_title"]) })
        Text(state.formatDate(state.date))
        TextButton(onClick = { repeat = SpecialDayRepeat.entries[(repeat.ordinal + 1) % SpecialDayRepeat.entries.size] }) {
            Text(state.strings.get(repeat.labelRes))
        }
        Button(enabled = title.isNotBlank(), onClick = {
            val item = SpecialDay(epochDay = state.date.toEpochDay(), title = title.trim(), repeatRule = repeat)
            state.graph.write { state.graph.specialDays.save(item) }
            title = ""
        }) { Text(state.strings["action_save"]) }
    }
    LazyColumn(Modifier.weight(1f)) {
        items(special, key = { "special-${it.id}" }) { item ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                val next = item.nextOccurrenceOnOrAfter(LocalDate.now()) ?: item.baseDate
                Text("★ ${state.formatDate(next)}  ${item.title}", Modifier.weight(1f))
                TextButton(onClick = { state.graph.write { state.graph.specialDays.delete(item.id) } }) { Text("✕") }
            }
        }
        items(tasks, key = { "task-${it.first.id}" }) { (task, day) ->
            Text(
                "${state.formatDate(LocalDate.ofEpochDay(day))}  ${task.title}",
                Modifier.fillMaxWidth().clickable {
                    state.selectDate(LocalDate.ofEpochDay(day))
                    state.open(Screen.DAY)
                }.padding(vertical = 8.dp),
            )
        }
    }
}
