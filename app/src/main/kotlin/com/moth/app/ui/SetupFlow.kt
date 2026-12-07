package com.moth.app.ui

/**
 * Guided setup (MTH-045). One pure function chooses the single screen to show from facts read from the phone, so every
 * path can be unit-tested without a device and any return order works. See docs/SETUP_JOURNEY.md.
 */
enum class SetupStep {
    /** 13 or older is not confirmed: the age screen decides, unchanged. */
    AGE,
    /** This build has no counter: the older permission page is shown, unchanged. */
    UNAVAILABLE,
    /** Switched on but not reported running yet; Android is probably starting it. */
    STARTING,
    /** Switched on but not running after the grace period: Android stopped the counter (after an update). */
    STOPPED,
    /** The counter switched itself off for a payment or bank app (MTH-047): switch it back on, no setup again. */
    PAUSED_FOR_PAYMENT,
    DISCLOSURE,
    HEADS_UP,
    ALLOW_ONCE,
    TURN_ON,
    COUNTER_ON,
    STATUS_BAR,
    KEEP_RUNNING,
    TRY_IT,
    DONE,
}

/** What the person did during this setup run. In memory only; lost when Moth's process ends. */
data class SetupProgress(
    val disclosureAgreed: Boolean = false,
    /** Times the person came back from accessibility settings with the counter still off. */
    val accessReturns: Int = 0,
    /** The person went to App info (or said Android did not refuse) and came back. */
    val appInfoHandled: Boolean = false,
    /** The person said Android refused, so the Allow-once screen is shown even where it was not predicted. */
    val restrictedSeen: Boolean = false,
    val statusBarSkipped: Boolean = false,
    val batterySkipped: Boolean = false,
    val counterOnSeen: Boolean = false,
)

data class SetupFacts(
    val thirteenPlus: Boolean,
    val counterInBuild: Boolean,
    val switchedOn: Boolean,
    val running: Boolean,
    /** True once a switched-on service has had time to start; false while it may still be starting. */
    val graceOver: Boolean,
    val restrictedLikely: Boolean,
    val progress: SetupProgress,
    val notificationsApplies: Boolean,
    val notificationsAllowed: Boolean,
    val batteryUnrestricted: Boolean,
    /** First-run setup shows Counter is on and Try it; the Counter tab shows only what still needs doing. */
    val inOnboarding: Boolean,
    /** The counter switched itself off for a payment or bank app and has not been switched back on (MTH-047). */
    val pausedForPayment: Boolean = false,
)

fun nextSetupStep(f: SetupFacts): SetupStep {
    if (!f.thirteenPlus) return SetupStep.AGE
    if (!f.counterInBuild) return SetupStep.UNAVAILABLE
    if (f.switchedOn) {
        if (!f.running) return if (f.graceOver) SetupStep.STOPPED else SetupStep.STARTING
        if (f.inOnboarding && !f.progress.counterOnSeen) return SetupStep.COUNTER_ON
        if (f.notificationsApplies && !f.notificationsAllowed && !f.progress.statusBarSkipped) return SetupStep.STATUS_BAR
        if (!f.batteryUnrestricted && !f.progress.batterySkipped) return SetupStep.KEEP_RUNNING
        return if (f.inOnboarding) SetupStep.TRY_IT else SetupStep.DONE
    }
    // It was on until a payment app opened, so the disclosure was agreed and any restricted setting allowed already.
    // Should Android refuse anyway ("Android said no"), the usual Allow-once path follows without the disclosure again.
    if (f.pausedForPayment && !f.progress.restrictedSeen) return SetupStep.PAUSED_FOR_PAYMENT
    // Nobody is asked to lower a protection before they know what the counter is for.
    if (!f.progress.disclosureAgreed && !f.pausedForPayment) return SetupStep.DISCLOSURE
    val restricted = f.restrictedLikely || f.progress.restrictedSeen
    if (restricted && !f.progress.appInfoHandled) {
        return if (f.progress.accessReturns == 0) SetupStep.HEADS_UP else SetupStep.ALLOW_ONCE
    }
    return SetupStep.TURN_ON
}

internal fun MothUiState.setupFacts(inOnboarding: Boolean) = SetupFacts(
    thirteenPlus = preferences.ageBand == AgeBand.AGE_13_PLUS,
    counterInBuild = permissions.testerAvailable,
    switchedOn = permissions.testerOn,
    running = permissions.running,
    graceOver = permissions.graceOver,
    restrictedLikely = permissions.restrictedLikely,
    progress = permissions.setup,
    notificationsApplies = permissions.notificationsApplies,
    notificationsAllowed = permissions.notificationsAllowed,
    batteryUnrestricted = permissions.batteryUnrestricted,
    inOnboarding = inOnboarding,
    pausedForPayment = permissions.pausedForPayment,
)
