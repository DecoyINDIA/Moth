package com.moth.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class SetupFlowTest {
    private val fresh = SetupFacts(
        thirteenPlus = true, counterInBuild = true, switchedOn = false, running = false, graceOver = true,
        restrictedLikely = false, progress = SetupProgress(), notificationsApplies = true, notificationsAllowed = false,
        batteryUnrestricted = false, inOnboarding = true,
    )
    private val agreed = SetupProgress(disclosureAgreed = true)
    private val on = fresh.copy(switchedOn = true, running = true, progress = agreed)

    private fun step(f: SetupFacts) = nextSetupStep(f)

    @Test fun under13AndUnknownNeverReachCounterSteps() {
        // Even with the counter on and every step pending, an unconfirmed or under-13 answer stays on the age screen.
        assertEquals(SetupStep.AGE, step(on.copy(thirteenPlus = false)))
        assertEquals(SetupStep.AGE, step(fresh.copy(thirteenPlus = false, restrictedLikely = true, progress = agreed)))
    }

    @Test fun buildWithoutCounterKeepsTheOldPage() {
        assertEquals(SetupStep.UNAVAILABLE, step(fresh.copy(counterInBuild = false)))
    }

    @Test fun disclosureComesBeforeEverySettingsStep() {
        assertEquals(SetupStep.DISCLOSURE, step(fresh))
        assertEquals(SetupStep.DISCLOSURE, step(fresh.copy(restrictedLikely = true)))
        assertEquals(SetupStep.DISCLOSURE, step(fresh.copy(restrictedLikely = true, progress = SetupProgress(accessReturns = 2))))
    }

    @Test fun notRestrictedGoesStraightToTurnItOn() {
        assertEquals(SetupStep.TURN_ON, step(fresh.copy(progress = agreed)))
    }

    @Test fun restrictedWalksHeadsUpThenAllowOnceThenTurnItOn() {
        val restricted = fresh.copy(restrictedLikely = true)
        assertEquals(SetupStep.HEADS_UP, step(restricted.copy(progress = agreed)))
        assertEquals(SetupStep.ALLOW_ONCE, step(restricted.copy(progress = agreed.copy(accessReturns = 1))))
        assertEquals(SetupStep.ALLOW_ONCE, step(restricted.copy(progress = agreed.copy(accessReturns = 3))))
        assertEquals(SetupStep.TURN_ON, step(restricted.copy(progress = agreed.copy(accessReturns = 1, appInfoHandled = true))))
    }

    @Test fun anyReturnOrderLandsOnAScreenThatHasAWayOn() {
        // Back from App info before accessibility settings: the answer is still Turn it on, never a dead end.
        val restricted = fresh.copy(restrictedLikely = true, progress = agreed.copy(appInfoHandled = true))
        assertEquals(SetupStep.TURN_ON, step(restricted))
    }

    @Test fun androidSaidNoWhereMothDidNotExpectIt() {
        // Not predicted as restricted; the person taps "Android said no" after a refused attempt.
        val said = agreed.copy(restrictedSeen = true, accessReturns = 1, appInfoHandled = false)
        assertEquals(SetupStep.ALLOW_ONCE, step(fresh.copy(progress = said)))
        // ...and after App info they are back at Turn it on, which still offers "Android said no".
        assertEquals(SetupStep.TURN_ON, step(fresh.copy(progress = said.copy(appInfoHandled = true))))
    }

    @Test fun switchedOnButNotRunningStartsThenStops() {
        val unreported = on.copy(running = false)
        assertEquals(SetupStep.STARTING, step(unreported.copy(graceOver = false)))
        assertEquals(SetupStep.STOPPED, step(unreported.copy(graceOver = true)))
        // The stopped card is a card on the Counter tab too, not only first-run setup.
        assertEquals(SetupStep.STOPPED, step(unreported.copy(inOnboarding = false)))
    }

    @Test fun switchedOnSkipsTheOffScreensEvenIfRestrictedWasPredicted() {
        assertEquals(SetupStep.COUNTER_ON, step(on.copy(restrictedLikely = true, progress = SetupProgress())))
    }

    @Test fun runningCounterGoesThroughEachOptionalStepOnce() {
        assertEquals(SetupStep.COUNTER_ON, step(on))
        val seen = on.copy(progress = agreed.copy(counterOnSeen = true))
        assertEquals(SetupStep.STATUS_BAR, step(seen))
        val statusDone = seen.copy(notificationsAllowed = true)
        assertEquals(SetupStep.KEEP_RUNNING, step(statusDone))
        assertEquals(SetupStep.TRY_IT, step(statusDone.copy(batteryUnrestricted = true)))
    }

    @Test fun skippedOptionalStepsDoNotComeBackInSetup() {
        val seen = on.copy(progress = agreed.copy(counterOnSeen = true, statusBarSkipped = true, batterySkipped = true))
        assertEquals(SetupStep.TRY_IT, step(seen))
    }

    @Test fun statusBarStepOnlyWhereAndroidAsks() {
        val seen = on.copy(progress = agreed.copy(counterOnSeen = true))
        assertEquals(SetupStep.KEEP_RUNNING, step(seen.copy(notificationsApplies = false)))
    }

    @Test fun counterTabShowsOnlyWhatStillNeedsDoing() {
        val tab = on.copy(inOnboarding = false)
        assertEquals(SetupStep.STATUS_BAR, step(tab))
        assertEquals(SetupStep.KEEP_RUNNING, step(tab.copy(notificationsAllowed = true)))
        assertEquals(SetupStep.DONE, step(tab.copy(notificationsAllowed = true, batteryUnrestricted = true)))
        assertEquals(SetupStep.DONE, step(tab.copy(progress = SetupProgress(statusBarSkipped = true, batterySkipped = true))))
        // Counter off on the tab: the same off-screens as first-run setup, starting with the disclosure.
        assertEquals(SetupStep.DISCLOSURE, step(fresh.copy(inOnboarding = false)))
    }
}
