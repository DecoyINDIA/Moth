package com.moth.app.data

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.moth.app.BuildConfig
import com.moth.core.MeasurementKind
import com.moth.core.SessionRecord
import java.io.File
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Unique test files and Keystore aliases prevent touching the app's real history or keys. */
@RunWith(AndroidJUnit4::class)
class EncryptedHistoryInstrumentedTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val unique = UUID.randomUUID().toString()
    private val fileName = "moth-instrumented-$unique.bin"
    private val keyAlias = "moth.instrumented.$unique"
    private lateinit var history: EncryptedHistory
    private val file get() = File(context.noBackupFilesDir, fileName)
    private val instant = Instant.parse("2026-12-01T00:00:00Z")
    private val fixture = HistorySnapshot(listOf(HistoryEntry(
        SessionRecord("synthetic-instrumentation-fixture", MeasurementKind.MANUAL,
            instant, instant.plusSeconds(30), 30_000), true,
    )))

    @Before fun setup() { history = EncryptedHistory(context, fileName, keyAlias) }
    @After fun cleanup() = runBlocking { history.delete() }

    @Test fun authenticatedRoundTripDoesNotStorePlaintextRecords() = runBlocking {
        history.write(fixture)
        assertEquals(fixture, history.read())
        val firstBytes = file.readBytes()
        assertFalse(firstBytes.toString(Charsets.ISO_8859_1).contains("synthetic-instrumentation-fixture"))
        history.write(fixture)
        val secondBytes = file.readBytes()
        assertFalse("Every encryption needs a fresh nonce", firstBytes.copyOfRange(1, 13).contentEquals(secondBytes.copyOfRange(1, 13)))
        assertEquals(fixture, history.read())
    }

    @Test fun tamperedCiphertextIsRejectedAndNeverSilentlyReplaced() = runBlocking {
        history.write(fixture)
        val bytes = file.readBytes()
        bytes[bytes.lastIndex] = (bytes.last().toInt() xor 1).toByte()
        file.writeBytes(bytes)
        val failure = runCatching { history.read() }.exceptionOrNull()
        assertNotNull("A changed authentication tag must fail", failure)
        assertTrue(failure is GeneralSecurityException)
        assertTrue("Corruption must remain available for explicit recovery", file.readBytes().contentEquals(bytes))
    }

    @Test fun deletionRemovesCiphertextAndItsScopedKeystoreKey() = runBlocking {
        history.write(fixture)
        assertTrue(KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.containsAlias(keyAlias))
        history.delete()
        assertFalse(file.exists())
        assertFalse(File(file.path + ".bak").exists())
        assertFalse(File(file.path + ".new").exists())
        assertFalse(KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.containsAlias(keyAlias))
        assertEquals(HistorySnapshot(), history.read())
    }

    @Suppress("DEPRECATION")
    @Test fun installedLocalManifestDisablesBackupAndNetworkPermission() {
        assumeFalse(BuildConfig.SYNTHETIC_LAB)
        val info = context.packageManager.getApplicationInfo(context.packageName, 0)
        assertEquals(0, info.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
        val permissions = context.packageManager.getPackageInfo(context.packageName,
            PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty().toSet()
        for (permission in listOf("android.permission.INTERNET", "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.READ_CONTACTS", "android.permission.RECORD_AUDIO", "android.permission.CAMERA")) {
            assertFalse("Unexpected local-build permission: $permission", permission in permissions)
        }
    }
}
