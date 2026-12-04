package com.moth.app

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moth.app.ui.AgeBand
import com.moth.app.ui.MothAction
import com.moth.app.ui.MothApp
import com.moth.app.ui.MothPermissionsUi
import com.moth.app.ui.PermissionKind

class MainActivity : ComponentActivity() {
    private lateinit var model: MothViewModel
    private var askedForNotifications = false
    // The result needs no handling: without the permission the tester simply posts no status bar number.
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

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
                    else -> model.dispatch(action)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        model.visible(true)
        refreshPermissions()
    }

    override fun onStop() {
        if (!isChangingConfigurations) model.visible(false)
        super.onStop()
    }

    private fun refreshPermissions() {
        val tester = resources.getBoolean(R.bool.moth_observation_service_enabled)
        // Only the local tester build enables the service; elsewhere it is manifest-disabled while the
        // validated detector registry is empty. This reports Android's actual setting, not a measurement.
        model.updatePermissions(MothPermissionsUi(testerAvailable = tester, testerOn = tester && observationServiceOn()))
        askForNotifications(tester && observationServiceOn() && model.state.value.preferences.ageBand == AgeBand.AGE_13_PLUS)
    }

    /**
     * The local tester shows its total in the status bar. Android 13 and later ask the person, at most once per
     * launch, and only once 13 or older is confirmed and the counter is switched on.
     */
    private fun askForNotifications(ready: Boolean) {
        if (!ready || askedForNotifications || Build.VERSION.SDK_INT < 33) return
        askedForNotifications = true
        if (checkSelfPermission(NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) notificationPermission.launch(NOTIFICATIONS)
    }

    /** Opens Android's accessibility settings; the user still switches the service on themselves. */
    private fun openAccessibilitySettings() {
        try { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        catch (_: ActivityNotFoundException) { refreshPermissions() }
    }

    private fun observationServiceOn(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val ours = ComponentName(this, com.moth.app.measurement.MothObservationService::class.java)
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == ours }
    }

    private companion object {
        const val NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS"
    }
}
