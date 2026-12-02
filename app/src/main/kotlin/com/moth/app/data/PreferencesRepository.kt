package com.moth.app.data

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.moth.app.ui.*
import kotlinx.coroutines.flow.first

private val settingsRecoveryRequired = booleanPreferencesKey("settings_recovery_required")

private val Context.mothPreferences by preferencesDataStore(
    name = "moth_preferences",
    // Persist a closed state. Replacing unreadable policy with defaults could widen retention
    // or lose an age restriction while independently encrypted history still survives.
    corruptionHandler = ReplaceFileCorruptionHandler { mutablePreferencesOf(settingsRecoveryRequired to true) },
)

data class SavedPreferences(
    val ui: MothPreferencesUi = MothPreferencesUi(),
    val activities: List<MothActivityUi> = DefaultMothActivities,
    val city: CityChoice = CityChoice.BHUBANESWAR,
)

/** Coarse configuration only, OS-private and excluded from backup; no secrets or approval receipts. */
class PreferencesRepository(private val context: Context) {
    suspend fun read(requireEstablishedSettings: Boolean = false): SavedPreferences {
        val p = context.mothPreferences.data.first()
        check(p[settingsRecoveryRequired] != true) { "Settings require explicit recovery" }
        if (p.asMap().isEmpty()) {
            check(!requireEstablishedSettings) { "History exists without its privacy settings" }
            return SavedPreferences()
        }
        // Privacy policy must be explicit in an established store. UNKNOWN is a valid user
        // choice; a missing, unknown-version or malformed field is not that choice.
        val age = requiredEnum<AgeBand>(p, "age")
        val residence = requiredEnum<ResidenceRegion>(p, "residence")
        val retention = requireNotNull(p[int("retention")]).also { require(it in setOf(0, 7, 14, 30)) }
        return SavedPreferences(
            ui = MothPreferencesUi(
                onboardingCompleted = p[bool("onboarded")] ?: false,
                ageBand = age,
                residence = residence,
                voicePack = enum(p, "voice", VoicePack.GLOBAL),
                tone = enum(p, "tone", MothTone.PLAIN),
                theme = enum(p, "theme", MothTheme.SYSTEM),
                reducedMotion = p[bool("motion")] ?: false,
                haptics = p[bool("haptics")] ?: true,
                retentionDays = retention,
                showOverlayTime = p[bool("overlay_time")] ?: true,
                showOverlayCount = p[bool("overlay_count")] ?: true,
                showOverlayComparison = p[bool("overlay_city")] ?: true,
                overlayEdge = enum(p, "edge", OverlayEdge.CENTER),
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
            check(p[settingsRecoveryRequired] != true) { "Settings require explicit recovery" }
            replace(p, value)
        }
    }

    /** Call only after the owner has successfully erased history and its encryption key. */
    suspend fun resetAfterHistoryErased() {
        context.mothPreferences.edit { p -> replace(p, SavedPreferences()) }
    }

    private fun replace(p: MutablePreferences, value: SavedPreferences) {
        val ui = value.ui
        require(ui.retentionDays in setOf(0, 7, 14, 30))
        // One DataStore transaction; no empty/default-policy interval during restriction.
        p.clear()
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

    private inline fun <reified E : Enum<E>> requiredEnum(p: Preferences, key: String): E =
        requireNotNull(p[str(key)]?.let { value -> enumValues<E>().firstOrNull { it.name == value } })

    private inline fun <reified E : Enum<E>> enum(p: Preferences, key: String, fallback: E): E =
        p[str(key)]?.let { value -> enumValues<E>().firstOrNull { it.name == value } } ?: fallback

    private fun str(key: String) = stringPreferencesKey(key)
    private fun int(key: String) = intPreferencesKey(key)
    private fun bool(key: String) = booleanPreferencesKey(key)
}

