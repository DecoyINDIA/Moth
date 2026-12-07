package com.moth.app

import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moth.app.measurement.PaymentPause
import com.moth.app.ui.AgeBand
import com.moth.app.ui.MothAction
import com.moth.app.ui.MothApp
import com.moth.app.ui.MothPermissionsUi
import com.moth.app.ui.PermissionKind

class MainActivity : ComponentActivity() {
    private lateinit var model: MothViewModel
    private val handler = Handler(Looper.getMainLooper())
    private val recheck = Runnable { refreshPermissions() }
    private var notificationDenials = 0
    // Android stops showing the prompt after two refusals; after that only its settings can allow it.
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) notificationDenials++
        refreshPermissions()
    }
    // The battery dialog is an activity over Moth, so Moth is not restarted when it closes: read the result here.
    private val batteryRequest = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { refreshPermissions() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        model = (application as MothApplication).model
        setContent {
            val state = model.state.collectAsStateWithLifecycle().value
            val dark = when (state.preferences.theme) {
                com.moth.app.ui.MothTheme.LIGHT -> false
                com.moth.app.ui.MothTheme.DARK -> true
                com.moth.app.ui.MothTheme.SYSTEM -> isSystemInDarkTheme()
            }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            MothApp(state) { action ->
                when (action) {
                    MothAction.RefreshPermissions -> refreshPermissions()
                    MothAction.OpenAccessibilitySettings -> openAccessibilitySettings()
                    is MothAction.OpenPermissionSettings ->
                        if (action.kind == PermissionKind.ACCESSIBILITY && state.permissions.testerAvailable) openAccessibilitySettings()
                        else model.dispatch(action)
                    MothAction.AgreeCounterDisclosure, MothAction.TurnOnCounter, MothAction.OpenAppInfo, MothAction.SkipAllowOnce,
                    MothAction.ShowAllowOnce, MothAction.ContinueCounterOn, MothAction.RequestNotifications,
                    MothAction.SkipStatusBar, MothAction.RequestBatteryUnrestricted, MothAction.SkipBattery,
                    is MothAction.OpenWatchedApp -> setupAction(action)
                    else -> model.dispatch(action)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        model.visible(true)
        SetupRun.returned()
        refreshPermissions()
    }

    override fun onStop() {
        handler.removeCallbacks(recheck)
        if (!isChangingConfigurations) model.visible(false)
        super.onStop()
    }

    private fun refreshPermissions() {
        val tester = resources.getBoolean(R.bool.moth_observation_service_enabled)
        // Only the local tester build enables the service; elsewhere it is manifest-disabled while the
        // validated detector registry is empty. This reports Android's actual setting, not a measurement.
        val on = tester && observationServiceOn()
        val running = SetupRun.counterRunning
        val now = SystemClock.elapsedRealtime()
        if (on && !running) { if (SetupRun.notRunningSince == 0L) SetupRun.notRunningSince = now } else SetupRun.notRunningSince = 0L
        val waited = if (SetupRun.notRunningSince == 0L) 0L else now - SetupRun.notRunningSince
        val graceOver = !(on && !running) || waited >= SetupRun.START_GRACE_MS
        handler.removeCallbacks(recheck)
        if (!graceOver) handler.postDelayed(recheck, SetupRun.START_GRACE_MS - waited + 250)
        val notificationsApply = tester && Build.VERSION.SDK_INT >= 33
        model.updatePermissions(
            MothPermissionsUi(
                testerAvailable = tester,
                testerOn = on,
                running = running,
                graceOver = graceOver,
                restrictedLikely = tester && restrictedLikely(),
                notificationsApplies = notificationsApply,
                notificationsAllowed = !notificationsApply || notificationsAllowed(),
                notificationPromptBlocked = notificationDenials >= 2,
                batteryUnrestricted = !tester || batteryUnrestricted(),
                pausedForPayment = tester && !on && PaymentPause.isPaused(this),
                samsung = Build.MANUFACTURER.equals("samsung", ignoreCase = true),
                watchedInstalled = if (tester) SetupRun.watchedPackages.filter { packageManager.getLaunchIntentForPackage(it) != null } else emptyList(),
                setup = SetupRun.progress,
            ),
        )
    }

    /**
     * Android 13+ holds back accessibility for apps installed from a file or by another installer, until the person
     * allows it in App info. Android gives no way to read that setting, so this predicts it from the install source.
     * A wrong "no" is caught by the "Android said no" button on the Turn it on screen.
     */
    private fun restrictedLikely(): Boolean {
        if (Build.VERSION.SDK_INT < 33) return false
        return try {
            when (packageManager.getInstallSourceInfo(packageName).packageSource) {
                PackageInstaller.PACKAGE_SOURCE_DOWNLOADED_FILE, PackageInstaller.PACKAGE_SOURCE_LOCAL_FILE,
                PackageInstaller.PACKAGE_SOURCE_OTHER -> true
                else -> false
            }
        } catch (_: PackageManager.NameNotFoundException) { false }
    }

    private fun notificationsAllowed(): Boolean =
        checkSelfPermission(NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED &&
            getSystemService(NotificationManager::class.java).areNotificationsEnabled()

    private fun batteryUnrestricted(): Boolean = getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)

    /** Guided setup. Under 13 never reaches the counter steps, whatever the screen sent. */
    private fun setupAction(action: MothAction) {
        if (model.state.value.preferences.ageBand != AgeBand.AGE_13_PLUS) return
        when (action) {
            MothAction.AgreeCounterDisclosure -> SetupRun.update { it.copy(disclosureAgreed = true) }
            MothAction.TurnOnCounter -> openAccessibilityFromSetup()
            MothAction.OpenAppInfo -> openAppInfo()
            MothAction.SkipAllowOnce -> SetupRun.update { it.copy(appInfoHandled = true) }
            MothAction.ShowAllowOnce -> SetupRun.update {
                it.copy(restrictedSeen = true, appInfoHandled = false, accessReturns = maxOf(1, it.accessReturns))
            }
            MothAction.ContinueCounterOn -> SetupRun.update { it.copy(counterOnSeen = true) }
            MothAction.RequestNotifications ->
                if (notificationDenials >= 2) tryStart(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
                else notificationPermission.launch(NOTIFICATIONS)
            MothAction.SkipStatusBar -> SetupRun.update { it.copy(statusBarSkipped = true) }
            MothAction.RequestBatteryUnrestricted -> requestBatteryUnrestricted()
            MothAction.SkipBattery -> SetupRun.update { it.copy(batterySkipped = true) }
            is MothAction.OpenWatchedApp ->
                if (action.packageName in SetupRun.watchedPackages) packageManager.getLaunchIntentForPackage(action.packageName)?.let(::tryStart)
            else -> Unit
        }
        refreshPermissions()
    }

    /** Opens Android's accessibility settings; the user still switches the service on themselves. */
    private fun openAccessibilitySettings() {
        try { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        catch (_: ActivityNotFoundException) { refreshPermissions() }
    }

    /**
     * Setup's version: notes that the person left (so Moth can come back by itself once the service starts) and asks
     * Settings to scroll to Moth's row. The highlight extras are what AOSP Settings reads; a phone that ignores them
     * still shows the plain list. Android's own "service details" page is a hidden action and is not used: a phone
     * that cannot show it would give no error and no page.
     */
    private fun openAccessibilityFromSetup() {
        SetupRun.leftForAccessSettings()
        val ours = ComponentName(this, com.moth.app.measurement.MothObservationService::class.java).flattenToString()
        val highlighted = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .putExtra(SETTINGS_ARG_KEY, ours)
            .putExtra(SETTINGS_SHOW_ARGS, Bundle().apply { putString(SETTINGS_ARG_KEY, ours) })
        if (!tryStart(highlighted) && !tryStart(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))) refreshPermissions()
    }

    private fun openAppInfo() {
        SetupRun.leftForAppInfo()
        if (!tryStart(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))) {
            SetupRun.returned()
        }
    }

    /**
     * The owner chose to keep the counter from being put to sleep (docs/SETUP_JOURNEY.md, Battery): ask Android's
     * one-tap dialog, and fall back to its battery list. Play policy limits this permission; this build is not a
     * Play build.
     */
    @SuppressLint("BatteryLife")
    private fun requestBatteryUnrestricted() {
        val request = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))
        try { batteryRequest.launch(request) }
        catch (_: ActivityNotFoundException) { tryStart(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
        catch (_: SecurityException) { tryStart(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
    }

    private fun tryStart(intent: Intent): Boolean = try { startActivity(intent); true }
    catch (_: ActivityNotFoundException) { false }
    catch (_: SecurityException) { false }

    private fun observationServiceOn(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val ours = ComponentName(this, com.moth.app.measurement.MothObservationService::class.java)
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == ours }
    }

    private companion object {
        const val NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS"
        // The AOSP Settings keys that scroll to and highlight one preference.
        const val SETTINGS_ARG_KEY = ":settings:fragment_args_key"
        const val SETTINGS_SHOW_ARGS = ":settings:show_fragment_args"
    }
}
