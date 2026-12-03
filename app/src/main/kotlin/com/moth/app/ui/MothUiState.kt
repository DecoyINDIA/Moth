package com.moth.app.ui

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
enum class MetricKind { MANUAL_TIME, APP_TIME, FEED_TIME }
enum class TimerPhase { IDLE, RUNNING, PAUSED }
enum class FeedKind { INSTAGRAM_REELS, X }
enum class CapabilityStatus { UNVERIFIED, AVAILABLE, DISABLED, PERMISSION_REQUIRED, UNSUPPORTED }
enum class PermissionKind { ACCESSIBILITY, USAGE_ACCESS, OVERLAY }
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

data class MothTimerUi(
    val phase: TimerPhase = TimerPhase.IDLE,
    val elapsedSeconds: Long = 0,
    val metric: MetricKind = MetricKind.MANUAL_TIME,
    val startedAtEpochMillis: Long? = null,
)

data class MothSessionUi(
    val id: String,
    val startedAtEpochMillis: Long,
    val durationSeconds: Long,
    val metric: MetricKind,
    val feed: FeedKind? = null,
    val itemCount: Int? = null,
    val interrupted: Boolean = false,
    val markedUseful: Boolean = false,
)

data class MothFeedUi(
    val kind: FeedKind,
    val status: CapabilityStatus = CapabilityStatus.UNVERIFIED,
    val enabled: Boolean = false,
    val detectorVersion: String = "0.1.0",
)

data class MothPermissionsUi(
    val accessibilityConnected: Boolean = false,
    val usageAccess: Boolean = false,
    val overlayGranted: Boolean = false,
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
    val timer: MothTimerUi = MothTimerUi(),
    val sessions: List<MothSessionUi> = emptyList(),
    val activities: List<MothActivityUi> = DefaultMothActivities,
    val feeds: List<MothFeedUi> = FeedKind.entries.map { MothFeedUi(it) },
    val permissions: MothPermissionsUi = MothPermissionsUi(),
    val comparison: MothComparisonUi = MothComparisonUi(),
    val overlayPreviewShowing: Boolean = false,
    val exportBusy: Boolean = false,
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
    data class SetVoicePack(val value: VoicePack) : MothAction
    data class SetTone(val value: MothTone) : MothAction
    data class SetTheme(val value: MothTheme) : MothAction
    data class SetReducedMotion(val value: Boolean) : MothAction
    data class SetHaptics(val value: Boolean) : MothAction
    data class SetRetentionDays(val value: Int) : MothAction
    data class SetActivitySelected(val kind: ActivityKind, val value: Boolean) : MothAction
    data class SetActivityMinutes(val kind: ActivityKind, val minutes: Int) : MothAction
    data class SetSessionUseful(val id: String, val value: Boolean) : MothAction
    data class DeleteSession(val id: String) : MothAction
    data object StartTimer : MothAction
    data object PauseTimer : MothAction
    data object ResumeTimer : MothAction
    data object FinishTimer : MothAction
    data class SetFeedEnabled(val kind: FeedKind, val value: Boolean) : MothAction
    data class OpenPermissionSettings(val kind: PermissionKind) : MothAction
    data object RefreshPermissions : MothAction
    data object OpenAccessibilitySettings : MothAction
    data class SetOverlayTime(val value: Boolean) : MothAction
    data class SetOverlayCount(val value: Boolean) : MothAction
    data class SetOverlayComparison(val value: Boolean) : MothAction
    data class SetOverlayEdge(val value: OverlayEdge) : MothAction
    data object ShowOverlayPreview : MothAction
    data object HideOverlayPreview : MothAction
    data class SetCity(val value: CityChoice) : MothAction
    data class RunComparisonLab(val scenario: LabScenario) : MothAction
    data object StopComparisonLab : MothAction
    data class SetLabMinutes(val value: Int) : MothAction
    data object ExportData : MothAction
    data object DeleteAllData : MothAction
    data object LoadThirdPartyNotices : MothAction
    data object RetrySettings : MothAction
    data object DismissNotice : MothAction
}
