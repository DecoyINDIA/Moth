package com.moth.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.moth.app.R

/**
 * Guided counter setup (MTH-045): the one screen [nextSetupStep] picks, shown during first-run setup and, with only
 * what still needs doing, as a card on the Counter tab. Text only. Moth announces each Android screen in its own
 * words before sending the person there, never presses anything in Settings, and reads the real state afterwards.
 *
 * [onSkipSetup] ends first-run setup and is offered only there. On the Counter tab a card is not modal: it goes away when
 * its step is done, and the optional ones (status bar number, battery) when skipped, until Moth restarts.
 */
@Composable
internal fun CounterSetupStep(state: MothUiState, onboarding: Boolean, onAction: (MothAction) -> Unit, onSkipSetup: () -> Unit) {
    val appName = stringResource(R.string.app_name)
    val permissions = state.permissions
    val samsung = permissions.samsung
    val notNow = stringResource(R.string.setup_not_now)
    val openSettings = stringResource(R.string.setup_open_settings)
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        when (nextSetupStep(state.setupFacts(onboarding))) {
            SetupStep.AGE, SetupStep.UNAVAILABLE, SetupStep.DONE -> Unit
            SetupStep.STARTING -> MothNotice(
                stringResource(R.string.setup_starting_title), stringResource(R.string.setup_starting_body, appName), Glyph.ACCESSIBILITY, emphasized = true,
            )
            SetupStep.STOPPED -> {
                MothNotice(
                    stringResource(R.string.setup_stopped_title),
                    stringResource(if (samsung) R.string.setup_stopped_body_samsung else R.string.setup_stopped_body_other, appName),
                    Glyph.ACCESSIBILITY, emphasized = true,
                )
                MothPrimaryButton(openSettings, { onAction(MothAction.TurnOnCounter) })
            }
            SetupStep.PAUSED_FOR_PAYMENT -> {
                MothNotice(
                    stringResource(R.string.setup_paused_title),
                    stringResource(if (samsung) R.string.setup_paused_body_samsung else R.string.setup_paused_body_other, appName),
                    Glyph.ACCESSIBILITY, emphasized = true,
                )
                MothPrimaryButton(stringResource(R.string.setup_paused_turn_on), { onAction(MothAction.TurnOnCounter) })
                if (permissions.setup.accessReturns > 0) MothSecondaryButton(stringResource(R.string.setup_android_said_no), { onAction(MothAction.ShowAllowOnce) })
                if (onboarding) MothSecondaryButton(notNow, onSkipSetup)
            }
            SetupStep.DISCLOSURE -> {
                // The Google Play prominent disclosure, unchanged in substance: it comes before any settings page opens.
                MothNotice(
                    stringResource(R.string.counter_disclosure_title), stringResource(R.string.counter_disclosure_body), Glyph.PRIVACY, emphasized = true,
                    titleIsHeading = true,
                )
                MothPrimaryButton(stringResource(R.string.counter_disclosure_agree), { onAction(MothAction.AgreeCounterDisclosure) })
                if (onboarding) MothSecondaryButton(stringResource(R.string.counter_disclosure_decline), onSkipSetup)
            }
            SetupStep.HEADS_UP -> {
                MothNotice(
                    stringResource(R.string.setup_heads_up_title),
                    stringResource(if (samsung) R.string.setup_heads_up_body_samsung else R.string.setup_heads_up_body_other, appName),
                    Glyph.ACCESSIBILITY, emphasized = true,
                )
                MothPrimaryButton(openSettings, { onAction(MothAction.TurnOnCounter) })
                if (onboarding) MothSecondaryButton(notNow, onSkipSetup)
            }
            SetupStep.ALLOW_ONCE -> {
                MothNotice(
                    stringResource(R.string.setup_allow_once_title, appName), stringResource(R.string.setup_allow_once_body),
                    Glyph.ACCESSIBILITY, emphasized = true,
                )
                MothPrimaryButton(stringResource(R.string.setup_open_app_info), { onAction(MothAction.OpenAppInfo) })
                MothSecondaryButton(stringResource(R.string.setup_allow_once_skip), { onAction(MothAction.SkipAllowOnce) })
            }
            SetupStep.TURN_ON -> {
                MothNotice(
                    stringResource(R.string.setup_turn_on_title),
                    stringResource(if (samsung) R.string.setup_turn_on_body_samsung else R.string.setup_turn_on_body_other, appName),
                    Glyph.ACCESSIBILITY, emphasized = true,
                )
                MothPrimaryButton(openSettings, { onAction(MothAction.TurnOnCounter) })
                // A way past a wrong guess: Android refused although Moth did not expect it.
                if (permissions.setup.accessReturns > 0) MothSecondaryButton(stringResource(R.string.setup_android_said_no), { onAction(MothAction.ShowAllowOnce) })
                if (onboarding) MothSecondaryButton(notNow, onSkipSetup)
            }
            SetupStep.COUNTER_ON -> {
                MothNotice(stringResource(R.string.setup_counter_on_title), stringResource(R.string.setup_counter_on_body), Glyph.ACCESSIBILITY, emphasized = true)
                MothPrimaryButton(stringResource(R.string.setup_continue), { onAction(MothAction.ContinueCounterOn) })
            }
            SetupStep.STATUS_BAR -> {
                MothNotice(stringResource(R.string.setup_status_bar_title), stringResource(R.string.setup_status_bar_body), Glyph.ACCESSIBILITY, emphasized = onboarding)
                MothPrimaryButton(
                    stringResource(if (permissions.notificationPromptBlocked) R.string.setup_status_bar_settings else R.string.setup_status_bar_allow),
                    { onAction(MothAction.RequestNotifications) },
                )
                MothSecondaryButton(notNow, { onAction(MothAction.SkipStatusBar) })
            }
            SetupStep.KEEP_RUNNING -> {
                MothNotice(stringResource(R.string.setup_keep_title), stringResource(R.string.setup_keep_body, appName), Glyph.ACCESSIBILITY, emphasized = onboarding)
                MothPrimaryButton(stringResource(R.string.setup_keep_allow), { onAction(MothAction.RequestBatteryUnrestricted) })
                MothSecondaryButton(notNow, { onAction(MothAction.SkipBattery) })
            }
            SetupStep.TRY_IT -> {
                MothNotice(stringResource(R.string.setup_try_title), stringResource(R.string.setup_try_body), Glyph.FEEDS, emphasized = true)
                permissions.watchedInstalled.forEach { app ->
                    MothSecondaryButton(stringResource(R.string.setup_open_app, watchedAppLabel(app)), { onAction(MothAction.OpenWatchedApp(app)) })
                }
                MothPrimaryButton(stringResource(R.string.begin_local), onSkipSetup)
            }
        }
    }
}

/** True when [CounterSetupStep] would show something, so the Counter tab can leave out an empty card. */
internal fun counterSetupPending(state: MothUiState): Boolean = nextSetupStep(state.setupFacts(inOnboarding = false)).let {
    it != SetupStep.AGE && it != SetupStep.UNAVAILABLE && it != SetupStep.DONE
}

@Composable
internal fun watchedAppLabel(packageName: String): String = stringResource(
    when (packageName) {
        "com.instagram.android" -> R.string.app_instagram
        "com.google.android.youtube" -> R.string.app_youtube
        "com.facebook.katana" -> R.string.app_facebook
        "com.instagram.barcelona" -> R.string.app_threads
        else -> R.string.app_x
    },
)
