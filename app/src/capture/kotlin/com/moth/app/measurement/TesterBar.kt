package com.moth.app.measurement

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.moth.app.MothApplication
import com.moth.app.R
import com.moth.app.overlay.CounterPill
import com.moth.app.overlay.crossedReelMilestone
import com.moth.app.overlay.pillLeft
import com.moth.app.overlay.pillTopLimit
import com.moth.app.overlay.pillTop
import com.moth.app.ui.OverlayEdge
import java.text.NumberFormat
import kotlin.math.abs

/** Floating pill for the local capture build: the Moth mark and the unverified tally. Tap for Reset or Hide. */
@SuppressLint("ClickableViewAccessibility", "RtlHardcoded")
internal class TesterBar(
    private val service: AccessibilityService,
    private val onReset: () -> Unit,
    private val onHide: () -> Unit,
) {
    private val manager = service.getSystemService(WindowManager::class.java)
    private val pill = CounterPill(service)
    private val controls = LinearLayout(service)
    private val detail = TextView(service)
    private val root = LinearLayout(service)
    private val params = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT).apply {
        gravity = Gravity.TOP or Gravity.LEFT
        setFitInsetsTypes(0)
        // The pill may sit beside or just below the camera cutout, not only under the status bar.
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
    }
    private var attached = false
    private var moved = false
    private var lastCount: Long? = null
    private var edge: OverlayEdge? = null

    init {
        root.orientation = LinearLayout.VERTICAL
        root.gravity = Gravity.CENTER_HORIZONTAL
        controls.orientation = LinearLayout.VERTICAL
        controls.visibility = View.GONE
        controls.setPadding(dp(12), dp(8), dp(12), dp(8))
        controls.background = GradientDrawable().apply {
            setColor(service.getColor(R.color.observation_bar_surface)); cornerRadius = dp(20).toFloat()
        }
        detail.textSize = 14f
        detail.setTextColor(service.getColor(R.color.observation_bar_on_surface))
        detail.maxWidth = dp(240)
        controls.addView(detail)
        controls.addView(Button(service).apply {
            text = service.getString(R.string.tester_reset); minHeight = dp(48)
            setOnClickListener { controls.visibility = View.GONE; lastCount = null; onReset(); pill.showValue("0", true) }
        })
        controls.addView(Button(service).apply {
            text = service.getString(R.string.tester_hide); minHeight = dp(48)
            setOnClickListener { onHide() }
        })
        pill.setOnClickListener { controls.visibility = if (controls.visibility == View.VISIBLE) View.GONE else View.VISIBLE }
        var downX = 0f; var downY = 0f; var originX = 0; var originY = 0; var dragging = false
        val slop = ViewConfiguration.get(service).scaledTouchSlop
        pill.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> { downX = event.rawX; downY = event.rawY; originX = params.x; originY = params.y; dragging = false; true }
                MotionEvent.ACTION_MOVE -> {
                    if (abs(event.rawX - downX) > slop || abs(event.rawY - downY) > slop) dragging = true
                    if (dragging) {
                        moved = true
                        params.x = originX + (event.rawX - downX).toInt(); params.y = originY + (event.rawY - downY).toInt()
                        place(force = true)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> { if (!dragging) view.performClick(); true }
                MotionEvent.ACTION_CANCEL -> { dragging = false; true }
                else -> false
            }
        }
        root.addView(pill)
        root.addView(controls, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) })
        root.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> place() }
    }

    val isShowing: Boolean get() = attached

    /** [count] is the total over every watched app; [breakdown] lists each app's own count. */
    fun show(count: Long, breakdown: String) {
        val options = try { (service.application as? MothApplication)?.model?.overlayOptions() } catch (_: RuntimeException) { null }
        val reduced = options?.reducedMotion ?: false
        pill.showValue(NumberFormat.getIntegerInstance().format(count), reduced)
        pill.contentDescription = service.getString(R.string.tester_pill_description, count)
        detail.text = breakdown
        if (crossedReelMilestone(lastCount, count)) pill.emphasize(reduced)
        lastCount = count
        if (!attached) {
            try { manager.addView(root, params); attached = true }
            catch (e: RuntimeException) { Log.w("MothCalibration", "floating pill could not be added: ${e.javaClass.simpleName}: ${e.message}"); return }
        }
        edge = options?.edge
        place()
    }

    fun hide() {
        if (!attached) return
        attached = false
        controls.visibility = View.GONE
        try { manager.removeViewImmediate(root) } catch (_: RuntimeException) { /* Already detached. */ }
    }

    private fun place(force: Boolean = false) {
        if (!attached) return
        val metrics = manager.currentWindowMetrics
        val safe = metrics.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        val cutout = metrics.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.displayCutout())
        val left = safe.left + dp(8)
        val right = metrics.bounds.width() - safe.right - dp(8)
        // The pill may be dragged up to just below the camera cutout, over the status bar area if needed.
        val top = pillTopLimit(cutout.top, dp(4))
        val x = (if (moved) params.x else (edge ?: OverlayEdge.CENTER).pillLeft(left, right, root.width))
            .coerceIn(left, (right - root.width).coerceAtLeast(left))
        val pillHeight = pill.height.takeIf { it > 0 } ?: dp(48)
        val y = (if (moved) params.y else pillTop(metrics.bounds.height(), safe.top, safe.bottom, pillHeight))
            .coerceIn(top, (metrics.bounds.height() - safe.bottom - root.height - dp(8)).coerceAtLeast(top))
        if (!force && params.x == x && params.y == y) return
        params.x = x; params.y = y
        try { manager.updateViewLayout(root, params) } catch (_: RuntimeException) { /* Detached. */ }
    }

    private fun dp(value: Int): Int = (value * service.resources.displayMetrics.density).toInt()
}
