package com.mewori.desktop

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mewori.app.core.util.CycleCalculator
import com.mewori.app.data.local.datastore.AppLanguage
import com.mewori.app.data.local.datastore.CalendarSystem
import com.mewori.app.data.local.datastore.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

@Composable
fun ColumnScope.CycleScreen(state: AppState) {
    val logs by live(emptyList()) { state.graph.cycle.observeAllLogs() }
    val prefs = state.prefs
    val status = CycleCalculator.currentStatus(
        CycleCalculator.effectiveLastStartEpochDay(logs, prefs.lastPeriodStartEpochDay),
        prefs.cycleLengthDays,
        prefs.periodDurationDays,
        LocalDate.now(),
    )
    Title(state.strings["cycle_card_title"])
    status?.let {
        Text(state.strings["cycle_day_progress_short", it.cycleDay, it.cycleLengthDays])
        Text(state.strings["cycle_phase_${it.phase.name.lowercase()}"])
    }
    DateBar(state)
    Button(onClick = {
        val day = state.date.toEpochDay()
        state.graph.write { state.graph.cycle.logPeriodStart(day, prefs.periodDurationDays) }
    }) { Text(state.strings["cycle_last_start_short"]) }
    LazyColumn(Modifier.weight(1f)) {
        items(logs, key = { it.id }) { log ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(state.formatDate(LocalDate.ofEpochDay(log.startEpochDay)), Modifier.weight(1f))
                TextButton(onClick = { state.graph.write { state.graph.cycle.deleteLog(log.id) } }) { Text("✕") }
            }
        }
    }
}

@Composable
fun ColumnScope.SearchScreen(state: AppState) {
    var query by remember { mutableStateOf("") }
    val tasks by live(emptyList()) { state.graph.tasks.observeUpcoming(0L, 5000, true) }
    val pages by live(emptyList()) { state.graph.pages.observeAllPages() }
    val diary by live(emptyList()) { state.graph.diary.observeAllEntries() }
    val hits: List<Triple<Long, Screen, String>> = if (query.isBlank()) {
        emptyList()
    } else {
        fun match(vararg texts: String) = texts.any { it.contains(query.trim(), ignoreCase = true) }
        tasks.filter { match(it.first.title, it.first.notes) }.map { Triple(it.second, Screen.DAY, it.first.title) } +
            pages.filter { match(it.noteText) }.map { Triple(it.epochDay, Screen.DAY, it.noteText.take(120)) } +
            diary.filter { match(it.title, it.content) }.map { Triple(it.epochDay, Screen.DIARY, it.title.ifBlank { it.content.take(120) }) }
    }
    Title(state.strings["search_title"])
    OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(state.strings["search_title"]) })
    if (query.isNotBlank() && hits.isEmpty()) Text(state.strings["search_no_results"], Modifier.padding(vertical = 8.dp))
    LazyColumn(Modifier.weight(1f)) {
        items(hits) { (day, target, text) ->
            val date = LocalDate.ofEpochDay(day)
            Text(
                "${state.formatDate(date)}  ${text.replace('\n', ' ')}",
                Modifier.fillMaxWidth().clickable {
                    state.selectDate(date)
                    state.open(target)
                }.padding(vertical = 8.dp),
            )
        }
    }
}

@Composable
fun ColumnScope.SettingsScreen(state: AppState) {
    val graph = state.graph
    val prefs = state.prefs
    val scope = rememberCoroutineScope()
    var path by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val gap = Arrangement.spacedBy(8.dp)

    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = gap) {
        Title(state.strings["settings_title"])

        Section(state.strings["settings_theme_title"])
        Row(horizontalArrangement = gap) {
            listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK).forEach { mode ->
                FilterChip(prefs.themeMode == mode, { graph.write { graph.preferences.setThemeMode(mode) } }, { Text(state.strings["settings_theme_${mode.name.lowercase()}"]) })
            }
        }

        Section(state.strings["settings_language_title"])
        FlowRow(horizontalArrangement = gap) {
            AppLanguage.selectableLanguages.forEach { language ->
                FilterChip(
                    prefs.appLanguage == language,
                    { graph.write { graph.preferences.setAppLanguage(language) } },
                    { Text(language.nativeLabel ?: state.strings["settings_language_system"]) },
                )
            }
        }

        Section(state.strings["settings_calendar_section"])
        FlowRow(horizontalArrangement = gap) {
            CalendarSystem.entries.forEach { system ->
                FilterChip(prefs.calendarSystem == system, { graph.write { graph.preferences.setCalendarSystem(system) } }, { Text(state.strings["calendar_system_${system.name.lowercase()}"]) })
            }
        }
        Toggle(state.strings["settings_week_start_title"], prefs.weekStartsOnMonday) { graph.write { graph.preferences.setWeekStartsOnMonday(it) } }
        Toggle(state.strings["settings_time_format_12h_title"], !prefs.use24HourTime) { graph.write { graph.preferences.setUse24HourTime(!it) } }
        Toggle(state.strings["settings_cycle_tracking_title"], prefs.cycleTrackingEnabled) { graph.write { graph.preferences.setCycleTrackingEnabled(it) } }

        Section(state.strings["settings_backup_title"])
        Text(state.strings["desktop_import_desc"])
        if (message.isNotEmpty()) Text(message, color = MaterialTheme.colorScheme.primary)
        FlowRow(itemVerticalAlignment = Alignment.CenterVertically, horizontalArrangement = gap) {
            OutlinedTextField(path, { path = it }, Modifier.width(420.dp), singleLine = true, label = { Text(state.strings["desktop_import_path"]) })
            Button(enabled = path.isNotBlank(), onClick = {
                scope.launch {
                    val result = withContext(Dispatchers.IO) { BackupImport.stage(File(path.trim()), graph.dir) }
                    result.onFailure { System.err.println("Mewori: import failed: $it") }
                    message = state.strings[if (result.isSuccess) "desktop_import_ready" else "desktop_import_failed"]
                }
            }) { Text(state.strings["settings_backup_import"]) }
        }
    }
}

@Composable
private fun Toggle(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Switch(value, onChange)
        Text("  $label")
    }
}
