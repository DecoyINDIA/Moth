package com.moth.app.overlay

import android.app.Activity
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewTreeObserver
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.moth.app.R
import com.moth.app.ui.LabStatus
import com.moth.app.ui.MothUiState
import com.moth.app.ui.OverlayEdge
import kotlin.math.abs

/**
 * The synthetic example is a small window inside Moth's own Activity only.
 * It requires no overlay permission and cannot appear over another application.
 * The external service route remains disabled until its separate device gates pass.
 */
class FloatingBarWindow private constructor(private val activity: Activity, private val dismissed: () -> Unit) {
    private val manager = activity.getSystemService(WindowManager::class.java)
    private var panel: LinearLayout? = null
    private var summary: TextView? = null
    private var controls: LinearLayout? = null
    private var params: WindowManager.LayoutParams? = null
    private var paused = false
    private var latest: MothUiState? = null
    private var lastEdge: OverlayEdge? = null
    private var moved = false
    private val layoutListener = ViewTreeObserver.OnGlobalLayoutListener {
        if (activity.window.decorView.rootWindowInsets?.isVisible(WindowInsets.Type.ime()) == true) {
            hide(); dismissed()
        } else clampPosition()
    }

    fun showPreview(state: MothUiState) {
        latest = state
        if (activity.isFinishing || activity.isDestroyed) return
        if (panel == null) create(state)
        render(state)
        if (lastEdge != state.preferences.overlayEdge) {
            moved = false; lastEdge = state.preferences.overlayEdge; dock(state.preferences.overlayEdge)
        }
        clampPosition()
    }

    private fun create(state: MothUiState) {
        val token = activity.window.decorView.windowToken ?: return
        val column = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = GradientDrawable().apply { setColor(activity.getColor(R.color.midnight_spruce)); cornerRadius = dp(22).toFloat() }
            elevation = dp(3).toFloat()
        }
        val label = TextView(activity).apply {
            text = activity.getString(R.string.overlay_synthetic_title)
            setTextColor(activity.getColor(R.color.canary_volt)); textSize = 12f
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
        }
        val value = TextView(activity).apply {
            setTextColor(activity.getColor(R.color.spruce_foreground)); textSize = 16f
            minHeight = dp(48)
            gravity = Gravity.CENTER_VERTICAL
            maxWidth = dp(280)
            isClickable = true; isFocusable = true
            contentDescription = activity.getString(R.string.overlay_drag_handle)
        }
        val row = LinearLayout(activity).apply {
            orientation = if (resources.configuration.fontScale > 1.3f) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
            visibility = View.GONE
        }
        row.addView(Button(activity).apply {
            text = activity.getString(R.string.overlay_pause_action)
            minHeight = dp(48)
            setOnClickListener {
                paused = !paused
                text = activity.getString(if (paused) R.string.overlay_resume_action else R.string.overlay_pause_action)
                latest?.let(::render)
            }
        })
        row.addView(Button(activity).apply {
            text = activity.getString(R.string.overlay_close_action)
            minHeight = dp(48)
            setOnClickListener { hide(); dismissed() }
        })
        value.setOnClickListener {
            row.visibility = if (row.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            column.post { clampPosition() }
        }
        var downX = 0f; var downY = 0f; var originX = 0; var originY = 0; var dragging = false
        val slop = ViewConfiguration.get(activity).scaledTouchSlop
        value.setOnTouchListener { view, event ->
            val p = params ?: return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX; downY = event.rawY; originX = p.x; originY = p.y; dragging = false; true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (abs(event.rawX - downX) > slop || abs(event.rawY - downY) > slop) dragging = true
                    if (dragging) {
                        moved = true; p.x = originX + (event.rawX - downX).toInt(); p.y = originY + (event.rawY - downY).toInt()
                        clampPosition()
                    }; true
                }
                MotionEvent.ACTION_UP -> { if (!dragging) view.performClick(); true }
                MotionEvent.ACTION_CANCEL -> { dragging = false; true }
                else -> false
            }
        }
        column.addView(label); column.addView(value); column.addView(row)
        panel = column; summary = value; controls = row
        params = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_PANEL,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT).apply {
            this.token = token
            gravity = Gravity.TOP or Gravity.LEFT
            y = dp(120)
        }
        try {
            manager.addView(column, params)
            activity.window.decorView.viewTreeObserver.addOnGlobalLayoutListener(layoutListener)
            lastEdge = state.preferences.overlayEdge
            column.post { dock(state.preferences.overlayEdge) }
        } catch (_: RuntimeException) { hide(); dismissed() }
    }

    private fun render(state: MothUiState) {
        val p = state.preferences
        val parts = mutableListOf<String>()
        if (p.showOverlayCount) parts += activity.getString(R.string.overlay_fixture_exposures)
        val comparison = state.comparison
        val hasLiveFixture = comparison.labStatus == LabStatus.READY && comparison.labCutoffMinutes != null
        if (p.showOverlayTime) parts += activity.getString(R.string.overlay_fixture_time,
            if (hasLiveFixture) comparison.labCutoffMinutes else 18)
        if (p.showOverlayComparison) {
            val c = state.comparison
            if (c.labStatus == LabStatus.READY && c.labBandLower != null && c.labBandUpper != null) {
                parts += activity.getString(R.string.city_band, c.labBandLower, c.labBandUpper)
            } else parts += activity.getString(R.string.overlay_fixture_city)
        }
        summary?.text = if (paused) activity.getString(R.string.overlay_paused) else parts.joinToString(" · ")
        summary?.contentDescription = activity.getString(R.string.overlay_synthetic_title) + ". " + summary?.text + ". " + activity.getString(R.string.overlay_drag_handle)
        if (parts.isEmpty()) { hide(); dismissed() }
    }

    private fun dock(edge: OverlayEdge) {
        val p = params ?: return
        if (!moved) p.x = if (edge == OverlayEdge.LEFT) dp(12) else manager.currentWindowMetrics.bounds.width() - (panel?.width ?: dp(280)) - dp(12)
        clampPosition()
    }

    private fun clampPosition() {
        val window = panel ?: return
        val p = params ?: return
        val metrics = manager.currentWindowMetrics
        val safe = metrics.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        val width = metrics.bounds.width()
        val height = metrics.bounds.height()
        val maximumWidth = (width - safe.left - safe.right - dp(16)).coerceAtLeast(dp(48))
        if (window.measuredWidth > maximumWidth) p.width = maximumWidth
        p.x = p.x.coerceIn(safe.left + dp(8), (width - safe.right - window.width - dp(8)).coerceAtLeast(safe.left + dp(8)))
        p.y = p.y.coerceIn(safe.top + dp(8), (height - safe.bottom - window.height - dp(8)).coerceAtLeast(safe.top + dp(8)))
        try { manager.updateViewLayout(window, p) } catch (_: RuntimeException) { hide(); dismissed() }
    }

    fun hide() {
        val old = panel
        panel = null; summary = null; controls = null; params = null; paused = false; moved = false; lastEdge = null
        val observer = activity.window.decorView.viewTreeObserver
        if (observer.isAlive) observer.removeOnGlobalLayoutListener(layoutListener)
        if (old != null) try { manager.removeViewImmediate(old) } catch (_: RuntimeException) { /* Already detached. */ }
    }

    private fun dp(value: Int): Int = (value * activity.resources.displayMetrics.density).toInt()
    companion object { fun preview(activity: Activity, dismissed: () -> Unit) = FloatingBarWindow(activity, dismissed) }
}
