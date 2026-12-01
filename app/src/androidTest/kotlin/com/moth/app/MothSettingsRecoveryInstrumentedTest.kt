package com.moth.app

import android.net.Uri
import android.os.Bundle
import android.os.Process
import android.os.SystemClock
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.moth.app.data.EncryptedHistory
import com.moth.app.data.HistoryEntry
import com.moth.app.data.HistorySnapshot
import com.moth.app.data.PreferencesRepository
import com.moth.app.data.SavedPreferences
import com.moth.app.ui.AgeBand
import com.moth.app.ui.LabScenario
import com.moth.app.ui.LabStatus
import com.moth.app.ui.MothAction
import com.moth.app.ui.MothPreferencesUi
import com.moth.app.ui.MothUiState
import com.moth.app.ui.TimerPhase
import com.moth.core.MeasurementKind
import com.moth.core.SessionRecord
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.security.KeyStore
import java.security.MessageDigest
import java.time.Instant
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Explicit, isolated invocations only; never include this class in the ordinary suite.
 * For each mothSettingsFault=corrupt|missing|empty|io_directory|history_parent_denied,
 * select these methods in order:
 * preparePolicyAndEncryptedHistory (mothSettingsPhase=prepare),
 * verifyUnreadableSettingsKeepHistoryClosed (phase=lock),
 * verifyColdLockAndExplicitReset (phase=reset).
 * All phases require the same fresh mothSettingsNonce=<32..64 lowercase hex> and
 * mothSourceSha=<40 lowercase hex>. The host force-stops and confirms no target PID between
 * invocations, with at least a one-second gap. Keep the same installed APK and private storage.
 * Host-recorded APK hashes, not the SHA argument alone, establish the tested build's origin.
 *
 * Preparation persists real seven-day settings and two GENERATED MANUAL aggregate fixtures,
 * eight days and one day old. These timestamps represent a persisted history snapshot during
 * app downtime; they are not actual human activity or a claim to simulate a failed pruning I/O.
 * The authenticated ciphertext and its Keystore key must remain intact throughout both failed
 * startups. Fault injection happens only before this cold process first accesses DataStore or
 * the lazy Application controller, avoiding a cached-preferences false positive.
 * The denied-parent case restores the exact owned directory permissions in finally, before
 * reporting LOCKED; the next cold process must remain locked with accessible old ciphertext.
 *
 * Each raw file mutation requires the exact prior phase's nonce, revision, process replacement,
 * settings hash, ciphertext hash and generated records. No clock, owner, production hook or
 * storage implementation is substituted. Success explicitly erases the owned fixture and
 * verifies a new real manual timer. Failure retains generated state on the disposable AVD.
 */
@RunWith(AndroidJUnit4::class)
class MothSettingsRecoveryInstrumentedTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val application get() = instrumentation.targetContext.applicationContext as MothApplication
    private val historyFile get() = File(application.noBackupFilesDir, "moth-history.bin")
    private val preferencesFile get() = File(application.filesDir, "datastore/moth_preferences.preferences_pb")
    private val phaseFile get() = File(application.noBackupFilesDir, "moth-test-settings-recovery.json")
    private val obstructionFile get() = File(preferencesFile, "moth-settings-io.marker")
    private lateinit var model: MothViewModel

    @Test fun preparePolicyAndEncryptedHistory() {
        val request = request("prepare")
        assertFalse("Refusing an existing settings-recovery fixture", phaseFile.exists())
        assertNoHistorySidecars()
        assertNoPreferencesSidecars()
        assertTrue("Refusing existing saved settings", readPreferences() == SavedPreferences())
        assertTrue("Refusing existing saved history", readHistory() == HistorySnapshot())
        val now = System.currentTimeMillis()
        val marker = Marker(request, "PREPARED", now,
            ProcessIdentity.current(), null, SystemClock.elapsedRealtime(), "", "", null)
        // No Activity or Application.model is requested during preparation.
        runBlocking {
            PreferencesRepository(application).write(seedPreferences())
            EncryptedHistory(application).write(expectedHistory(marker))
        }
        assertEquals(seedPreferences(), readPreferences())
        assertEquals(expectedHistory(marker), readHistory())
        val prepared = marker.copy(historySha256 = fileHash(historyFile), preferencesSha256 = fileHash(preferencesFile))
        writeMarker(prepared, create = true)
        report("PREPARED", prepared)
    }

    @Test fun verifyUnreadableSettingsKeepHistoryClosed() {
        val request = request("lock")
        val prepared = readOwnedMarker(request, "PREPARED")
        assertReplacement(prepared.preparedProcess, prepared.updatedElapsedMs)
        assertNoHistorySidecars()
        assertNoPreferencesSidecars()
        assertTrue("Refusing changed settings before injecting the owned failure",
            fileHash(preferencesFile) == prepared.preferencesSha256)
        assertOriginalHistory(prepared)
        // Do not call PreferencesRepository here: its process-wide delegate must still be cold.
        installOwnedFault(prepared)
        val deniedParent = request.fault == Fault.HISTORY_PARENT_DENIED
        val verifyOwner = {
            val scenario = launchOwner()
            try {
                assertLocked(awaitState { !it.isLoading })
                if (!deniedParent) assertOriginalHistory(prepared)
                else assertMissingPolicy()
                verifyBlockedActionsAndRetry(prepared, historyAccessDenied = deniedParent)
            } finally {
                scenario.close()
            }
            // An observable rejection also drains lifecycle commands from close().
            assertLocked(expectNotice(MothAction.StartTimer, R.string.notice_settings_unreadable))
        }
        if (deniedParent) withDeniedOwnedHistoryParent(prepared, verifyOwner) else verifyOwner()
        assertOriginalHistory(prepared)
        if (deniedParent) assertMissingPolicy()
        val artifact = preferenceArtifact(prepared)
        if (request.fault == Fault.CORRUPT) {
            assertEquals("file", artifact.kind)
            assertNotEquals("Corruption must persist a recovery marker instead of retaining malformed bytes",
                sha256(CORRUPT_BYTES), artifact.sha256)
        }
        val locked = prepared.copy(stage = "LOCKED", lockedProcess = ProcessIdentity.current(),
            updatedElapsedMs = SystemClock.elapsedRealtime(), lockedPreferences = artifact)
        writeMarker(locked, create = false)
        report("LOCKED", locked)
    }

    @Test fun verifyColdLockAndExplicitReset() {
        val request = request("reset")
        val locked = readOwnedMarker(request, "LOCKED")
        assertReplacement(requireNotNull(locked.lockedProcess), locked.updatedElapsedMs)
        assertNotEquals(locked.preparedProcess, ProcessIdentity.current())
        assertOriginalHistory(locked)
        assertTrue("Refusing a changed policy artifact between cold lock and reset",
            preferenceArtifact(locked) == locked.lockedPreferences)
        val scenario = launchOwner()
        try {
            assertLocked(awaitState { !it.isLoading })
            assertOriginalHistory(locked)
            verifyBlockedActionsAndRetry(locked)
            if (request.fault == Fault.HISTORY_PARENT_DENIED) assertMissingPolicy()

            if (request.fault == Fault.IO_DIRECTORY) {
                // An explicit reset may erase history but must not publish default success
                // when unreadable settings still prevent the second durable transaction.
                assertLocked(expectNotice(MothAction.DeleteAllData, R.string.notice_delete_partial))
                assertEquals(HistorySnapshot(), readHistory())
                assertOwnedIoDirectory(locked)
                removeOwnedIoDirectory(locked)
                assertLocked(model.state.value)
            }
            resetAndVerifyEmpty()
            verifyNewManualTimerHasNoOldPrefix(locked)
            resetAndVerifyEmpty()
            assertTrue("Refusing to remove an unmatched fixture marker",
                readOwnedMarker(request, "LOCKED") == locked)
            assertTrue("Remove only the verified owned fixture marker", phaseFile.delete())
            report("CLEANED", locked)
        } finally {
            scenario.close()
        }
    }

    private fun verifyBlockedActionsAndRetry(marker: Marker, historyAccessDenied: Boolean = false) {
        val originalUi = model.state.value.preferences
        listOf(
            MothAction.SetRetentionDays(30), MothAction.CompleteOnboarding,
            MothAction.SetAgeBand(AgeBand.ADULT_18_24), MothAction.StartTimer,
            MothAction.RunComparisonLab(LabScenario.LIVE), MothAction.ExportData,
        ).forEach { action ->
            val denied = expectNotice(action, R.string.notice_settings_unreadable)
            assertLocked(denied)
            assertEquals("Unverified settings cannot be rewritten through ordinary actions", originalUi, denied.preferences)
            if (historyAccessDenied) assertMissingPolicy()
        }

        val outputDirectory = File(application.cacheDir, "moth-settings-output-${marker.request.nonce}")
        assertTrue("Refusing an existing output fixture", outputDirectory.mkdir())
        val output = File(outputDirectory, "blocked-export.json")
        assertTrue(output.createNewFile())
        val sentinel = "MOTH OWNED OUTPUT ${marker.request.nonce}".toByteArray(Charsets.UTF_8)
        writeSynced(output, sentinel)
        try {
            clearNotice()
            val denied = observeWhile({ instrumentation.runOnMainSync { model.exportTo(Uri.fromFile(output)) } }) {
                it.notice == application.getString(R.string.notice_settings_unreadable)
            }
            assertLocked(denied)
            assertArrayEquals("A blocked export must not touch its selected output", sentinel, output.readBytes())
        } finally {
            assertEquals(application.cacheDir.canonicalFile, outputDirectory.canonicalFile.parentFile)
            assertEquals(setOf(output.name), requireNotNull(outputDirectory.list()).toSet())
            assertTrue(output.delete())
            assertTrue(outputDirectory.delete())
        }

        val retry = expectNotice(MothAction.RetrySettings, R.string.notice_settings_unreadable)
        assertLocked(retry)
        assertEquals(originalUi, retry.preferences)
        if (historyAccessDenied) assertMissingPolicy() else assertOriginalHistory(marker)
    }

    private fun verifyNewManualTimerHasNoOldPrefix(marker: Marker) {
        actAndAwait(MothAction.SetAgeBand(AgeBand.ADULT_18_24)) { it.preferences.ageBand == AgeBand.ADULT_18_24 }
        actAndAwait(MothAction.SetReducedMotion(true)) { it.preferences.reducedMotion }
        actAndAwait(MothAction.SetHaptics(false)) { !it.preferences.haptics }
        actAndAwait(MothAction.CompleteOnboarding) { it.preferences.onboardingCompleted }
        val running = actAndAwait(MothAction.StartTimer) {
            it.timer.phase == TimerPhase.RUNNING && it.timer.elapsedSeconds >= 1
        }
        actAndAwait(MothAction.PauseTimer) { it.timer.phase == TimerPhase.PAUSED }
        awaitNormalActorBarrier()
        val checkpoint = requireNotNull(readHistory().active)
        assertEquals(MeasurementKind.MANUAL, checkpoint.kind)
        assertEquals(requireNotNull(running.timer.startedAtEpochMillis), checkpoint.startedAt.toEpochMilli())
        assertTrue(checkpoint.measuredDurationMs >= 1_000L)
        assertFalse(checkpoint.id in expectedHistory(marker).entries.map { it.record.id })
        actAndAwait(MothAction.FinishTimer) { it.timer.phase == TimerPhase.IDLE && it.sessions.size == 1 }
        awaitNormalActorBarrier()
        val finished = readHistory()
        assertNull(finished.active)
        assertNull(finished.observedActive)
        assertEquals(checkpoint.id, finished.entries.single().record.id)
        assertEquals(checkpoint.measuredDurationMs, finished.entries.single().record.measuredDurationMs)
        assertFalse(model.state.value.settingsRecoveryRequired)
        assertFalse(model.state.value.historyUnavailable)
    }

    private fun installOwnedFault(marker: Marker) {
        assertTrue("Mutate only the exact prior phase's settings", fileHash(preferencesFile) == marker.preferencesSha256)
        when (marker.request.fault) {
            Fault.CORRUPT -> writeSynced(preferencesFile, CORRUPT_BYTES)
            Fault.EMPTY -> writeSynced(preferencesFile, byteArrayOf())
            Fault.MISSING, Fault.HISTORY_PARENT_DENIED -> assertTrue(preferencesFile.delete())
            Fault.IO_DIRECTORY -> {
                assertTrue(preferencesFile.delete())
                assertTrue(preferencesFile.mkdir())
                assertTrue(obstructionFile.createNewFile())
                writeSynced(obstructionFile, obstructionToken(marker).toByteArray(Charsets.UTF_8))
                assertOwnedIoDirectory(marker)
                var ioFailure = false
                try { FileInputStream(preferencesFile).use { it.read() } }
                catch (_: IOException) { ioFailure = true }
                assertTrue("The owned directory must cause a real file-read IOException", ioFailure)
            }
        }
        assertOriginalHistory(marker)
    }

    private fun withDeniedOwnedHistoryParent(marker: Marker, verifyOwner: () -> Unit) {
        assertEquals(Fault.HISTORY_PARENT_DENIED, marker.request.fault)
        assertOriginalHistory(marker)
        assertMissingPolicy()
        val directory = requireNotNull(historyFile.parentFile)
        assertEquals(application.noBackupFilesDir.canonicalFile, directory.canonicalFile)
        assertEquals(setOf(historyFile.name, phaseFile.name), requireNotNull(directory.list()).toSet())
        val original = Os.lstat(directory.path)
        assertTrue("Refusing a non-directory history parent", OsConstants.S_ISDIR(original.st_mode))
        assertEquals("Refusing another UID's storage", Process.myUid(), original.st_uid)
        val originalPermissions = original.st_mode and 0xFFF

        // A separate, generated .new-only sidecar exercises missing-base reads and failed
        // deletion. Its unique alias is never the original fixture's surviving history key.
        val name = "moth-settings-metadata-${marker.request.nonce.take(32)}.bin"
        val alias = "moth.settings.metadata.${marker.request.nonce}"
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        assertFalse("Refusing an existing metadata-probe key", store.containsAlias(alias))
        val probe = EncryptedHistory(application, name, alias)
        val base = File(directory, name)
        val sidecar = File(base.path + ".new")
        listOf(base, File(base.path + ".bak"), sidecar).forEach(::assertPathAbsent)
        val sentinel = "MOTH OWNED METADATA ${marker.request.nonce} ${marker.request.sourceSha}".toByteArray(Charsets.UTF_8)
        assertTrue(sidecar.createNewFile())
        writeSynced(sidecar, sentinel)
        try {
            assertTrue("A surviving .new file is not empty history", runBlocking { probe.hasStoredData() })
            expectStorageIoFailure { probe.read() }
            Os.chmod(directory.path, 0)
            listOf(historyFile, File(historyFile.path + ".bak"), File(historyFile.path + ".new"))
                .forEach { target ->
                    try {
                        Os.lstat(target.path)
                        throw AssertionError("The owned history-child probe must be inaccessible")
                    } catch (failure: ErrnoException) {
                        assertEquals("Require actual permission denial, not an assumed fault", OsConstants.EACCES, failure.errno)
                    }
                }
            assertFalse("Demonstrate the ambiguous File.exists result under EACCES", historyFile.exists())
            val history = EncryptedHistory(application)
            listOf<suspend () -> Unit>(
                { history.hasStoredData() }, { history.read() }, { probe.delete() },
            ).forEach { operation ->
                val failure = expectStorageIoFailure(operation)
                assertEquals("Metadata errors must propagate instead of becoming absence",
                    OsConstants.EACCES, (failure.cause as? ErrnoException)?.errno)
            }
            verifyOwner()
            // Check the actual accessible preferences path before restoring history access.
            assertMissingPolicy()
        } finally {
            val current = Os.lstat(directory.path)
            assertEquals("Restore only the same owned directory", original.st_dev, current.st_dev)
            assertEquals(original.st_ino, current.st_ino)
            assertEquals(original.st_uid, current.st_uid)
            Os.chmod(directory.path, originalPermissions)
            assertEquals("Restore the exact original parent mode", original.st_mode, Os.lstat(directory.path).st_mode)
            assertArrayEquals("Remove only the unchanged generated sidecar", sentinel, sidecar.readBytes())
            runBlocking { probe.delete() }
            listOf(base, File(base.path + ".bak"), sidecar).forEach(::assertPathAbsent)
            assertEquals(setOf(historyFile.name, phaseFile.name), requireNotNull(directory.list()).toSet())
        }
        assertOriginalHistory(marker)
        assertMissingPolicy()
    }

    private fun expectStorageIoFailure(operation: suspend () -> Unit): IOException {
        var failure: IOException? = null
        try { runBlocking { operation() } } catch (caught: IOException) { failure = caught }
        assertTrue("Storage uncertainty must fail instead of returning an empty/default success", failure != null)
        return requireNotNull(failure)
    }

    private fun assertMissingPolicy() {
        listOf("", ".tmp", ".bak", ".new").forEach { suffix ->
            assertPathAbsent(File(preferencesFile.path + suffix))
        }
    }

    private fun assertPathAbsent(target: File) {
        try {
            Os.lstat(target.path)
            throw AssertionError("Refusing an unexpected fixture artifact: ${target.name}")
        } catch (failure: ErrnoException) {
            assertEquals("Only ENOENT proves that a fixture artifact is absent", OsConstants.ENOENT, failure.errno)
        }
    }

    private fun assertLocked(state: MothUiState) {
        assertFalse(state.isLoading)
        assertTrue("Unreadable policy must require explicit recovery", state.settingsRecoveryRequired)
        assertTrue("History must stay closed while its policy is unverified", state.historyUnavailable)
        assertTrue(state.sessions.isEmpty())
        assertEquals(TimerPhase.IDLE, state.timer.phase)
        assertNull(state.timer.startedAtEpochMillis)
        assertEquals(0L, state.timer.elapsedSeconds)
        assertFalse(state.exportBusy)
        assertFalse(state.overlayPreviewShowing)
        assertEquals(LabStatus.IDLE, state.comparison.labStatus)
        assertNull(state.comparison.labBandLower)
        assertNull(state.comparison.labBandUpper)
    }

    private fun assertOriginalHistory(marker: Marker) {
        assertNoHistorySidecars()
        assertTrue("Refusing changed encrypted history outside the owned fixture", fileHash(historyFile) == marker.historySha256)
        assertTrue("The surviving ciphertext and key must still authenticate both generated records",
            readHistory() == expectedHistory(marker))
    }

    private fun seedPreferences() = SavedPreferences(ui = MothPreferencesUi(
        onboardingCompleted = true, ageBand = AgeBand.ADULT_18_24, retentionDays = 7,
        reducedMotion = true, haptics = false,
    ))

    private fun expectedHistory(marker: Marker) = HistorySnapshot(entries = listOf(
        generatedRecord("moth-settings-old-${marker.request.nonce.take(32)}", marker.anchorWallMs - 8L * DAY_MS),
        generatedRecord("moth-settings-kept-${marker.request.nonce.take(32)}", marker.anchorWallMs - DAY_MS),
    ))

    private fun generatedRecord(id: String, endedMs: Long) = HistoryEntry(SessionRecord(
        id = id, kind = MeasurementKind.MANUAL, startedAt = Instant.ofEpochMilli(endedMs - 2_000L),
        endedAt = Instant.ofEpochMilli(endedMs), measuredDurationMs = 2_000L,
    ))

    private fun preferenceArtifact(marker: Marker): PolicyArtifact {
        assertNoPreferencesSidecars()
        if (!preferencesFile.exists()) return PolicyArtifact("missing", null)
        if (preferencesFile.isFile) return PolicyArtifact("file", fileHash(preferencesFile, allowEmpty = true))
        assertEquals("Only the owned I/O scenario may contain a settings directory", Fault.IO_DIRECTORY, marker.request.fault)
        assertOwnedIoDirectory(marker)
        return PolicyArtifact("owned_directory", sha256(obstructionToken(marker).toByteArray(Charsets.UTF_8)))
    }

    private fun assertOwnedIoDirectory(marker: Marker) {
        assertEquals(Fault.IO_DIRECTORY, marker.request.fault)
        assertTrue("Refusing a replaced preferences obstruction", preferencesFile.isDirectory)
        assertEquals(preferencesFile.canonicalFile, obstructionFile.canonicalFile.parentFile)
        assertEquals(setOf(obstructionFile.name), requireNotNull(preferencesFile.list()).toSet())
        assertTrue(obstructionFile.isFile && obstructionFile.length() in 1L..256L)
        assertTrue("Refusing an unmatched preferences obstruction", obstructionFile.readText() == obstructionToken(marker))
    }

    private fun removeOwnedIoDirectory(marker: Marker) {
        assertOwnedIoDirectory(marker)
        assertTrue(obstructionFile.delete())
        assertTrue(preferencesFile.delete())
    }

    private fun obstructionToken(marker: Marker) = "MOTH SETTINGS IO ${marker.request.nonce} ${marker.request.sourceSha}"

    private fun assertNoHistorySidecars() {
        listOf(".bak", ".new").forEach { suffix ->
            assertFalse("Refusing unexpected history staging data", File(historyFile.path + suffix).exists())
        }
    }

    private fun assertNoPreferencesSidecars() {
        listOf(".tmp", ".bak", ".new").forEach { suffix ->
            assertFalse("Refusing unexpected preferences staging data", File(preferencesFile.path + suffix).exists())
        }
    }

    private fun resetAndVerifyEmpty() {
        clearNotice()
        val reset = actAndAwait(MothAction.DeleteAllData) {
            !it.settingsRecoveryRequired && !it.historyUnavailable && it.preferences == MothPreferencesUi() &&
                it.sessions.isEmpty() && it.timer.phase == TimerPhase.IDLE &&
                it.notice == application.getString(R.string.notice_deleted)
        }
        assertEquals(HistorySnapshot(), readHistory())
        assertEquals(SavedPreferences(), readPreferences())
        assertFalse(reset.exportBusy)
    }

    private fun launchOwner(): ActivityScenario<MainActivity> {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        scenario.onActivity {
            assertSame(application, it.application)
            model = (it.application as MothApplication).model
            assertSame(model, application.observationOwner)
        }
        return scenario
    }

    private fun request(expectedPhase: String): Request {
        assertTrue("Settings-recovery fixtures require a debug installation", BuildConfig.DEBUG)
        assertFalse("Settings-recovery fixtures require the offline local flavor", BuildConfig.SYNTHETIC_LAB)
        assertEquals("com.moth.app.debug", application.packageName)
        val args = InstrumentationRegistry.getArguments()
        assertEquals("Select exactly the matching isolated settings method", expectedPhase, args.getString("mothSettingsPhase"))
        val nonce = requireNotNull(args.getString("mothSettingsNonce")) { "Missing owned-fixture nonce" }
        val source = requireNotNull(args.getString("mothSourceSha")) { "Missing tested source revision" }
        require(nonce.matches(Regex("[0-9a-f]{32,64}")))
        require(source.matches(Regex("[0-9a-f]{40}")))
        val fault = Fault.entries.single { it.argument == args.getString("mothSettingsFault") }
        return Request(nonce, source, fault)
    }

    private fun assertReplacement(previous: ProcessIdentity, markerElapsedMs: Long) {
        val current = ProcessIdentity.current()
        assertNotEquals("DataStore must be cold in a genuinely replacement process", previous, current)
        assertTrue(current.startedElapsedMs > previous.startedElapsedMs)
        assertTrue("The host must leave at least one second between selected phases",
            SystemClock.elapsedRealtime() - markerElapsedMs >= 1_000L)
    }

    private fun readOwnedMarker(request: Request, expectedStage: String): Marker {
        assertTrue("The previous successful phase must own the fixture", phaseFile.isFile && phaseFile.length() in 1L..16_384L)
        val json = JSONObject(phaseFile.readText())
        assertEquals(1, json.getInt("schema"))
        assertEquals(application.packageName, json.getString("package"))
        assertTrue("Refusing a different fixture nonce", request.nonce == json.getString("nonce"))
        assertTrue("Refusing a different source revision", request.sourceSha == json.getString("source_sha"))
        assertEquals(request.fault.argument, json.getString("fault"))
        assertEquals(expectedStage, json.getString("stage"))
        val anchor = json.getLong("anchor_wall_ms")
        assertTrue(anchor > 8L * DAY_MS)
        val historyHash = json.getString("history_sha256")
        val preferencesHash = json.getString("preferences_sha256")
        require(historyHash.matches(Regex("[0-9a-f]{64}")) && preferencesHash.matches(Regex("[0-9a-f]{64}")))
        val preparedProcess = ProcessIdentity.fromJson(json.getJSONObject("prepared_process"))
        val lockedProcess = if (json.isNull("locked_process")) null else ProcessIdentity.fromJson(json.getJSONObject("locked_process"))
        val artifact = if (json.isNull("locked_preferences")) null else json.getJSONObject("locked_preferences").let {
            PolicyArtifact(it.getString("kind"), if (it.isNull("sha256")) null else it.getString("sha256"))
        }
        assertEquals(expectedStage == "LOCKED", lockedProcess != null && artifact != null)
        val updated = json.getLong("updated_elapsed_ms")
        assertTrue(updated >= (lockedProcess ?: preparedProcess).startedElapsedMs)
        return Marker(request, expectedStage, anchor, preparedProcess, lockedProcess, updated,
            historyHash, preferencesHash, artifact)
    }

    private fun writeMarker(marker: Marker, create: Boolean) {
        if (create) assertTrue("Create only a new owned phase marker", phaseFile.createNewFile())
        else readOwnedMarker(marker.request, "PREPARED")
        val json = JSONObject().put("schema", 1).put("package", application.packageName)
            .put("nonce", marker.request.nonce).put("source_sha", marker.request.sourceSha)
            .put("fault", marker.request.fault.argument).put("stage", marker.stage)
            .put("anchor_wall_ms", marker.anchorWallMs).put("prepared_process", marker.preparedProcess.toJson())
            .put("locked_process", marker.lockedProcess?.toJson() ?: JSONObject.NULL)
            .put("updated_elapsed_ms", marker.updatedElapsedMs)
            .put("history_sha256", marker.historySha256).put("preferences_sha256", marker.preferencesSha256)
            .put("locked_preferences", marker.lockedPreferences?.let {
                JSONObject().put("kind", it.kind).put("sha256", it.sha256 ?: JSONObject.NULL)
            } ?: JSONObject.NULL)
        val bytes = json.toString().toByteArray(Charsets.UTF_8)
        require(bytes.size <= 16_384)
        writeSynced(phaseFile, bytes)
        assertEquals(marker, readOwnedMarker(marker.request, marker.stage))
    }

    private fun report(stage: String, marker: Marker) {
        val process = ProcessIdentity.current()
        instrumentation.sendStatus(0, Bundle().apply {
            putString("moth_settings_stage", stage)
            putString("moth_settings_fault", marker.request.fault.argument)
            putString("moth_settings_nonce", marker.request.nonce)
            putString("moth_source_sha", marker.request.sourceSha)
            putInt("moth_process_pid", process.pid)
            putLong("moth_process_started_elapsed_ms", process.startedElapsedMs)
            putInt("moth_original_retention_days", 7)
            putString("moth_original_history_sha256", marker.historySha256)
            putString("moth_original_preferences_sha256", marker.preferencesSha256)
            putString("moth_generated_expired_id", expectedHistory(marker).entries[0].record.id)
            putString("moth_generated_retained_id", expectedHistory(marker).entries[1].record.id)
            putBoolean("moth_generated_fixture_only", true)
            if (marker.request.fault == Fault.HISTORY_PARENT_DENIED && stage == "LOCKED") {
                putBoolean("moth_history_eacces_verified", true)
                putBoolean("moth_history_metadata_errors_propagated", true)
                putBoolean("moth_history_parent_permissions_restored", true)
                putBoolean("moth_missing_policy_not_rewritten", true)
            }
            if (marker.request.fault == Fault.HISTORY_PARENT_DENIED && stage == "CLEANED") {
                putBoolean("moth_restored_access_cold_lock_verified", true)
            }
            if (stage == "CLEANED") putBoolean("moth_final_storage_empty", true)
        })
    }

    private fun expectNotice(action: MothAction, resource: Int): MothUiState {
        clearNotice()
        return actAndAwait(action) { !it.isLoading && it.notice == application.getString(resource) }
    }

    private fun clearNotice() {
        dispatch(MothAction.DismissNotice)
        awaitState { it.notice == null }
    }

    private fun dispatch(action: MothAction) = instrumentation.runOnMainSync { model.dispatch(action) }
    private fun actAndAwait(action: MothAction, predicate: (MothUiState) -> Boolean): MothUiState =
        observeWhile({ dispatch(action) }, predicate)

    private fun observeWhile(action: () -> Unit, predicate: (MothUiState) -> Boolean): MothUiState = runBlocking {
        val observed = async(Dispatchers.Default, start = CoroutineStart.UNDISPATCHED) {
            withTimeout(30_000L) { model.state.first { predicate(it) } }
        }
        action()
        observed.await()
    }

    private fun awaitState(predicate: (MothUiState) -> Boolean): MothUiState = runBlocking {
        withTimeout(30_000L) { model.state.first { predicate(it) } }
    }

    private fun awaitNormalActorBarrier(): MothUiState {
        val value = !model.state.value.preferences.haptics
        return actAndAwait(MothAction.SetHaptics(value)) { it.preferences.haptics == value }
    }

    private fun readHistory(): HistorySnapshot = runBlocking { EncryptedHistory(application).read() }
    private fun readPreferences(): SavedPreferences = runBlocking { PreferencesRepository(application).read() }

    private fun fileHash(file: File, allowEmpty: Boolean = false): String {
        assertTrue("Refusing a missing or oversized fixture file", file.isFile && file.length() in (if (allowEmpty) 0L else 1L)..65_536L)
        return sha256(file.readBytes())
    }

    private fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes)
        .joinToString("") { "%02x".format(it.toInt() and 0xff) }

    private fun writeSynced(file: File, bytes: ByteArray) {
        FileOutputStream(file).use { output -> output.write(bytes); output.flush(); output.fd.sync() }
    }

    private enum class Fault(val argument: String) {
        CORRUPT("corrupt"), MISSING("missing"), EMPTY("empty"), IO_DIRECTORY("io_directory"),
        HISTORY_PARENT_DENIED("history_parent_denied")
    }
    private data class Request(val nonce: String, val sourceSha: String, val fault: Fault)
    private data class PolicyArtifact(val kind: String, val sha256: String?)
    private data class Marker(
        val request: Request, val stage: String, val anchorWallMs: Long,
        val preparedProcess: ProcessIdentity, val lockedProcess: ProcessIdentity?, val updatedElapsedMs: Long,
        val historySha256: String, val preferencesSha256: String, val lockedPreferences: PolicyArtifact?,
    )
    private data class ProcessIdentity(val pid: Int, val startedElapsedMs: Long) {
        init { require(pid > 0 && startedElapsedMs >= 0) }
        fun toJson() = JSONObject().put("pid", pid).put("started_elapsed_ms", startedElapsedMs)
        companion object {
            fun current() = ProcessIdentity(Process.myPid(), Process.getStartElapsedRealtime())
            fun fromJson(json: JSONObject) = ProcessIdentity(json.getInt("pid"), json.getLong("started_elapsed_ms"))
        }
    }
    private companion object {
        const val DAY_MS = 86_400_000L
        val CORRUPT_BYTES = byteArrayOf(0xff.toByte()) // Truncated protobuf varint: never an empty valid preference map.
    }
}
