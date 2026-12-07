package com.moth.app.ui

/** Presentation contracts. No permission, storage, network, or measurement side effects live in UI. */
/**
 * Moth asks only whether the person is 13 or older. No age band, birth date or residence is collected.
 * UNKNOWN means not yet confirmed; counting stays off until AGE_13_PLUS is confirmed.
 */
enum class AgeBand {
    UNKNOWN, UNDER_13, AGE_13_PLUS;

    companion object {
        /** Bands saved by earlier builds read as a 13+ confirmation; anything else unrecognized is rejected. */
        private val legacyThirteenPlus = setOf("TEEN_13_15", "TEEN_16_17", "ADULT_18_24", "ADULT_25_PLUS")

        fun fromStored(name: String): AgeBand? =
            entries.firstOrNull { it.name == name } ?: AGE_13_PLUS.takeIf { name in legacyThirteenPlus }
    }
}

/**
 * Maps to core policy. A 13+ confirmation carries no band, so no band-specific approval can apply:
 * it maps to core UNKNOWN, which keeps real observation and comparison closed.
 */
fun AgeBand.toCore(): com.moth.core.AgeBand = when (this) {
    AgeBand.UNKNOWN, AgeBand.AGE_13_PLUS -> com.moth.core.AgeBand.UNKNOWN
    AgeBand.UNDER_13 -> com.moth.core.AgeBand.UNDER_13
}
enum class MothTone { PLAIN, PLAYFUL_PREVIEW }
enum class MothTheme { SYSTEM, LIGHT, DARK }
enum class VoicePack(val tag: String) {
    GLOBAL("en-001"), HINGLISH("hi-Latn-IN"), PORTUGUESE_BR("pt-BR"),
    TAGLISH("fil-PH"), ENGLISH_UK("en-GB"), SPANISH_MX("es-MX")
}
enum class ActivityKind { READ, MUSIC, GAME, CREATE, LEARN, WALK, REST, FRIENDS }
enum class PermissionKind { ACCESSIBILITY }
/** Where the floating counter starts. STATUS_BAR docks it in the status bar band beside the front camera. */
enum class OverlayEdge { STATUS_BAR, LEFT, CENTER, RIGHT }
enum class ComparisonStatus { RELEASE_GATED, OFF, LOADING, AVAILABLE, SPARSE, STALE, OFFLINE, ERROR }
enum class LabScenario { LIVE, SPARSE, STALE, OFFLINE }
enum class LabStatus { IDLE, LOADING, READY, SPARSE, STALE, OFFLINE, ERROR }
/** Comparison cities. The city is never asked for or stored; it is read from the phone's time zone setting. */
enum class CityChoice(val id: String, val zone: String, private val aliases: Set<String> = emptySet()) {
    BHUBANESWAR("IN-BBSR", "Asia/Kolkata", setOf("Asia/Calcutta")),
    LONDON("GB-LON", "Europe/London", setOf("GB", "GB-Eire")),
    SAO_PAULO("BR-SAO", "America/Sao_Paulo", setOf("Brazil/East")),
    MANILA("PH-MNL", "Asia/Manila"),
    MEXICO_CITY("MX-MEX", "America/Mexico_City", setOf("Mexico/General")),
    NEW_YORK("US-NYC", "America/New_York", setOf("US/Eastern", "EST5EDT"));

    companion object {
        /** The comparison city for a time zone id, or null when the zone has no comparison city. */
        fun fromZone(zoneId: String): CityChoice? = entries.firstOrNull { zoneId == it.zone || zoneId in it.aliases }
    }
}

data class MothPreferencesUi(
    val onboardingCompleted: Boolean = false,
    val ageBand: AgeBand = AgeBand.UNKNOWN,
    val voicePack: VoicePack = VoicePack.GLOBAL,
    val tone: MothTone = MothTone.PLAIN,
    val theme: MothTheme = MothTheme.LIGHT,
    val reducedMotion: Boolean = false,
    val haptics: Boolean = true,
    val retentionDays: Int = 30,
    val showOverlayTime: Boolean = true,
    val showOverlayCount: Boolean = true,
    val showOverlayComparison: Boolean = true,
    val overlayEdge: OverlayEdge = OverlayEdge.STATUS_BAR,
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
    /** The service has configured itself in this process. Switched on but not running means Android stopped it. */
    val running: Boolean = testerOn,
    /** False while a switched-on service may still be starting. */
    val graceOver: Boolean = true,
    /** Android 13+ and not installed from the Play Store: Android probably refuses the switch the first time. */
    val restrictedLikely: Boolean = false,
    /** Android 13+ asks for notification permission before the status bar number can show. */
    val notificationsApplies: Boolean = false,
    val notificationsAllowed: Boolean = true,
    /** Android has stopped showing the notification prompt, so only Android's settings can allow it now. */
    val notificationPromptBlocked: Boolean = false,
    /** Android's battery optimization is off for Moth. Defaults to true so builds without the counter show no step. */
    val batteryUnrestricted: Boolean = true,
    /** The counter switched itself off for a payment or bank app (MTH-047) and is still off. */
    val pausedForPayment: Boolean = false,
    /** Samsung words its settings differently ("Installed apps" rather than "Downloaded apps"). */
    val samsung: Boolean = false,
    /** Watched apps installed on this phone, for the Try it screen. */
    val watchedInstalled: List<String> = emptyList(),
    val setup: SetupProgress = SetupProgress(),
)

data class MothComparisonUi(
    val status: ComparisonStatus = ComparisonStatus.RELEASE_GATED,
    /** From the time zone setting; null when it is not a comparison city. Not stored. */
    val city: CityChoice? = null,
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
    /** Unverified tester counts per app (package name, count), in memory only; empty without the tester. */
    val tally: List<Pair<String, Long>> = emptyList(),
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
    data class SetTheme(val value: MothTheme) : MothAction
    data class SetReducedMotion(val value: Boolean) : MothAction
    data class SetHaptics(val value: Boolean) : MothAction
    data class OpenPermissionSettings(val kind: PermissionKind) : MothAction
    data object RefreshPermissions : MothAction
    data object OpenAccessibilitySettings : MothAction
    // Guided setup (MTH-045). The Activity builds every Android intent; none of these reaches the view model.
    data object AgreeCounterDisclosure : MothAction
    /** Opens accessibility settings from setup, highlighting Moth's row where Android allows it. */
    data object TurnOnCounter : MothAction
    data object OpenAppInfo : MothAction
    /** Android did not refuse, or the person wants to skip App info: go on to the switch. */
    data object SkipAllowOnce : MothAction
    /** Android refused although Moth did not expect it: show how to allow restricted settings. */
    data object ShowAllowOnce : MothAction
    data object ContinueCounterOn : MothAction
    data object RequestNotifications : MothAction
    data object SkipStatusBar : MothAction
    data object RequestBatteryUnrestricted : MothAction
    data object SkipBattery : MothAction
    data class OpenWatchedApp(val packageName: String) : MothAction
    /** Clears the unverified tester counts. */
    data object ResetTally : MothAction
    data class SetOverlayTime(val value: Boolean) : MothAction
    data class SetOverlayCount(val value: Boolean) : MothAction
    data class SetOverlayComparison(val value: Boolean) : MothAction
    data class SetOverlayEdge(val value: OverlayEdge) : MothAction
    data class RunComparisonLab(val scenario: LabScenario) : MothAction
    data object StopComparisonLab : MothAction
    data class SetLabMinutes(val value: Int) : MothAction
    data object DeleteAllData : MothAction
    data object LoadThirdPartyNotices : MothAction
    data object RetrySettings : MothAction
    data object DismissNotice : MothAction
}
