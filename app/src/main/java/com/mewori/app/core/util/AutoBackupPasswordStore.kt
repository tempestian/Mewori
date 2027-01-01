package com.mewori.app.core.util

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object AutoBackupPasswordStore {

    private const val PREFS_NAME = "mewori_auto_backup_secret"
    private const val KEY_ENCRYPTED_PASSWORD = "encrypted_password_v1"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "mewori_auto_backup_pw_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val IV_LENGTH_BYTES = 12

    fun hasPassword(context: Context): Boolean {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return !sp.getString(KEY_ENCRYPTED_PASSWORD, null).isNullOrBlank()
    }

    fun savePassword(context: Context, password: String): Boolean {
        if (!BackupManager.isValidBackupPassword(password)) return false
        return runCatching {
            val key = getOrCreateKey()
            val blob = encryptWithKey(password, key)
            val encoded = Base64.encodeToString(blob, Base64.NO_WRAP)
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ENCRYPTED_PASSWORD, encoded)
                .commit()
        }.getOrDefault(false)
    }

    fun readPassword(context: Context): String? {
        val encoded = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ENCRYPTED_PASSWORD, null)
            ?.takeIf { it.isNotBlank() }
            ?: return null
        return runCatching {
            val key = getExistingKey() ?: return@runCatching null
            val blob = Base64.decode(encoded, Base64.NO_WRAP)
            decryptWithKey(blob, key)
        }.getOrNull()
    }

    fun clearPassword(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_ENCRYPTED_PASSWORD)
            .commit()
    }

    internal fun encryptWithKey(password: String, key: SecretKey): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        require(iv.size == IV_LENGTH_BYTES) { "Unexpected GCM IV size: ${iv.size}" }
        val ciphertext = cipher.doFinal(password.toByteArray(Charsets.UTF_8))
        return ByteArray(1 + iv.size + ciphertext.size).apply {
            this[0] = iv.size.toByte()
            System.arraycopy(iv, 0, this, 1, iv.size)
            System.arraycopy(ciphertext, 0, this, 1 + iv.size, ciphertext.size)
        }
    }

    internal fun decryptWithKey(blob: ByteArray, key: SecretKey): String? {
        if (blob.size < 1 + IV_LENGTH_BYTES + (GCM_TAG_BITS / 8)) return null
        val ivLen = blob[0].toInt() and 0xFF
        if (ivLen != IV_LENGTH_BYTES || blob.size <= 1 + ivLen) return null
        val iv = blob.copyOfRange(1, 1 + ivLen)
        val ciphertext = blob.copyOfRange(1 + ivLen, blob.size)
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            val plainBytes = cipher.doFinal(ciphertext)
            String(plainBytes, Charsets.UTF_8)
        }.getOrNull()
    }

    private fun getExistingKey(): SecretKey? {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        return keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    }

    private fun getOrCreateKey(): SecretKey {
        getExistingKey()?.let { return it }
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }
}
