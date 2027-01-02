package com.mewori.desktop

import com.mewori.app.data.local.db.MeworiDatabase
import java.io.File
import java.nio.ByteBuffer
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.zip.ZipFile

/**
 * Brings data from an unencrypted Android `.mewori` backup. The database is only staged
 * here and swapped in on the next start, while nothing has it open.
 * Photos, videos and voice notes are not imported.
 */
object BackupImport {
    private fun staged(dir: File) = File(dir, "import-pending.db")

    fun stage(backup: File, dir: File): Result<Unit> = runCatching {
        ZipFile(backup).use { zip ->
            val entry = requireNotNull(zip.getEntry("db/mewori.db")) { "No database in this backup" }
            val temp = File(dir, "import.tmp")
            zip.getInputStream(entry).use { Files.copy(it, temp.toPath(), StandardCopyOption.REPLACE_EXISTING) }
            val header = temp.inputStream().use { it.readNBytes(100) }
            val version = if (header.size == 100) ByteBuffer.wrap(header, 60, 4).int else -1
            require(String(header, 0, 15.coerceAtMost(header.size)) == "SQLite format 3" && version in 1..MeworiDatabase.SCHEMA_VERSION) {
                temp.delete()
                "Unsupported database version $version (newest known is ${MeworiDatabase.SCHEMA_VERSION})"
            }
            Files.move(temp.toPath(), staged(dir).toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    fun applyPending(dir: File) {
        val pending = staged(dir)
        if (!pending.isFile) return
        val database = File(dir, "mewori.db")
        // Keep the previous data, including what is still in the write-ahead log.
        listOf("", "-wal", "-shm").forEach { suffix ->
            val current = File(database.path + suffix)
            if (current.exists()) {
                Files.move(current.toPath(), File(database.path + ".before-import" + suffix).toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        }
        Files.move(pending.toPath(), database.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }
}
