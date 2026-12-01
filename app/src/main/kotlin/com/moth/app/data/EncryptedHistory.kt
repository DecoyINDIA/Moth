package com.moth.app.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import android.util.AtomicFile
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** All file bytes, including atomic backups, are authenticated ciphertext. No plaintext temp file. */
class EncryptedHistory(
    context: Context,
    fileName: String = "moth-history.bin",
    private val keyAlias: String = "moth.history.v1",
) {
    init {
        require(fileName.matches(Regex("[A-Za-z0-9][A-Za-z0-9_.-]{0,95}")))
        require(keyAlias.isNotBlank() && keyAlias.length <= 128)
    }
    private val file = AtomicFile(File(context.noBackupFilesDir, fileName))
    private val lock = Mutex()

    /** Presence only: privacy settings must be trusted before any history is decrypted. */
    suspend fun hasStoredData(): Boolean = withContext(Dispatchers.IO) {
        lock.withLock { hasArtifacts() }
    }

    suspend fun read(): HistorySnapshot = withContext(Dispatchers.IO) {
        lock.withLock {
            val source = try { file.openRead() } catch (missing: FileNotFoundException) {
                if (!hasArtifacts()) return@withLock HistorySnapshot()
                throw missing
            }
            val encoded = source.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    require(total <= HistoryCodec.MAX_BYTES + 64)
                    output.write(buffer, 0, read)
                }
                output.toByteArray()
            }
            require(encoded.size >= 30 && encoded[0] == 1.toByte())
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(create = false), GCMParameterSpec(128, encoded.copyOfRange(1, 13)))
            cipher.updateAAD(AAD)
            val plaintext = cipher.doFinal(encoded.copyOfRange(13, encoded.size))
            try { HistoryCodec.decode(plaintext) } finally { plaintext.fill(0) }
        }
    }

    suspend fun write(snapshot: HistorySnapshot) = withContext(Dispatchers.IO) {
        lock.withLock {
            val plaintext = HistoryCodec.encode(snapshot)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val ciphertext = try {
                cipher.init(Cipher.ENCRYPT_MODE, key(create = true))
                cipher.updateAAD(AAD)
                cipher.doFinal(plaintext)
            } finally { plaintext.fill(0) }
            check(cipher.iv.size == 12)
            val stream = file.startWrite()
            try {
                stream.write(byteArrayOf(1))
                stream.write(cipher.iv)
                stream.write(ciphertext)
                file.finishWrite(stream)
            } catch (failure: Exception) {
                file.failWrite(stream)
                throw failure
            }
        }
    }

    suspend fun delete() = withContext(Dispatchers.IO) {
        lock.withLock {
            file.delete()
            val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            if (store.containsAlias(keyAlias)) store.deleteEntry(keyAlias)
            check(!hasArtifacts())
        }
    }

    private fun hasArtifacts(): Boolean = existsOrThrow(file.baseFile) ||
        existsOrThrow(File(file.baseFile.path + ".bak")) || existsOrThrow(File(file.baseFile.path + ".new"))

    /** File.exists() also returns false on inaccessible storage; only ENOENT proves absence. */
    private fun existsOrThrow(target: File): Boolean = try {
        Os.lstat(target.path)
        true
    } catch (failure: ErrnoException) {
        if (failure.errno == OsConstants.ENOENT) false
        else throw IOException("Cannot inspect encrypted history storage", failure)
    }

    private fun key(create: Boolean): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(keyAlias, null) as? SecretKey)?.let { return it }
        check(create) { "History key unavailable" }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(keyAlias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build())
        return generator.generateKey()
    }

    private companion object { val AAD = "Moth aggregate history v1".toByteArray(Charsets.UTF_8) }
}

