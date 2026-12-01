package com.moth.app.network

import android.os.SystemClock
import com.moth.app.BuildConfig
import com.moth.app.ui.CityChoice
import com.moth.app.ui.LabScenario
import com.moth.app.ui.LabStatus
import com.moth.app.ui.MothComparisonUi
import com.moth.core.AgeBand
import com.moth.core.CitySelection
import com.moth.core.CohortStatus
import com.moth.core.ComparisonCadence
import com.moth.core.ComparisonDay
import com.moth.core.ComparisonEligibility
import com.moth.core.ComparisonEnvironment
import com.moth.core.ComparisonResult
import com.moth.core.ComparisonSnapshot
import com.moth.core.ComparisonSuppression
import com.moth.core.ContributionReceipt
import com.moth.core.FeatureEligibility
import com.moth.core.MeasurementKind
import com.moth.core.PercentileBand
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Loopback-only, explicit synthetic lab. It has no reference to history or real eligibility. */
class ComparisonLabClient {
    private var accessToken: String? = null
    private var deletionToken: String? = null
    @Volatile private var desiredMinutes = 18
    private var lastRoundTripMs = 0L
    private var lastReceivedAtMs = 0L
    @Volatile private var activeConnection: HttpURLConnection? = null

    init { check(BuildConfig.SYNTHETIC_LAB) }

    suspend fun run(initial: MothComparisonUi, emit: suspend (MothComparisonUi) -> Unit) {
        desiredMinutes = initial.labOwnMinutes
        if (initial.labScenario == LabScenario.OFFLINE) {
            emit(initial.copy(labStatus = LabStatus.OFFLINE)); return
        }
        try {
            var response = request("POST", "/v1/lab/sessions", body = JSONObject()
                .put("city_id", initial.city.id)
                .put("age_band", "adult_18_24") // A fixed fixture cohort, never the user's configured age.
                .put("synthetic_minutes", initial.labOwnMinutes)
                .put("scenario", if (initial.labScenario == LabScenario.SPARSE) "sparse" else "normal"))
            require(response.getString("environment") == "synthetic")
            accessToken = response.getString("session_token").also(::validateToken)
            deletionToken = response.getString("delete_token").also(::validateToken)
            val cadence = response.strictInt("cadence_seconds").also { require(it in 1..900) }
            val maxAge = response.strictInt("maximum_snapshot_age_seconds").also { require(it in cadence..3600) }
            while (currentCoroutineContext().isActive) {
                val rendered = render(response, initial.copy(labOwnMinutes = desiredMinutes), cadence, maxAge)
                emit(rendered)
                if (initial.labScenario == LabScenario.STALE && rendered.labStatus == LabStatus.READY) {
                    // Stop fetching and let a genuine cached snapshot expire.
                    delay(((rendered.labExpiresAtElapsedMs ?: SystemClock.elapsedRealtime()) - SystemClock.elapsedRealtime()).coerceAtLeast(0))
                    emit(initial.copy(labOwnMinutes = desiredMinutes, labStatus = LabStatus.STALE,
                        labBandLower = null, labBandUpper = null, labUpdatedEpochMillis = rendered.labUpdatedEpochMillis))
                    return
                }
                delay(cadence * 1000L)
                val own = response.getJSONObject("own")
                val ownMinutes = own.strictLong("minutes").also { require(it in 1L..720L) }
                val ownSequence = own.strictLong("sequence").also { require(it in 1 until Long.MAX_VALUE) }
                response = if (desiredMinutes > ownMinutes) {
                    request("PUT", "/v1/lab/me", accessToken, JSONObject().put("sequence", ownSequence + 1)
                        .put("synthetic_minutes", desiredMinutes))
                } else request("GET", "/v1/lab/me", accessToken)
            }
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: IOException) { emit(initial.copy(labStatus = LabStatus.OFFLINE, labBandLower = null, labBandUpper = null)) }
        catch (_: Exception) { emit(initial.copy(labStatus = LabStatus.ERROR, labBandLower = null, labBandUpper = null)) }
    }

    private fun render(json: JSONObject, base: MothComparisonUi, cadence: Int, maxAge: Int): MothComparisonUi {
        require(json.getString("environment") == "synthetic")
        require(json.getString("city_id") == base.city.id && json.getString("age_band") == "adult_18_24")
        json.getJSONObject("own").let {
            require(it.strictLong("minutes") in 1L..720L)
            require(it.strictLong("sequence") in 1 until Long.MAX_VALUE)
        }
        val serverInstant = Instant.parse(json.getString("server_time"))
        val serverNow = serverInstant.plusMillis(lastRoundTripMs)
        require(Instant.parse(json.getString("session_expires_at")) > serverNow)
        val dayJson = json.getJSONObject("day")
        val city = CitySelection(base.city.id, base.city.id, zone(base.city))
        require(dayJson.getString("zone_id") == city.zoneId.id)
        val day = ComparisonDay.at(serverNow, city.zoneId)
        require(Instant.parse(dayJson.getString("starts_at")) == day.startsAt)
        require(Instant.parse(dayJson.getString("ends_at")) == day.endsAt)
        val s = json.getJSONObject("snapshot")
        require(s.getString("environment") == "synthetic")
        if (s.getString("status") == "pending") return base.copy(labStatus = LabStatus.LOADING,
            labBandLower = null, labBandUpper = null)
        val snapshot = ComparisonSnapshot(
            ComparisonEnvironment.SYNTHETIC, s.getString("city_id"), s.getString("scope_label"),
            AgeBand.AGE_18_24.also { require(s.getString("age_band") == "adult_18_24") },
            s.strictInt("coverage_version"), s.strictInt("metric_version"),
            Instant.parse(s.getString("day_start")), Instant.parse(s.getString("day_end")),
            Instant.parse(s.getString("cutoff")), Instant.parse(s.getString("expires_at")),
            when (s.getString("status")) {
                "available" -> CohortStatus.AVAILABLE
                "sparse" -> CohortStatus.SPARSE
                "privacy_suppressed" -> CohortStatus.PRIVACY_SUPPRESSED
                "budget_exhausted" -> CohortStatus.BUDGET_EXHAUSTED
                else -> error("Unsupported status")
            },
            if (s.isNull("band")) null else s.getJSONObject("band").let { PercentileBand(it.strictInt("lower"), it.strictInt("upper")) },
            if (s.isNull("own_contribution_sequence")) null else s.strictLong("own_contribution_sequence").also { require(it in 1 until Long.MAX_VALUE) },
            if (s.isNull("own_minutes_at_cutoff")) null else s.strictLong("own_minutes_at_cutoff").also { require(it in 1L..720L) },
        )
        val ownSequence = snapshot.ownContributionSequence
        val ownMinutes = snapshot.ownMinutesAtCutoff
        val receipt = if (ownSequence == null || ownMinutes == null || s.isNull("own_accepted_at_cutoff")) null
            else ContributionReceipt(ownSequence, ownMinutes, Instant.parse(s.getString("own_accepted_at_cutoff")))
        return when (val result = ComparisonEligibility.evaluate(snapshot, city, AgeBand.AGE_18_24, day, 1, 1,
            receipt, serverNow, ComparisonCadence(Duration.ofSeconds(cadence.toLong()), Duration.ofSeconds(maxAge.toLong())),
            MeasurementKind.SYNTHETIC, true, true, FeatureEligibility(), syntheticBuild = true)) {
            is ComparisonResult.Available -> base.copy(labStatus = LabStatus.READY,
                labBandLower = result.band.lowerInclusive, labBandUpper = result.band.upperInclusive,
                labUpdatedEpochMillis = result.cutoff.toEpochMilli(), labCutoffMinutes = ownMinutes?.toInt(),
                labExpiresAtElapsedMs = lastReceivedAtMs + Duration.between(serverNow, snapshot.expiresAt).toMillis().coerceAtLeast(0))
            is ComparisonResult.Suppressed -> base.copy(labStatus = when (result.reason) {
                ComparisonSuppression.SPARSE -> LabStatus.SPARSE
                ComparisonSuppression.STALE -> LabStatus.STALE
                else -> LabStatus.ERROR
            }, labBandLower = null, labBandUpper = null, labUpdatedEpochMillis = snapshot.cutoff.toEpochMilli())
        }
    }

    suspend fun close(): Boolean {
        cancelConnection()
        val token = deletionToken
        accessToken = null; deletionToken = null
        if (token == null) return true
        return try { request("DELETE", "/v1/lab/me", token); true } catch (_: Exception) { false }
    }

    fun cancelConnection() { activeConnection?.disconnect() }
    fun setDesiredMinutes(minutes: Int) { require(minutes in 1..720); desiredMinutes = minutes }

    private fun JSONObject.strictLong(key: String): Long {
        val value = get(key)
        require(value is Int || value is Long)
        return (value as Number).toLong()
    }

    private fun JSONObject.strictInt(key: String): Int = Math.toIntExact(strictLong(key))

    private suspend fun request(method: String, path: String, token: String? = null, body: JSONObject? = null): JSONObject = withContext(Dispatchers.IO) {
        check(BuildConfig.SYNTHETIC_LAB)
        require(path in setOf("/v1/lab/sessions", "/v1/lab/me"))
        val startedMs = SystemClock.elapsedRealtime()
        val connection = URL("http://127.0.0.1:8765$path").openConnection() as HttpURLConnection
        activeConnection = connection
        try {
            connection.requestMethod = method
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 3000
            connection.readTimeout = 3000
            connection.useCaches = false
            token?.let { validateToken(it); connection.setRequestProperty("Authorization", "Bearer $it") }
            if (body != null) {
                val bytes = body.toString().toByteArray(Charsets.UTF_8)
                require(bytes.size <= 2048)
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.setFixedLengthStreamingMode(bytes.size)
                connection.outputStream.use { it.write(bytes) }
            }
            val code = connection.responseCode
            if (code == 204 && method == "DELETE") return@withContext JSONObject()
            if (code !in 200..299) throw ServiceFailure(code)
            val bytes = connection.inputStream.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(2048)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    require(output.size() + read <= 16_384)
                    output.write(buffer, 0, read)
                }
                output.toByteArray()
            }
            lastReceivedAtMs = SystemClock.elapsedRealtime()
            lastRoundTripMs = (lastReceivedAtMs - startedMs).coerceAtLeast(0)
            JSONObject(String(bytes, Charsets.UTF_8))
        } finally { connection.disconnect(); if (activeConnection === connection) activeConnection = null }
    }

    private fun validateToken(value: String) { require(value.matches(Regex("[A-Za-z0-9_-]{43}"))) }
    private class ServiceFailure(val status: Int) : RuntimeException("Synthetic service refused request")
    private fun zone(city: CityChoice): ZoneId = ZoneId.of(when (city) {
        CityChoice.BHUBANESWAR -> "Asia/Kolkata"; CityChoice.LONDON -> "Europe/London"
        CityChoice.SAO_PAULO -> "America/Sao_Paulo"; CityChoice.MANILA -> "Asia/Manila"
        CityChoice.MEXICO_CITY -> "America/Mexico_City"; CityChoice.NEW_YORK -> "America/New_York"
    })
}
