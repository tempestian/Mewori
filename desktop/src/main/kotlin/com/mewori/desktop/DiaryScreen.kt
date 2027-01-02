package com.mewori.desktop

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mewori.app.domain.model.DiaryEntry
import kotlinx.coroutines.flow.first
import java.time.LocalDate

@Composable
fun ColumnScope.DiaryScreen(state: AppState) {
    val entries by live(emptyList()) { state.graph.diary.observeAllEntries() }
    DateBar(state)
    BoxWithConstraints(Modifier.weight(1f)) {
        val listWidth = minOf(260.dp, maxWidth * 0.35f)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LazyColumn(Modifier.width(listWidth)) {
                items(entries, key = { it.epochDay }) { entry ->
                    val date = LocalDate.ofEpochDay(entry.epochDay)
                    Column(Modifier.fillMaxWidth().clickable { state.selectDate(date) }.padding(vertical = 8.dp)) {
                        Text("${entry.mood?.emoji.orEmpty()} ${entry.title.ifBlank { state.strings["diary_untitled"] }}")
                        Text(state.formatDate(date))
                    }
                }
            }
            DiaryEditor(state, state.date.toEpochDay())
        }
    }
}

@Composable
private fun DiaryEditor(state: AppState, day: Long) {
    var entry by remember(day) { mutableStateOf<DiaryEntry?>(null) }
    LaunchedEffect(day) { entry = state.graph.diary.observeEntry(day).first() ?: DiaryEntry(epochDay = day) }
    val current = entry ?: return

    fun change(next: DiaryEntry) {
        val stamped = next.copy(updatedAtMillis = System.currentTimeMillis())
        entry = stamped
        state.graph.write { state.graph.diary.saveEntry(stamped) }
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MoodRow(state, current.mood) { change(current.copy(mood = it)) }
        OutlinedTextField(
            current.title,
            { change(current.copy(title = it)) },
            Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text(state.strings["diary_title_hint"]) },
        )
        StickerBoard(state, day, StickerPage.DIARY, Modifier.weight(1f)) {
            OutlinedTextField(current.content, { change(current.copy(content = it)) }, Modifier.fillMaxSize())
        }
        TextButton(onClick = {
            state.graph.write { state.graph.diary.deleteEntry(day) }
            entry = DiaryEntry(epochDay = day)
        }) { Text(state.strings["action_delete"]) }
    }
}
