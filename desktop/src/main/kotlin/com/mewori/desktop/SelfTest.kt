package com.mewori.desktop

import com.mewori.app.domain.model.DiaryEntry
import com.mewori.app.domain.model.HabitItem
import com.mewori.app.domain.model.PlacedSticker
import com.mewori.app.domain.model.SpecialDayRepeat
import com.mewori.app.domain.model.StickerCatalog
import com.mewori.app.domain.model.TaskItem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.time.LocalDate
import kotlin.system.exitProcess

/** CI check: writes through the shared repositories and reads everything back. */
fun selfTest(graph: Graph) {
    runCatching {
        runBlocking {
            val day = LocalDate.now().toEpochDay()
            val id = graph.tasks.saveTask(TaskItem(epochDay = day, title = "Water the plants", repeatRule = SpecialDayRepeat.DAILY))
            graph.tasks.setTaskCompletedForDay(id, day, true)
            check(graph.tasks.observeTasksForDay(day).first().single { it.id == id }.isCompleted) { "task" }

            val habit = graph.habits.saveHabit(HabitItem(title = "Read"))
            graph.habits.toggleYesNoHabit(habit, day)
            check(graph.habits.observeHabitsForDay(day).first().single().isDone) { "habit" }

            graph.pages.updateNoteText(day, "Written by the desktop self-test")
            check(graph.pages.observePage(day).first().noteText.startsWith("Written")) { "note" }

            graph.diary.saveEntry(DiaryEntry(epochDay = day, title = "First desktop entry"))
            check(graph.diary.observeEntry(day).first()?.title == "First desktop entry") { "diary" }

            val sticker = graph.stickers.saveSticker(PlacedSticker(epochDay = day, stickerId = StickerCatalog.allStickers.first().id))
            check(graph.stickers.observeStickers(day).first().single().id == sticker) { "sticker" }
        }
    }.onSuccess { println("SELFTEST OK") }.onFailure {
        it.printStackTrace()
        exitProcess(1)
    }
}
