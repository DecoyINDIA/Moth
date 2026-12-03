package com.moth.app.overlay

import android.annotation.SuppressLint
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
import androidx.core.view.isVisible
import com.moth.app.R
import com.moth.app.ui.LabStatus
import com.moth.app.ui.MothUiState
import com.moth.app.ui.OverlayEdge
import java.text.NumberFormat
import kotlin.math.abs

/**
 * The synthetic example is a small window inside Moth's own Activity only.
 * It requires no overlay permission and cannot appear over another application.
 * The external service route remains disabled until its separate device gates pass.
 */
class FloatingBarWindow private constructor(private val activity: Activity, private val dismissed: () -> Unit) {
    private val manager = activity.getSystemService(WindowManager::class.java)
    private var panel: LinearLayout? = null
    private var summary: CounterPill? = null
    private var detail: TextView? = null
    private var milestoneButton: Button? = null
    private var params: WindowManager.LayoutParams? = null
    private var paused = false
    private var sampleCount = 42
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
        if (lastEdge != state.preferences.overlayEdge) moved = false
        lastEdge = state.preferences.overlayEdge
        clampPosition()
    }

    // ClickableViewAccessibility: ACTION_UP calls view.performClick() when not dragging.
    // RtlHardcoded: p.x is computed from the absolute left edge in dock()/clampPosition(), so START would mirror RTL.
    @SuppressLint("ClickableViewAccessibility", "RtlHardcoded")
    private fun create(state: MothUiState) {
        val token = activity.window.decorView.windowToken ?: return
        val column = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            elevation = dp(3).toFloat()
        }
        val label = TextView(activity).apply {
            text = activity.getString(R.string.overlay_sample_badge)
            setPadding(dp(8), dp(2), dp(8), dp(2))
            setTextColor(activity.getColor(R.color.spruce_foreground))
            textSize = 12f
            background = panelBackground(12)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val value = CounterPill(activity)
        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = panelBackground(20)
            visibility = View.GONE
        }
        detail = TextView(activity).apply {
            setTextColor(activity.getColor(R.color.spruce_foreground))
            textSize = 14f
            maxWidth = dp(240)
        }.also(row::addView)
        milestoneButton = Button(activity).apply {
            minHeight = dp(48)
            setOnClickListener {
                val current = latest ?: return@setOnClickListener
                val before = sampleCount
                sampleCount = when (before) { 42 -> 50; 50 -> 100; else -> 42 }
                row.visibility = View.GONE
                render(current)
                if (crossedReelMilestone(before.toLong(), sampleCount.toLong())) {
                    value.emphasize(current.preferences.reducedMotion)
                }
            }
        }.also(row::addView)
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
            row.isVisible = !row.isVisible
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
                        clampPosition(force = true)
                    }; true
                }
                MotionEvent.ACTION_UP -> { if (!dragging) view.performClick(); true }
                MotionEvent.ACTION_CANCEL -> { dragging = false; true }
                else -> false
            }
        }
        column.addView(value, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        column.addView(label, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(3) })
        column.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) })
        column.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> clampPosition() }
        panel = column; summary = value
        params = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_PANEL,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT).apply {
            this.token = token
            gravity = Gravity.TOP or Gravity.LEFT
            setFitInsetsTypes(0)
        }
        lastEdge = state.preferences.overlayEdge
        try {
            manager.addView(column, params)
            activity.window.decorView.viewTreeObserver.addOnGlobalLayoutListener(layoutListener)
        } catch (_: RuntimeException) { hide(); dismissed() }
    }

    private fun render(state: MothUiState) {
        val p = state.preferences
        val parts = mutableListOf<String>()
        val number = NumberFormat.getIntegerInstance(activity.resources.configuration.locales[0])
        val count = number.format(sampleCount).takeIf { p.showOverlayCount }
        val countLabel = count?.let { activity.getString(R.string.overlay_fixture_reels, it) }
        if (countLabel != null) parts += countLabel
        val comparison = state.comparison
        val hasLiveFixture = comparison.labStatus == LabStatus.READY && comparison.labCutoffMinutes != null
        val time = if (p.showOverlayTime) activity.getString(R.string.overlay_fixture_time,
            if (hasLiveFixture) comparison.labCutoffMinutes else 18) else null
        if (time != null) parts += time
        val city = if (p.showOverlayComparison) {
            val c = state.comparison
            if (c.labStatus == LabStatus.READY && c.labBandLower != null && c.labBandUpper != null) {
                activity.getString(R.string.city_band, c.labBandLower, c.labBandUpper)
            } else activity.getString(R.string.overlay_fixture_city)
        } else null
        if (city != null) parts += city
        val pausedLabel = activity.getString(R.string.overlay_paused)
        val compact = if (paused) pausedLabel else count ?: time ?: activity.getString(R.string.overlay_city_short)
        summary?.let { pill ->
            if (paused || count == null) pill.clearEmphasis()
            pill.showValue(compact, p.reducedMotion)
            pill.contentDescription = listOf(activity.getString(R.string.overlay_synthetic_title),
                if (paused) pausedLabel else countLabel ?: time ?: city.orEmpty(),
                activity.getString(R.string.overlay_drag_handle)).joinToString(". ")
        }
        detail?.text = if (paused) pausedLabel else parts.joinToString("\n")
        milestoneButton?.apply {
            visibility = if (p.showOverlayCount && !paused) View.VISIBLE else View.GONE
            text = when (sampleCount) {
                42 -> activity.getString(R.string.overlay_try_milestone, number.format(50))
                50 -> activity.getString(R.string.overlay_try_milestone, number.format(100))
                else -> activity.getString(R.string.overlay_reset_sample)
            }
        }
        if (parts.isEmpty()) { hide(); dismissed() }
    }

    private fun panelBackground(radius: Int) = GradientDrawable().apply {
        setColor(activity.getColor(R.color.moth_brand_spruce))
        cornerRadius = dp(radius).toFloat()
    }

    private fun clampPosition(force: Boolean = false) {
        val window = panel ?: return
        val p = params ?: return
        val metrics = manager.currentWindowMetrics
        val safe = metrics.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        val width = metrics.bounds.width()
        val height = metrics.bounds.height()
        val left = safe.left + dp(8)
        val right = width - safe.right - dp(8)
        val top = safe.top + dp(8)
        val nextWidth = if (window.measuredWidth > right - left) (right - left).coerceAtLeast(dp(48)) else p.width
        val nextX = (if (moved) p.x else lastEdge?.pillLeft(left, right, window.width) ?: left)
            .coerceIn(left, (right - window.width).coerceAtLeast(left))
        // The pill, not the whole panel, is centred, so opening the controls does not move it.
        val pillHeight = summary?.height?.takeIf { it > 0 } ?: dp(48)
        val nextY = (if (moved) p.y else pillTop(height, safe.top, safe.bottom, pillHeight))
            .coerceIn(top, (height - safe.bottom - window.height - dp(8)).coerceAtLeast(top))
        if (!force && p.x == nextX && p.y == nextY && p.width == nextWidth) return
        p.x = nextX
        p.y = nextY
        p.width = nextWidth
        try { manager.updateViewLayout(window, p) } catch (_: RuntimeException) { hide(); dismissed() }
    }

    fun hide() {
        val old = panel
        panel = null; summary = null; detail = null; milestoneButton = null; params = null
        paused = false; moved = false; lastEdge = null; latest = null; sampleCount = 42
        val observer = activity.window.decorView.viewTreeObserver
        if (observer.isAlive) observer.removeOnGlobalLayoutListener(layoutListener)
        if (old != null) try { manager.removeViewImmediate(old) } catch (_: RuntimeException) { /* Already detached. */ }
    }

    private fun dp(value: Int): Int = (value * activity.resources.displayMetrics.density).toInt()
    companion object { fun preview(activity: Activity, dismissed: () -> Unit) = FloatingBarWindow(activity, dismissed) }
}
