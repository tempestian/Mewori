package com.mewori.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mewori.app.data.local.datastore.ThemeMode
import com.mewori.app.data.local.datastore.UserPreferences
import dev.nucleusframework.application.DecoratedWindow
import dev.nucleusframework.application.NucleusBackend
import dev.nucleusframework.application.nucleusApplication
import dev.nucleusframework.core.runtime.SingleInstanceManager
import dev.nucleusframework.window.NucleusDecoratedWindowTheme
import dev.nucleusframework.window.TitleBar
import java.time.LocalDate
import java.util.Locale

enum class Screen { DAY, CALENDAR, PLANNED, DIARY, HABITS, CYCLE, SEARCH, SETTINGS }

fun main() {
    val dir = dataDirectory()
    // One running copy per data folder. The default lock lives in the temp folder, which can differ between shells.
    SingleInstanceManager.configuration = SingleInstanceManager.Configuration(dir.toPath(), "mewori")

    nucleusApplication(backend = NucleusBackend.Tao) {
        // Only the first copy gets here, so a pending import never replaces a database that is in use.
        val graph = remember {
            BackupImport.applyPending(dir)
            Graph(dir).also { if (System.getenv("MEWORI_SELFTEST") != null) selfTest(it) }
        }
        val prefs by graph.preferences.preferencesFlow.collectAsState(UserPreferences())
        val dark = when (prefs.themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK, ThemeMode.AMOLED -> true
        }
        LaunchedEffect(Unit) { runReminders(graph) }
        NucleusDecoratedWindowTheme(isDark = dark) {
            DecoratedWindow(
                onCloseRequest = {
                    graph.close()
                    exitApplication()
                },
                title = "Mewori",
            ) {
                TitleBar { Text("Mewori", Modifier.align(Alignment.CenterHorizontally), color = if (dark) Color.White else Color.Black) }
                App(graph, prefs, dark)
            }
        }
    }
}

@Composable
private fun App(graph: Graph, prefs: UserPreferences, dark: Boolean) {
    val locale = remember(prefs.appLanguage) { prefs.appLanguage.tag?.let(Locale::forLanguageTag) ?: Locale.getDefault() }
    val strings = remember(locale) { Strings(locale).also { graph.context.strings = it } }
    var screen by remember {
        mutableStateOf(Screen.entries.firstOrNull { it.name == System.getenv("MEWORI_SCREEN") } ?: Screen.DAY)
    }
    var date by remember { mutableStateOf(LocalDate.now()) }

    val accent = Color(prefs.colorTheme.previewColorArgb)
    val colors = if (dark) {
        darkColorScheme(primary = accent, onPrimary = Color.White, secondaryContainer = accent.copy(alpha = 0.35f))
    } else {
        lightColorScheme(
            primary = accent,
            secondaryContainer = accent.copy(alpha = 0.22f),
            background = Color(0xFFFFF8F0),
            surface = Color(0xFFFFF8F0),
        )
    }
    val state = AppState(graph, prefs, strings, date, { date = it }, { screen = it })

    val direction = if (locale.language == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr

    MaterialTheme(colorScheme = colors) {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            Surface(Modifier.fillMaxSize()) {
                Row {
                    Column(Modifier.width(170.dp).fillMaxHeight().background(accent.copy(alpha = 0.10f)).padding(8.dp)) {
                        val labels = listOf(
                            Screen.DAY to strings["calendar_agenda_open_daily_page"],
                            Screen.CALENDAR to strings["nav_tab_calendar"],
                            Screen.PLANNED to strings["nav_tab_upcoming"],
                            Screen.DIARY to strings["nav_tab_diary"],
                            Screen.HABITS to strings["habit_badge_label"],
                            Screen.CYCLE to strings["cycle_card_title"],
                            Screen.SEARCH to strings["search_title"],
                            Screen.SETTINGS to strings["settings_title"],
                        )
                        labels.filter { it.first != Screen.CYCLE || prefs.cycleTrackingEnabled }.forEach { (target, label) ->
                            TextButton(onClick = { screen = target }, Modifier.fillMaxWidth()) {
                                Text(label, Modifier.fillMaxWidth(), fontWeight = if (screen == target) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.fillMaxSize().padding(end = 16.dp, top = 12.dp, bottom = 12.dp)) {
                        when (screen) {
                            Screen.DAY -> DayScreen(state)
                            Screen.CALENDAR -> CalendarScreen(state)
                            Screen.PLANNED -> PlannedScreen(state)
                            Screen.DIARY -> DiaryScreen(state)
                            Screen.HABITS -> HabitsScreen(state)
                            Screen.CYCLE -> CycleScreen(state)
                            Screen.SEARCH -> SearchScreen(state)
                            Screen.SETTINGS -> SettingsScreen(state)
                        }
                    }
                }
            }
        }
    }
}

class AppState(
    val graph: Graph,
    val prefs: UserPreferences,
    val strings: Strings,
    val date: LocalDate,
    val selectDate: (LocalDate) -> Unit,
    val open: (Screen) -> Unit,
)
