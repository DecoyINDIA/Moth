package com.moth.app.measurement

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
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
import androidx.core.view.isVisible
import com.moth.app.R
import com.moth.app.overlay.CounterPill
import com.moth.app.overlay.crossedMilestone
import com.moth.app.overlay.milestoneIndexAt
import com.moth.app.overlay.pillLeft
import com.moth.app.overlay.playedMilestoneTier
import com.moth.app.overlay.pillTop
import com.moth.app.ui.OverlayEdge
import com.moth.core.FeedId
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
    private var summary: CounterPill? = null
    private var detail: TextView? = null
    private var pauseButton: Button? = null
    private var params: WindowManager.LayoutParams? = null
    private var latest: MeasuredOverlayState? = null
    private var edge: OverlayEdge? = null
    private var moved = false
    private var lastReelCount: Long? = null
    private val expire = Runnable { hide(); unsafeContext() }

    fun show(state: MeasuredOverlayState, options: ObservationOverlayOptions) {
        val remaining = Duration.between(Instant.now(), state.validUntil).toMillis()
        if (remaining <= 0 || (!options.showTime && (!options.showCount || state.exposures == null))) { hide(); return }
        latest = state
        if (panel == null) create()
        if (panel == null) return
        val format = NumberFormat.getIntegerInstance(service.resources.configuration.locales[0])
        val count = state.exposures?.takeIf { options.showCount }
        val countLabel = count?.let {
            service.resources.getQuantityString(R.plurals.observation_bar_exposures, it.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(), format.format(it))
        }
        val time = if (options.showTime) service.getString(R.string.observation_bar_time, format.format(state.durationMs / 60_000)) else null
        val paused = service.getString(R.string.observation_bar_paused)
        val compact = if (state.paused) paused else count?.let(format::format) ?: time.orEmpty()
        val reelCount = count?.takeIf { state.feed == FeedId.INSTAGRAM_REELS }
        summary?.let { pill ->
            if (state.paused || reelCount == null) pill.clearEmphasis()
            pill.showValue(compact)
            pill.setMilestone(reelCount?.let(::milestoneIndexAt) ?: -1)
            val crossed = if (reelCount != null && !state.paused) crossedMilestone(lastReelCount, reelCount) else null
            // The pill's own part only; this window has no effect layer or haptics while its gates stay closed.
            if (crossed != null) pill.celebrate(playedMilestoneTier(crossed), options.reducedMotion)
            pill.contentDescription = listOf(service.getString(R.string.observation_bar_label),
                if (state.paused) paused else countLabel ?: time.orEmpty(),
                service.getString(R.string.observation_bar_controls)).joinToString(". ")
        }
        lastReelCount = reelCount
        detail?.text = listOfNotNull(countLabel, time).joinToString("\n")
        pauseButton?.text = service.getString(if (state.paused) R.string.observation_bar_resume else R.string.observation_bar_pause)
        if (edge != options.edge) {
            moved = false
            edge = options.edge
            clamp()
        }
        if (panel == null) return
        handler.removeCallbacks(expire)
        // A one-shot lease prevents stale display even when observation heartbeats have stopped.
        handler.postDelayed(expire, remaining.coerceAtMost(5_000))
    }

    // ClickableViewAccessibility: ACTION_UP calls view.performClick() when not dragging.
    // RtlHardcoded: p.x is computed from the absolute left edge in clamp(), so START would mirror RTL.
    @SuppressLint("ClickableViewAccessibility", "RtlHardcoded")
    private fun create() {
        val root = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            filterTouchesWhenObscured = true
        }
        val handle = CounterPill(service).apply { filterTouchesWhenObscured = true }
        val controls = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = GradientDrawable().apply {
                setColor(service.getColor(R.color.observation_bar_surface))
                cornerRadius = dp(20).toFloat()
            }
            filterTouchesWhenObscured = true
        }
        detail = TextView(service).apply {
            textSize = 14f
            setTextColor(service.getColor(R.color.observation_bar_on_surface))
            maxWidth = dp(240)
        }.also(controls::addView)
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
            controls.isVisible = !controls.isVisible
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
                    if (dragging) { moved = true; p.x = originX + (event.rawX - downX).toInt(); p.y = originY + (event.rawY - downY).toInt(); clamp(force = true) }
                    true
                }
                MotionEvent.ACTION_UP -> { if (!dragging) view.performClick(); true }
                MotionEvent.ACTION_CANCEL -> { dragging = false; true }
                else -> false
            }
        }
        root.addView(handle, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        root.addView(controls, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) })
        root.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> clamp() }
        root.setOnApplyWindowInsetsListener { _, insets ->
            if (insets.isVisible(WindowInsets.Type.ime())) { hide(); unsafeContext() }
            else root.post { clamp() }
            insets
        }
        panel = root; summary = handle
        params = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or Gravity.LEFT
            setFitInsetsTypes(0)
        }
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
                moved = true
                clamp(force = true)
                return true
            }
        }
    }

    private fun clamp(force: Boolean = false) {
        val root = panel ?: return
        val p = params ?: return
        val metrics = manager.currentWindowMetrics
        val safe = metrics.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        val availableWidth = metrics.bounds.width() - safe.left - safe.right - dp(16)
        val availableHeight = metrics.bounds.height() - safe.top - safe.bottom - dp(16)
        if (availableWidth < dp(88) || availableHeight < dp(48) || root.height > availableHeight) {
            hide(); unsafeContext(); return
        }
        val left = safe.left + dp(8)
        val right = metrics.bounds.width() - safe.right - dp(8)
        val top = safe.top + dp(8)
        val nextWidth = if (root.measuredWidth > availableWidth) availableWidth else p.width
        val nextX = (if (moved) p.x else edge?.pillLeft(left, right, root.width) ?: left)
            .coerceIn(left, (right - root.width).coerceAtLeast(left))
        val pillHeight = summary?.height?.takeIf { it > 0 } ?: dp(48)
        val nextY = (if (moved) p.y else pillTop(metrics.bounds.height(), safe.top, safe.bottom, pillHeight))
            .coerceIn(top, (metrics.bounds.height() - safe.bottom - root.height - dp(8)).coerceAtLeast(top))
        if (!force && p.x == nextX && p.y == nextY && p.width == nextWidth) return
        p.width = nextWidth
        p.x = nextX
        p.y = nextY
        try { manager.updateViewLayout(root, p) } catch (_: RuntimeException) { hide(); unsafeContext() }
    }

    fun hide() {
        handler.removeCallbacks(expire)
        val old = panel
        panel = null; summary = null; detail = null; pauseButton = null; params = null
        latest = null; edge = null; moved = false; lastReelCount = null
        if (old != null) try { manager.removeViewImmediate(old) } catch (_: RuntimeException) { /* Already detached. */ }
    }

    private fun dp(value: Int): Int = (value * service.resources.displayMetrics.density).toInt()
}
