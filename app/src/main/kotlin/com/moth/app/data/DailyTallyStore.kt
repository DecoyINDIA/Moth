package com.moth.app.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import com.moth.core.DailyTallyLog
import com.moth.core.DayTally
import java.io.File
import java.io.FileNotFoundException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The tester's per-day record of UNVERIFIED counts, kept only on this phone: one AES-GCM file in
 * no-backup storage under an Android Keystore key, so it is never backed up, synced or sent. It holds
 * dates, package names and counts only, and stays separate from session history and comparison.
 * One instance per process ([get]); the tester service writes it and Moth's screen reads and erases it.
 */
class DailyTallyStore private constructor(context: Context) {
    private val file = AtomicFile(File(context.noBackupFilesDir, FILE_NAME))
    private val lock = Mutex()
    private val mutable = MutableStateFlow<List<DayTally>>(emptyList())
    /** Recorded days, newest first. Empty until [load] or a save. */
    val days: StateFlow<List<DayTally>> = mutable.asStateFlow()
    private var loaded = false
    // Raised by delete() before it waits for the lock, so a save queued earlier cannot recreate the file.
    @Volatile private var generation = 0L

    /** Reads the record once. An unreadable record counts as empty and is replaced by the next save. */
    suspend fun load(): List<DayTally> = lock.withLock { ensureLoaded() }

    /** Replaces [day]'s record (a day with nothing counted is removed). */
    suspend fun save(day: DayTally) {
        val requested = generation
        lock.withLock {
            if (requested != generation) return@withLock
            val next = DailyTallyLog.upsert(ensureLoaded(), day)
            if (next != mutable.value) {
                write(DailyTallyLog.encode(next))
                mutable.value = next
            }
        }
    }

    /** Erases every recorded day and its key. */
    suspend fun delete() {
        generation++
        lock.withLock {
            withContext(Dispatchers.IO) {
                file.delete()
                val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
                if (store.containsAlias(KEY_ALIAS)) store.deleteEntry(KEY_ALIAS)
            }
            mutable.value = emptyList()
            loaded = true
        }
    }

    private suspend fun ensureLoaded(): List<DayTally> {
        if (!loaded) {
            mutable.value = try { read() } catch (_: Exception) { emptyList() }
            loaded = true
        }
        return mutable.value
    }

    private suspend fun read(): List<DayTally> = withContext(Dispatchers.IO) {
        val encoded = try { file.readFully() } catch (_: FileNotFoundException) { return@withContext emptyList() }
        require(encoded.size in 30..DailyTallyLog.MAX_BYTES + 64 && encoded[0] == 1.toByte())
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(create = false), GCMParameterSpec(128, encoded.copyOfRange(1, 13)))
        cipher.updateAAD(AAD)
        val plaintext = cipher.doFinal(encoded.copyOfRange(13, encoded.size))
        try { DailyTallyLog.decode(plaintext) } finally { plaintext.fill(0) }
    }

    private suspend fun write(plaintext: ByteArray) = withContext(Dispatchers.IO) {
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

    private fun key(create: Boolean): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        check(create) { "Daily tally key unavailable" }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build())
        return generator.generateKey()
    }

    companion object {
        private const val FILE_NAME = "moth-daily-tally.bin"
        private const val KEY_ALIAS = "moth.tally.v1"
        private val AAD = "Moth tester daily tally v1".toByteArray(Charsets.UTF_8)
        @Volatile private var instance: DailyTallyStore? = null

        fun get(context: Context): DailyTallyStore = instance ?: synchronized(this) {
            instance ?: DailyTallyStore(context.applicationContext).also { instance = it }
        }
    }
}
