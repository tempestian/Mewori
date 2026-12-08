package com.mewori.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BackupManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createFakeSqliteDb(name: String = "mewori.db"): File {
        val db = tempFolder.newFile(name)
        db.writeBytes("SQLite format 3\u0000dummy-mewori-db-payload-12345".toByteArray(Charsets.US_ASCII))
        return db
    }

    @Test
    fun meworiArchive_roundTrip_writesMagicHeaderManifestAndVerifiesSha256() {
        val db = createFakeSqliteDb()
        val photo = tempFolder.newFile("sample.jpg").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }
        val manifest = MeworiBackupManifest(
            formatVersion = 1,
            appVersionName = "0.4.1",
            appVersionCode = 23,
            dbSchemaVersion = 14,
            dbSha256 = BackupManager.sha256Hex(db),
            mediaCount = 1,
        )

        val out = ByteArrayOutputStream()
        BackupManager.writeMeworiArchive(
            outputStream = out,
            manifest = manifest,
            dbFile = db,
            prefsFile = null,
            mediaEntries = listOf("media/note_media/sample.jpg" to photo),
        )
        val bytes = out.toByteArray()
        assertTrue(bytes.take(BackupManager.MAGIC_HEADER.size).toByteArray().contentEquals(BackupManager.MAGIC_HEADER))

        val staging = tempFolder.newFolder("extract_ok")
        assertTrue(BackupManager.extractAndVerifyArchive(ByteArrayInputStream(bytes), staging))
        assertEquals(db.readBytes().toList(), File(staging, BackupManager.DB_ENTRY).readBytes().toList())
        assertEquals(photo.readBytes().toList(), File(staging, "media/note_media/sample.jpg").readBytes().toList())
    }

    @Test
    fun meworiArchive_rejectsTamperedDbHash() {
        val db = createFakeSqliteDb("tampered.db")
        val badManifest = MeworiBackupManifest(
            dbSha256 = "0000000000000000000000000000000000000000000000000000000000000000",
        )
        val out = ByteArrayOutputStream()
        BackupManager.writeMeworiArchive(out, badManifest, db, null, emptyList())

        val staging = tempFolder.newFolder("extract_bad_hash")
        assertFalse(BackupManager.extractAndVerifyArchive(ByteArrayInputStream(out.toByteArray()), staging))
    }

    @Test
    fun legacyZipBackup_importsBackwardsCompatibly() {
        val db = createFakeSqliteDb("legacy.db")
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry(BackupManager.DB_ENTRY))
            zip.write(db.readBytes())
            zip.closeEntry()
        }

        val staging = tempFolder.newFolder("extract_legacy")
        assertTrue(BackupManager.extractAndVerifyArchive(ByteArrayInputStream(out.toByteArray()), staging))
        assertEquals(db.readBytes().toList(), File(staging, BackupManager.DB_ENTRY).readBytes().toList())
    }

    @Test
    fun unknownBinaryFile_isRejectedCleanly() {
        val staging = tempFolder.newFolder("extract_invalid")
        val garbage = ByteArrayInputStream("NOT_A_MEWORI_OR_ZIP_FILE".toByteArray())
        assertFalse(BackupManager.extractAndVerifyArchive(garbage, staging))
    }

    @Test(expected = SecurityException::class)
    fun zipSlipPathTraversal_isBlocked() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("../../evil.txt"))
            zip.write("malicious".toByteArray())
            zip.closeEntry()
        }
        val staging = tempFolder.newFolder("extract_zipslip")
        BackupManager.extractAndVerifyArchive(ByteArrayInputStream(out.toByteArray()), staging)
    }

    @Test
    fun futureDbSchemaVersion_isRejected() {
        val db = createFakeSqliteDb("future.db")
        val futureManifest = MeworiBackupManifest(
            formatVersion = BackupManager.CURRENT_FORMAT_VERSION,
            dbSchemaVersion = BackupManager.CURRENT_DB_SCHEMA_VERSION + 1,
            dbSha256 = BackupManager.sha256Hex(db),
        )
        val out = ByteArrayOutputStream()
        BackupManager.writeMeworiArchive(out, futureManifest, db, null, emptyList())

        val staging = tempFolder.newFolder("extract_future_schema")
        assertFalse(BackupManager.extractAndVerifyArchive(ByteArrayInputStream(out.toByteArray()), staging))
    }

    @Test
    fun unsupportedFormatVersion_isRejected() {
        val db = createFakeSqliteDb("future_fmt.db")
        val futureManifest = MeworiBackupManifest(
            formatVersion = BackupManager.CURRENT_FORMAT_VERSION + 1,
            dbSchemaVersion = BackupManager.CURRENT_DB_SCHEMA_VERSION,
            dbSha256 = BackupManager.sha256Hex(db),
        )
        val out = ByteArrayOutputStream()
        BackupManager.writeMeworiArchive(out, futureManifest, db, null, emptyList())

        val staging = tempFolder.newFolder("extract_future_fmt")
        assertFalse(BackupManager.extractAndVerifyArchive(ByteArrayInputStream(out.toByteArray()), staging))
    }

    @Test
    fun oversizedManifest_isRejected() {
        val db = createFakeSqliteDb("big_manifest.db")
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry(BackupManager.DB_ENTRY))
            zip.write(db.readBytes())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry(BackupManager.MANIFEST_ENTRY))
            val padding = "x".repeat((BackupManager.MAX_MANIFEST_BYTES + 1024).toInt())
            zip.write("""{"appVersionName":"$padding"}""".toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        val staging = tempFolder.newFolder("extract_big_manifest")
        assertFalse(BackupManager.extractAndVerifyArchive(ByteArrayInputStream(out.toByteArray()), staging))
    }
}
