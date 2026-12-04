package com.moth.app.ui

import com.moth.core.DayTally

/** Presentation contracts. No permission, storage, network, or measurement side effects live in UI. */
enum class AgeBand { UNKNOWN, UNDER_13, TEEN_13_15, TEEN_16_17, ADULT_18_24, ADULT_25_PLUS }

/** Maps UI age bands to core policy age bands without altering persisted enum names. */
fun AgeBand.toCore(): com.moth.core.AgeBand = when (this) {
    AgeBand.UNKNOWN -> com.moth.core.AgeBand.UNKNOWN
    AgeBand.UNDER_13 -> com.moth.core.AgeBand.UNDER_13
    AgeBand.TEEN_13_15 -> com.moth.core.AgeBand.AGE_13_15
    AgeBand.TEEN_16_17 -> com.moth.core.AgeBand.AGE_16_17
    AgeBand.ADULT_18_24 -> com.moth.core.AgeBand.AGE_18_24
    AgeBand.ADULT_25_PLUS -> com.moth.core.AgeBand.AGE_25_PLUS
}
enum class ResidenceRegion { UNKNOWN, INDIA, EU_EEA, UK, USA, BRAZIL, AUSTRALIA, OTHER }
enum class MothTone { PLAIN, PLAYFUL_PREVIEW }
enum class MothTheme { SYSTEM, LIGHT, DARK }
enum class VoicePack(val tag: String) {
    GLOBAL("en-001"), HINGLISH("hi-Latn-IN"), PORTUGUESE_BR("pt-BR"),
    TAGLISH("fil-PH"), ENGLISH_UK("en-GB"), SPANISH_MX("es-MX")
}
enum class ActivityKind { READ, MUSIC, GAME, CREATE, LEARN, WALK, REST, FRIENDS }
enum class PermissionKind { ACCESSIBILITY }
enum class OverlayEdge { LEFT, CENTER, RIGHT }
enum class ComparisonStatus { RELEASE_GATED, OFF, LOADING, AVAILABLE, SPARSE, STALE, OFFLINE, ERROR }
enum class LabScenario { LIVE, SPARSE, STALE, OFFLINE }
enum class LabStatus { IDLE, LOADING, READY, SPARSE, STALE, OFFLINE, ERROR }
enum class CityChoice(val id: String) {
    BHUBANESWAR("IN-BBSR"), LONDON("GB-LON"), SAO_PAULO("BR-SAO"),
    MANILA("PH-MNL"), MEXICO_CITY("MX-MEX"), NEW_YORK("US-NYC")
}

data class MothPreferencesUi(
    val onboardingCompleted: Boolean = false,
    val ageBand: AgeBand = AgeBand.UNKNOWN,
    val residence: ResidenceRegion = ResidenceRegion.UNKNOWN,
    val voicePack: VoicePack = VoicePack.GLOBAL,
    val tone: MothTone = MothTone.PLAIN,
    val theme: MothTheme = MothTheme.SYSTEM,
    val reducedMotion: Boolean = false,
    val haptics: Boolean = true,
    val retentionDays: Int = 30,
    val showOverlayTime: Boolean = true,
    val showOverlayCount: Boolean = true,
    val showOverlayComparison: Boolean = true,
    val overlayEdge: OverlayEdge = OverlayEdge.CENTER,
)

/** Persisted activity choices from earlier builds; kept in storage, no longer shown. */
data class MothActivityUi(
    val kind: ActivityKind,
    val minutes: Int,
    val selected: Boolean = false,
)

val DefaultMothActivities = listOf(
    MothActivityUi(ActivityKind.READ, 10),
    MothActivityUi(ActivityKind.MUSIC, 4),
    MothActivityUi(ActivityKind.GAME, 15),
    MothActivityUi(ActivityKind.CREATE, 10),
    MothActivityUi(ActivityKind.LEARN, 10),
    MothActivityUi(ActivityKind.WALK, 10),
    MothActivityUi(ActivityKind.REST, 5),
    MothActivityUi(ActivityKind.FRIENDS, 10),
)

data class MothPermissionsUi(
    /** True only in the local tester build, where the observation service is enabled in its manifest. */
    val testerAvailable: Boolean = false,
    /** The tester's accessibility service is switched on in Android's accessibility settings. */
    val testerOn: Boolean = false,
)

data class MothComparisonUi(
    val status: ComparisonStatus = ComparisonStatus.RELEASE_GATED,
    val city: CityChoice = CityChoice.BHUBANESWAR,
    val bandLower: Int? = null,
    val bandUpper: Int? = null,
    val cutoffEpochMillis: Long? = null,
    val labAvailable: Boolean = false,
    val labStatus: LabStatus = LabStatus.IDLE,
    val labScenario: LabScenario = LabScenario.LIVE,
    val labBandLower: Int? = null,
    val labBandUpper: Int? = null,
    val labUpdatedEpochMillis: Long? = null,
    val labOwnMinutes: Int = 18,
    val labCutoffMinutes: Int? = null,
    val labExpiresAtElapsedMs: Long? = null,
)

data class MothUiState(
    val isLoading: Boolean = false,
    val preferences: MothPreferencesUi = MothPreferencesUi(),
    val permissions: MothPermissionsUi = MothPermissionsUi(),
    /** Today's unverified tester counts per app (package name, count); empty without the tester. */
    val tally: List<Pair<String, Long>> = emptyList(),
    /** The tester's saved days of unverified counts, newest first; kept on this phone only. */
    val tallyDays: List<DayTally> = emptyList(),
    val comparison: MothComparisonUi = MothComparisonUi(),
    val thirdPartyNotices: String? = null,
    val noticesLoading: Boolean = false,
    val noticesError: Boolean = false,
    val notice: String? = null,
    val versionName: String = "0.1.0",
    val settingsRecoveryRequired: Boolean = false,
    val historyUnavailable: Boolean = false,
)

sealed interface MothAction {
    data object CompleteOnboarding : MothAction
    data class SetAgeBand(val value: AgeBand) : MothAction
    data class SetResidence(val value: ResidenceRegion) : MothAction
    data class SetTheme(val value: MothTheme) : MothAction
    data class SetReducedMotion(val value: Boolean) : MothAction
    data class SetHaptics(val value: Boolean) : MothAction
    data class OpenPermissionSettings(val kind: PermissionKind) : MothAction
    data object RefreshPermissions : MothAction
    data object OpenAccessibilitySettings : MothAction
    /** Clears the unverified tester counts. */
    data object ResetTally : MothAction
    data class SetOverlayTime(val value: Boolean) : MothAction
    data class SetOverlayCount(val value: Boolean) : MothAction
    data class SetOverlayComparison(val value: Boolean) : MothAction
    data class SetOverlayEdge(val value: OverlayEdge) : MothAction
    data class SetCity(val value: CityChoice) : MothAction
    data class RunComparisonLab(val scenario: LabScenario) : MothAction
    data object StopComparisonLab : MothAction
    data class SetLabMinutes(val value: Int) : MothAction
    data object DeleteAllData : MothAction
    data object LoadThirdPartyNotices : MothAction
    data object RetrySettings : MothAction
    data object DismissNotice : MothAction
}
