package com.moth.app

import android.app.AppOpsManager
import android.app.KeyguardManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.moth.app.overlay.FloatingBarWindow
import com.moth.app.ui.AgeBand
import com.moth.app.ui.MothAction
import com.moth.app.ui.MothApp
import com.moth.app.ui.MothPermissionsUi
import com.moth.app.ui.PermissionKind
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var model: MothViewModel
    private var bar: FloatingBarWindow? = null
    private val createExport = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null && ::model.isInitialized) model.exportTo(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        model = (application as MothApplication).model
        bar = FloatingBarWindow.preview(this) { model.dispatch(MothAction.HideOverlayPreview) }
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
                    MothAction.ExportData -> if (!state.isLoading && !state.settingsRecoveryRequired &&
                        !state.historyUnavailable && state.preferences.ageBand != AgeBand.UNDER_13) {
                        createExport.launch("moth-history.json")
                    } else model.dispatch(action)
                    MothAction.RefreshPermissions -> refreshPermissions()
                    MothAction.OpenAccessibilitySettings -> openAccessibilitySettings()
                    is MothAction.OpenPermissionSettings ->
                        if (action.kind == PermissionKind.ACCESSIBILITY && state.permissions.testerAvailable) openAccessibilitySettings()
                        else model.dispatch(action)
                    else -> model.dispatch(action)
                }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.state.collect { state ->
                    if (state.overlayPreviewShowing && state.preferences.ageBand != AgeBand.UNDER_13) bar?.showPreview(state)
                    else bar?.hide()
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
        bar?.hide()
        model.dispatch(MothAction.HideOverlayPreview)
        // Locking the phone is not leaving the focus session. Only switching away pauses the timer.
        if (!isChangingConfigurations) model.visible(false, screenOff = screenIsOffOrLocked())
        super.onStop()
    }

    private fun screenIsOffOrLocked(): Boolean =
        !getSystemService(PowerManager::class.java).isInteractive ||
            getSystemService(KeyguardManager::class.java).isKeyguardLocked

    override fun onDestroy() { bar?.hide(); bar = null; super.onDestroy() }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus && ::model.isInitialized) {
            bar?.hide()
            model.dispatch(MothAction.HideOverlayPreview)
        }
    }

    private fun refreshPermissions() {
        val ops = getSystemService(AppOpsManager::class.java)
        val usage = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName) == AppOpsManager.MODE_ALLOWED
        val tester = resources.getBoolean(R.bool.moth_observation_service_enabled)
        model.updatePermissions(MothPermissionsUi(
            // Only the local tester build enables the service; elsewhere it is manifest-disabled while the
            // validated detector registry is empty. This reports Android's actual setting, not a measurement.
            accessibilityConnected = tester && observationServiceOn(),
            usageAccess = usage,
            overlayGranted = Settings.canDrawOverlays(this),
            testerAvailable = tester,
            testerOn = observationServiceOn(),
        ))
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
}

