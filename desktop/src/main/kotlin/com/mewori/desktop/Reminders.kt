package com.mewori.desktop

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalDateTime

/** Desktop notifications for tasks and habits with a time. Only works while the app is open. */
suspend fun runReminders(graph: Graph) {
    val sent = HashSet<String>()
    while (true) {
        runCatching {
            val now = LocalDateTime.now()
            val day = LocalDate.now().toEpochDay()
            graph.tasks.observeTasksForDay(day).first()
                .filter { it.alarmEnabled && !it.isCompleted && it.alarmHour == now.hour && it.alarmMinute == now.minute }
                .forEach { if (sent.add("task-${it.id}-$day")) notify(it.title, it.notes) }
            graph.habits.observeHabitsForDay(day).first()
                .filter { it.habit.alarmEnabled && !it.isDone && it.habit.alarmHour == now.hour && it.habit.alarmMinute == now.minute }
                .forEach { if (sent.add("habit-${it.habit.id}-$day")) notify(it.habit.title, it.habit.notes) }
        }.onFailure { System.err.println("Mewori: reminder check failed: $it") }
        delay(20_000)
    }
}

private fun notify(title: String, body: String) {
    runCatching { ProcessBuilder("notify-send", "--app-name=Mewori", "--urgency=critical", "--", title, body).start() }
        .onFailure { System.err.println("Mewori: notify-send is not available: $title") }
}
