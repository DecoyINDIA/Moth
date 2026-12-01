package com.moth.app.measurement

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.moth.app.R
import java.text.NumberFormat
import java.time.Duration
import java.time.Instant
import kotlin.math.abs

/** External window accepts only a typed eligible measurement; it never reads another app's UI. */
internal class ExternalMeasuredBar(
    private val service: AccessibilityService,
    private val pause: () -> Unit,
    private val resume: () -> Unit,
    private val stop: () -> Unit,
    private val open: () -> Unit,
    private val unsafeContext: () -> Unit,
) {
    private val manager = service.getSystemService(WindowManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var panel: LinearLayout? = null
    private var summary: TextView? = null
    private var pauseButton: Button? = null
    private var params: WindowManager.LayoutParams? = null
    private var latest: MeasuredOverlayState? = null
    private var lastDockRight: Boolean? = null
    private val expire = Runnable { hide(); unsafeContext() }

    fun show(state: MeasuredOverlayState, options: ObservationOverlayOptions) {
        val remaining = Duration.between(Instant.now(), state.validUntil).toMillis()
        if (remaining <= 0 || (!options.showTime && (!options.showCount || state.exposures == null))) { hide(); return }
        latest = state
        if (panel == null) create()
        if (panel == null) return
        val format = NumberFormat.getIntegerInstance(service.resources.configuration.locales[0])
        val text = if (state.paused) service.getString(R.string.observation_bar_paused) else listOfNotNull(
            state.exposures?.takeIf { options.showCount }?.let {
                service.resources.getQuantityString(R.plurals.observation_bar_exposures, it.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(), format.format(it))
            },
            if (options.showTime) service.getString(R.string.observation_bar_time, format.format(state.durationMs / 60_000)) else null,
        ).joinToString(" · ")
        summary?.text = text
        summary?.contentDescription = service.getString(R.string.observation_bar_label) + ". " + text + ". " +
            service.getString(R.string.observation_bar_controls)
        pauseButton?.text = service.getString(if (state.paused) R.string.observation_bar_resume else R.string.observation_bar_pause)
        if (lastDockRight != options.dockRight) {
            lastDockRight = options.dockRight
            panel?.post {
                if (lastDockRight != options.dockRight) return@post
                val root = panel ?: return@post
                params?.x = if (options.dockRight) manager.currentWindowMetrics.bounds.width() - root.width - dp(12) else dp(12)
                clamp()
            }
        }
        handler.removeCallbacks(expire)
        // A one-shot lease prevents stale display even when observation heartbeats have stopped.
        handler.postDelayed(expire, remaining.coerceAtMost(5_000))
    }

    private fun create() {
        val root = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(6), dp(12), dp(6))
            background = GradientDrawable().apply {
                setColor(service.getColor(R.color.observation_bar_surface))
                cornerRadius = dp(20).toFloat()
            }
            filterTouchesWhenObscured = true
        }
        val title = TextView(service).apply {
            text = service.getString(R.string.observation_bar_label)
            textSize = 12f
            setTextColor(service.getColor(R.color.observation_bar_label_color))
        }
        val handle = TextView(service).apply {
            textSize = 16f
            setTextColor(service.getColor(R.color.observation_bar_on_surface))
            minHeight = dp(48)
            minWidth = dp(160)
            maxWidth = dp(280)
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            isFocusable = true
        }
        val controls = LinearLayout(service).apply { orientation = LinearLayout.VERTICAL; visibility = View.GONE }
        pauseButton = Button(service).apply {
            minHeight = dp(48)
            setOnClickListener { if (latest?.paused == true) resume() else pause() }
        }
        controls.addView(pauseButton)
        controls.addView(Button(service).apply {
            text = service.getString(R.string.observation_bar_hide); minHeight = dp(48)
            setOnClickListener { hide(); stop() }
        })
        controls.addView(Button(service).apply {
            text = service.getString(R.string.observation_bar_open); minHeight = dp(48)
            setOnClickListener { hide(); open() }
        })
        handle.setOnClickListener {
            controls.visibility = if (controls.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            root.post { clamp() }
        }
        installMoveActions(handle)
        var downX = 0f; var downY = 0f; var originX = 0; var originY = 0; var dragging = false
        val slop = ViewConfiguration.get(service).scaledTouchSlop
        handle.setOnTouchListener { view, event ->
            val p = params ?: return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX; downY = event.rawY; originX = p.x; originY = p.y; dragging = false; true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (abs(event.rawX - downX) > slop || abs(event.rawY - downY) > slop) dragging = true
                    if (dragging) { p.x = originX + (event.rawX - downX).toInt(); p.y = originY + (event.rawY - downY).toInt(); clamp() }
                    true
                }
                MotionEvent.ACTION_UP -> { if (!dragging) view.performClick(); true }
                MotionEvent.ACTION_CANCEL -> { dragging = false; true }
                else -> false
            }
        }
        root.addView(title); root.addView(handle); root.addView(controls)
        root.setOnApplyWindowInsetsListener { _, insets ->
            if (insets.isVisible(WindowInsets.Type.ime())) { hide(); unsafeContext() }
            else root.post { clamp() }
            insets
        }
        panel = root; summary = handle
        params = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.LEFT; x = dp(12); y = dp(120) }
        try { manager.addView(root, params); root.post { clamp() } }
        catch (_: RuntimeException) { hide(); unsafeContext() }
    }

    private fun installMoveActions(handle: View) {
        val labels = mapOf(R.id.observation_move_left to R.string.observation_move_left_label,
            R.id.observation_move_right to R.string.observation_move_right_label,
            R.id.observation_move_up to R.string.observation_move_up_label,
            R.id.observation_move_down to R.string.observation_move_down_label)
        handle.accessibilityDelegate = object : View.AccessibilityDelegate() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfo) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                labels.forEach { (id, label) -> info.addAction(AccessibilityNodeInfo.AccessibilityAction(id, service.getString(label))) }
            }
            override fun performAccessibilityAction(host: View, action: Int, args: Bundle?): Boolean {
                val p = params ?: return false
                when (action) {
                    R.id.observation_move_left -> p.x -= dp(48)
                    R.id.observation_move_right -> p.x += dp(48)
                    R.id.observation_move_up -> p.y -= dp(48)
                    R.id.observation_move_down -> p.y += dp(48)
                    else -> return super.performAccessibilityAction(host, action, args)
                }
                clamp(); return true
            }
        }
    }

    private fun clamp() {
        val root = panel ?: return
        val p = params ?: return
        val metrics = manager.currentWindowMetrics
        val safe = metrics.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        val availableWidth = metrics.bounds.width() - safe.left - safe.right - dp(16)
        val availableHeight = metrics.bounds.height() - safe.top - safe.bottom - dp(16)
        if (availableWidth < dp(160) || availableHeight < dp(72) || root.height > availableHeight) {
            hide(); unsafeContext(); return
        }
        p.width = if (root.measuredWidth > availableWidth) availableWidth else WindowManager.LayoutParams.WRAP_CONTENT
        p.x = p.x.coerceIn(safe.left + dp(8), (metrics.bounds.width() - safe.right - root.width - dp(8)).coerceAtLeast(safe.left + dp(8)))
        p.y = p.y.coerceIn(safe.top + dp(8), (metrics.bounds.height() - safe.bottom - root.height - dp(8)).coerceAtLeast(safe.top + dp(8)))
        try { manager.updateViewLayout(root, p) } catch (_: RuntimeException) { hide(); unsafeContext() }
    }

    fun hide() {
        handler.removeCallbacks(expire)
        val old = panel
        panel = null; summary = null; pauseButton = null; params = null; latest = null; lastDockRight = null
        if (old != null) try { manager.removeViewImmediate(old) } catch (_: RuntimeException) { /* Already detached. */ }
    }

    private fun dp(value: Int): Int = (value * service.resources.displayMetrics.density).toInt()
}
