package com.moth.app.data

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.moth.app.ui.*
import kotlinx.coroutines.flow.first

private val Context.mothPreferences by preferencesDataStore(
    name = "moth_preferences",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

data class SavedPreferences(
    val ui: MothPreferencesUi = MothPreferencesUi(),
    val activities: List<MothActivityUi> = DefaultMothActivities,
    val city: CityChoice = CityChoice.BHUBANESWAR,
)

/** Coarse configuration only, OS-private and excluded from backup; no secrets or approval receipts. */
class PreferencesRepository(private val context: Context) {
    suspend fun read(): SavedPreferences {
        val p = context.mothPreferences.data.first()
        return SavedPreferences(
            ui = MothPreferencesUi(
                onboardingCompleted = p[bool("onboarded")] ?: false,
                ageBand = enum(p, "age", AgeBand.UNKNOWN),
                residence = enum(p, "residence", ResidenceRegion.UNKNOWN),
                voicePack = enum(p, "voice", VoicePack.GLOBAL),
                tone = enum(p, "tone", MothTone.PLAIN),
                theme = enum(p, "theme", MothTheme.SYSTEM),
                reducedMotion = p[bool("motion")] ?: false,
                haptics = p[bool("haptics")] ?: true,
                retentionDays = (p[int("retention")] ?: 30).takeIf { it in setOf(0, 7, 14, 30) } ?: 30,
                showOverlayTime = p[bool("overlay_time")] ?: true,
                showOverlayCount = p[bool("overlay_count")] ?: true,
                showOverlayComparison = p[bool("overlay_city")] ?: true,
                overlayEdge = enum(p, "edge", OverlayEdge.RIGHT),
            ),
            activities = DefaultMothActivities.map {
                it.copy(selected = p[bool("activity_${it.kind}_selected")] ?: false,
                    minutes = (p[int("activity_${it.kind}_minutes")] ?: it.minutes).coerceIn(1, 180))
            },
            city = enum(p, "city", CityChoice.BHUBANESWAR),
        )
    }

    suspend fun write(value: SavedPreferences) {
        context.mothPreferences.edit { p ->
            val ui = value.ui
            p[bool("onboarded")] = ui.onboardingCompleted
            p[str("age")] = ui.ageBand.name
            p[str("residence")] = ui.residence.name
            p[str("voice")] = ui.voicePack.name
            p[str("tone")] = ui.tone.name
            p[str("theme")] = ui.theme.name
            p[bool("motion")] = ui.reducedMotion
            p[bool("haptics")] = ui.haptics
            p[int("retention")] = ui.retentionDays
            p[bool("overlay_time")] = ui.showOverlayTime
            p[bool("overlay_count")] = ui.showOverlayCount
            p[bool("overlay_city")] = ui.showOverlayComparison
            p[str("edge")] = ui.overlayEdge.name
            p[str("city")] = value.city.name
            value.activities.forEach { activity ->
                p[bool("activity_${activity.kind}_selected")] = activity.selected
                p[int("activity_${activity.kind}_minutes")] = activity.minutes
            }
        }
    }

    suspend fun clear() { context.mothPreferences.edit { it.clear() } }

    private inline fun <reified E : Enum<E>> enum(p: Preferences, key: String, fallback: E): E =
        p[str(key)]?.let { value -> enumValues<E>().firstOrNull { it.name == value } } ?: fallback

    private fun str(key: String) = stringPreferencesKey(key)
    private fun int(key: String) = intPreferencesKey(key)
    private fun bool(key: String) = booleanPreferencesKey(key)
}

