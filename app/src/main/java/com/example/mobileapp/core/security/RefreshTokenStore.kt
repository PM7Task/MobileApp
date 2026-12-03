package com.example.mobileapp.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.File
import java.io.FileNotFoundException
import java.security.KeyStore
import java.security.KeyStoreException
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class RefreshTokenStore(context: Context, origin: String? = null) : SessionTokenStore {
    private val suffix = origin?.let { value ->
        MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).joinToString("") { "%02x".format(it) }
    }?.let { ".$it" }.orEmpty()
    private val keyAlias = KEY_ALIAS + suffix
    private val file = AtomicFile(File(context.noBackupFilesDir, "smarthire.refresh$suffix"))

    override suspend fun save(token: String) = withContext(Dispatchers.IO) {
        val plaintext = token.toByteArray(Charsets.UTF_8)
        try {
            require(plaintext.isNotEmpty() && plaintext.size <= MAX_TOKEN_BYTES)
            synchronized(fileLock) {
                val keys = keyStore()
                val key = keys.getKey(keyAlias, null) as? SecretKey ?: generateKey()
                val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key) }
                check(cipher.iv.size == IV_BYTES)
                val encrypted = byteArrayOf(FORMAT_VERSION) + cipher.iv + cipher.doFinal(plaintext)
                val output = file.startWrite()
                try {
                    output.write(encrypted)
                    file.finishWrite(output)
                } catch (error: Exception) {
                    file.failWrite(output)
                    throw error
                }
            }
        } finally {
            plaintext.fill(0)
        }
    }

    override suspend fun read(): String? = withContext(Dispatchers.IO) {
        synchronized(fileLock) {
            val encrypted = try {
                file.readFully()
            } catch (error: FileNotFoundException) {
                if (file.baseFile.exists()) throw error
                return@synchronized null
            }
            check(encrypted.size in (HEADER_BYTES + TAG_BYTES + 1)..(HEADER_BYTES + TAG_BYTES + MAX_TOKEN_BYTES))
            check(encrypted[0] == FORMAT_VERSION)
            val key = keyStore().getKey(keyAlias, null) as? SecretKey
                ?: throw KeyStoreException("Refresh token key is missing")
            val iv = GCMParameterSpec(TAG_BYTES * 8, encrypted, 1, IV_BYTES)
            val plaintext = Cipher.getInstance(TRANSFORMATION).apply {
                init(Cipher.DECRYPT_MODE, key, iv)
            }.doFinal(encrypted, HEADER_BYTES, encrypted.size - HEADER_BYTES)
            try {
                plaintext.toString(Charsets.UTF_8)
            } finally {
                plaintext.fill(0)
            }
        }
    }

    override suspend fun clear() = withContext(Dispatchers.IO) {
        synchronized(fileLock) {
            file.delete()
            keyStore().deleteEntry(keyAlias)
        }
    }

    private fun keyStore() = KeyStore.getInstance(KEYSTORE).apply { load(null) }

    private fun generateKey(): SecretKey = KeyGenerator
        .getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        .apply {
            init(
                KeyGenParameterSpec.Builder(keyAlias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build(),
            )
        }
        .generateKey()

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "smarthire.refresh-token.v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val FORMAT_VERSION: Byte = 1
        const val IV_BYTES = 12
        const val TAG_BYTES = 16
        const val HEADER_BYTES = 1 + IV_BYTES
        const val MAX_TOKEN_BYTES = 64 * 1024
        val fileLock = Any()
    }
}
