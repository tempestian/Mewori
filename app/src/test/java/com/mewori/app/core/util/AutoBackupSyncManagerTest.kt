package com.mewori.app.core.util

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.KeyGenerator

class AutoBackupSyncManagerTest {

    @Test
    fun `shouldPromptAutoImport returns false when remote file is empty`() {
        assertFalse(
            AutoBackupSyncManager.shouldPromptAutoImport(
                remoteLastModifiedMillis = 10_000L,
                remoteSizeBytes = 0L,
                lastExportedAtMillis = 5_000L,
                lastSyncSignature = null,
            ),
        )
    }

    @Test
    fun `shouldPromptAutoImport returns false when signature matches last exported or ignored file`() {
        val sig = AutoBackupSyncManager.buildSignature(20_000L, 4096L)
        assertFalse(
            AutoBackupSyncManager.shouldPromptAutoImport(
                remoteLastModifiedMillis = 20_000L,
                remoteSizeBytes = 4096L,
                lastExportedAtMillis = 10_000L,
                lastSyncSignature = sig,
            ),
        )
    }

    @Test
    fun `shouldPromptAutoImport returns true when remote file is newer beyond skew tolerance`() {
        val oldSig = AutoBackupSyncManager.buildSignature(10_000L, 2048L)
        assertTrue(
            AutoBackupSyncManager.shouldPromptAutoImport(
                remoteLastModifiedMillis = 15_000L,
                remoteSizeBytes = 2500L,
                lastExportedAtMillis = 10_000L,
                lastSyncSignature = oldSig,
            ),
        )
    }

    @Test
    fun `shouldPromptAutoImport returns false when remote file is older or within skew tolerance`() {
        assertFalse(
            AutoBackupSyncManager.shouldPromptAutoImport(
                remoteLastModifiedMillis = 11_000L,
                remoteSizeBytes = 2500L,
                lastExportedAtMillis = 10_000L,
                lastSyncSignature = null,
            ),
        )
        assertFalse(
            AutoBackupSyncManager.shouldPromptAutoImport(
                remoteLastModifiedMillis = 9_000L,
                remoteSizeBytes = 2500L,
                lastExportedAtMillis = 10_000L,
                lastSyncSignature = null,
            ),
        )
    }

    @Test
    fun `shouldPromptAutoImport returns true on fresh device with existing remote backup`() {
        assertTrue(
            AutoBackupSyncManager.shouldPromptAutoImport(
                remoteLastModifiedMillis = 15_000L,
                remoteSizeBytes = 8192L,
                lastExportedAtMillis = null,
                lastSyncSignature = null,
            ),
        )
    }

    @Test
    fun `manual backup picker suppression tracks balanced begin end and clear`() {
        AutoBackupSyncManager.clearManualBackupPicker()
        assertFalse(AutoBackupSyncManager.isManualBackupPickerActive)

        AutoBackupSyncManager.beginManualBackupPicker()
        assertTrue(AutoBackupSyncManager.isManualBackupPickerActive)

        AutoBackupSyncManager.beginManualBackupPicker()
        AutoBackupSyncManager.endManualBackupPicker()
        assertTrue(AutoBackupSyncManager.isManualBackupPickerActive)

        AutoBackupSyncManager.endManualBackupPicker()
        assertFalse(AutoBackupSyncManager.isManualBackupPickerActive)

        AutoBackupSyncManager.endManualBackupPicker()
        assertFalse(AutoBackupSyncManager.isManualBackupPickerActive)

        AutoBackupSyncManager.beginManualBackupPicker()
        AutoBackupSyncManager.clearManualBackupPicker()
        assertFalse(AutoBackupSyncManager.isManualBackupPickerActive)
    }

    @Test
    fun `runAutoBackupIfSafe aborts export when newer remote backup exists`() = runBlocking {
        var exportCalled = false
        var recordCalled = false

        val exported = AutoBackupSyncManager.runAutoBackupIfSafe(
            hasLocalChanged = { true },
            hasNewerRemoteBackup = { true },
            exportBackup = {
                exportCalled = true
                AutoSyncExportResult(success = true, exportedAtMillis = 1234L, signature = "1234:10")
            },
            onExportSucceeded = { recordCalled = true },
        )

        assertFalse(exported)
        assertFalse(exportCalled)
        assertFalse(recordCalled)
    }

    @Test
    fun `runAutoBackupIfSafe exports and records sync when local changed and no newer remote exists`() = runBlocking {
        var exportCalled = false
        var recordedResult: AutoSyncExportResult? = null

        val exported = AutoBackupSyncManager.runAutoBackupIfSafe(
            hasLocalChanged = { true },
            hasNewerRemoteBackup = { false },
            exportBackup = {
                exportCalled = true
                AutoSyncExportResult(success = true, exportedAtMillis = 5000L, signature = "5000:99")
            },
            onExportSucceeded = { recordedResult = it },
        )

        assertTrue(exported)
        assertTrue(exportCalled)
        assertEquals(5000L, recordedResult?.exportedAtMillis)
        assertEquals("5000:99", recordedResult?.signature)
    }

    @Test
    fun `runAutoBackupIfSafe skips remote check and export when local database is unchanged`() = runBlocking {
        var remoteChecked = false
        var exportCalled = false

        val exported = AutoBackupSyncManager.runAutoBackupIfSafe(
            hasLocalChanged = { false },
            hasNewerRemoteBackup = {
                remoteChecked = true
                false
            },
            exportBackup = {
                exportCalled = true
                AutoSyncExportResult(success = true)
            },
            onExportSucceeded = {},
        )

        assertFalse(exported)
        assertFalse(remoteChecked)
        assertFalse(exportCalled)
    }

    @Test
    fun `runAutoBackupIfSafe reports failure error via onExportFailed when export fails`() = runBlocking {
        var succeededCalled = false
        var failedError: BackupExportError? = null

        val exported = AutoBackupSyncManager.runAutoBackupIfSafe(
            hasLocalChanged = { true },
            hasNewerRemoteBackup = { false },
            exportBackup = {
                AutoSyncExportResult(success = false, error = BackupExportError.TOO_LARGE)
            },
            onExportSucceeded = { succeededCalled = true },
            onExportFailed = { failedError = it },
        )

        assertFalse(exported)
        assertFalse(succeededCalled)
        assertEquals(BackupExportError.TOO_LARGE, failedError)
    }

    @Test
    fun `runAutoBackupIfSafe normalizes NONE error to FAILED when export returns unsuccessful`() = runBlocking {
        var failedError: BackupExportError? = null

        val exported = AutoBackupSyncManager.runAutoBackupIfSafe(
            hasLocalChanged = { true },
            hasNewerRemoteBackup = { false },
            exportBackup = {
                AutoSyncExportResult(success = false, error = BackupExportError.NONE)
            },
            onExportSucceeded = {},
            onExportFailed = { failedError = it },
        )

        assertFalse(exported)
        assertEquals(BackupExportError.FAILED, failedError)
    }

    @Test
    fun `runAutoBackupIfSafe does not invoke onExportFailed when skipped`() = runBlocking {
        var failedCalled = false

        AutoBackupSyncManager.runAutoBackupIfSafe(
            hasLocalChanged = { false },
            hasNewerRemoteBackup = { false },
            exportBackup = { AutoSyncExportResult(success = false, error = BackupExportError.IO_ERROR) },
            onExportSucceeded = {},
            onExportFailed = { failedCalled = true },
        )
        assertFalse(failedCalled)

        AutoBackupSyncManager.runAutoBackupIfSafe(
            hasLocalChanged = { true },
            hasNewerRemoteBackup = { true },
            exportBackup = { AutoSyncExportResult(success = false, error = BackupExportError.IO_ERROR) },
            onExportSucceeded = {},
            onExportFailed = { failedCalled = true },
        )
        assertFalse(failedCalled)
    }

    @Test
    fun `autoBackupPasswordStore encryptWithKey and decryptWithKey roundTrip and reject tampering`() {
        val keyGen = KeyGenerator.getInstance("AES").apply { init(256) }
        val key = keyGen.generateKey()
        val otherKey = keyGen.generateKey()
        val secret = "Mewori-Super-Secret-2026!"

        val blob = AutoBackupPasswordStore.encryptWithKey(secret, key)
        assertEquals(secret, AutoBackupPasswordStore.decryptWithKey(blob, key))

        // Wrong key must fail decryption cleanly
        assertNull(AutoBackupPasswordStore.decryptWithKey(blob, otherKey))

        // Tampered ciphertext must fail GCM authentication
        val tampered = blob.copyOf()
        tampered[tampered.lastIndex] = (tampered[tampered.lastIndex].toInt() xor 0xFF).toByte()
        assertNull(AutoBackupPasswordStore.decryptWithKey(tampered, key))

        // Truncated blob must return null
        assertNull(AutoBackupPasswordStore.decryptWithKey(byteArrayOf(12, 1, 2, 3), key))
    }
}
