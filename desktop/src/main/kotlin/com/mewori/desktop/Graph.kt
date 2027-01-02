package com.mewori.desktop

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.mewori.app.data.local.datastore.UserPreferencesDataStore
import com.mewori.app.data.local.db.DatabaseMigrations
import com.mewori.app.data.local.db.MeworiDatabase
import com.mewori.app.data.repository.CalendarRepositoryImpl
import com.mewori.app.data.repository.CycleLogRepositoryImpl
import com.mewori.app.data.repository.DailyPageRepositoryImpl
import com.mewori.app.data.repository.DiaryRepositoryImpl
import com.mewori.app.data.repository.HabitRepositoryImpl
import com.mewori.app.data.repository.SpecialDayRepositoryImpl
import com.mewori.app.data.repository.StickerRepositoryImpl
import com.mewori.app.data.repository.TaskRepositoryImpl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.File
import java.util.Locale

fun dataDirectory(): File {
    val base = System.getenv("XDG_DATA_HOME")?.takeIf { it.isNotBlank() }
        ?: (System.getProperty("user.home") + "/.local/share")
    return File(base, "mewori").apply { mkdirs() }
}

class DesktopContext(override val filesDir: File) : Context() {
    @Volatile
    var strings = Strings(Locale.getDefault())
    override fun getString(resId: Int): String = strings.get(resId)
}

/** Hand-written dependency graph; Android builds the same objects with Hilt. */
class Graph(val dir: File) {
    val context = DesktopContext(dir)

    private val database = Room.databaseBuilder<MeworiDatabase>(File(dir, MeworiDatabase.DATABASE_NAME).absolutePath)
        .setDriver(BundledSQLiteDriver())
        .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()

    val preferences = UserPreferencesDataStore(
        context,
        PreferenceDataStoreFactory.create { File(dir, "mewori_preferences.preferences_pb") },
    )

    val tasks = TaskRepositoryImpl(
        context, database, database.taskDao(), database.taskCompletionDao(), database.taskExclusionDao(), preferences,
    )
    val habits = HabitRepositoryImpl(database, database.habitDao(), database.habitLogDao(), preferences)
    val pages = DailyPageRepositoryImpl(context, database, database.dailyPageDao(), preferences)
    val diary = DiaryRepositoryImpl(
        context, database, database.diaryEntryDao(), database.diaryExtraPageDao(), database.diaryReferenceDao(),
        database.stickerPlacementDao(), database.mediaAttachmentDao(), database.voiceNoteDao(), pages,
    )
    val stickers = StickerRepositoryImpl(database.stickerPlacementDao())
    val specialDays = SpecialDayRepositoryImpl(context, database.specialDayDao())
    val cycle = CycleLogRepositoryImpl(database, database.cycleLogDao(), preferences)
    val calendar = CalendarRepositoryImpl(
        database.dailyPageDao(), tasks, habits, database.pageDrawingDao(), database.voiceNoteDao(),
        database.extraPageDao(), database.mediaAttachmentDao(), database.stickerPlacementDao(),
        database.diaryEntryDao(), database.diaryExtraPageDao(), preferences,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val writes = Channel<suspend () -> Unit>(Channel.UNLIMITED)
    private val writer = scope.launch {
        for (write in writes) {
            runCatching { write() }.onFailure { System.err.println("Mewori: save failed: $it") }
        }
    }

    /** Runs database writes one at a time, in order, independent of which screen is open. */
    fun write(block: suspend () -> Unit) {
        writes.trySend(block)
    }

    fun close() {
        writes.close()
        runBlocking { writer.join() }
        database.close()
    }
}
