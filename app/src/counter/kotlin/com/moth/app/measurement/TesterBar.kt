package com.moth.app.measurement

import android.accessibilityservice.AccessibilityService
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.moth.app.MothApplication
import com.moth.app.R
import com.moth.app.overlay.CounterPill
import com.moth.app.overlay.MilestoneEffectLayer
import com.moth.app.overlay.MilestoneHaptics
import com.moth.app.overlay.centredLeft
import com.moth.app.overlay.crossedMilestone
import com.moth.app.overlay.dockedPlacement
import com.moth.app.overlay.milestoneAt
import com.moth.app.overlay.milestoneIndexAt
import com.moth.app.overlay.pillLeft
import com.moth.app.overlay.pillTopLimit
import com.moth.app.overlay.pillTop
import com.moth.app.overlay.playedMilestoneTier
import com.moth.app.ui.OverlayEdge
import java.text.NumberFormat
import kotlin.math.abs
import kotlin.math.roundToInt

/** One watched app's count, as the by-app card shows it. */
internal data class AppShare(val label: String, val count: Long)

/**
 * Floating pill for the local capture build: the Moth mark and the unverified tally. Tap for the by-app card with
 * Reset and Hide; drag to move.
 *
 * Docked (the Status bar start position; MTH-038, see [dockedPlacement]) it is centred on the camera: when this
 * window reports the status bar hidden it spans the camera in the band, and when it reports it shown it hangs just
 * below the bar. That report can say hidden while the status bar shows; see [windowSaysShown].
 */
@SuppressLint("ClickableViewAccessibility", "RtlHardcoded")
internal class TesterBar(
    private val service: AccessibilityService,
    private val onReset: () -> Unit,
    private val onHide: () -> Unit,
) {
    private val manager = service.getSystemService(WindowManager::class.java)
    private val pill = CounterPill(service)
    private val effects = MilestoneEffectLayer(service)
    private val haptics = MilestoneHaptics(service)
    private val card = LinearLayout(service)
    private val cardTotal = TextView(service)
    private val cardBar = LinearLayout(service)
    private val cardRows = LinearLayout(service)
    private val root = LinearLayout(service)
    private val format = NumberFormat.getIntegerInstance()
    private val appColors = service.resources.obtainTypedArray(R.array.tester_card_app_colors).let { colors ->
        try { IntArray(colors.length()) { colors.getColor(it, 0) } } finally { colors.recycle() }
    }
    private val params = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT).apply {
        gravity = Gravity.TOP or Gravity.LEFT
        setFitInsetsTypes(0)
        // The pill may sit across or just below the camera cutout, not only under the status bar.
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
    }
    private var attached = false
    private var moved = false
    private var lastCount: Long? = null
    private var edge: OverlayEdge? = null
    /**
     * Whether the status bar is on screen, as this window's own insets report it. Until a report arrives it is taken
     * as shown, the placement that is safe either way: below the band, where the status bar's icons cannot be.
     * It decides the docked position (owner decision, MTH-038), though on the owner's OnePlus (Android 17) it reported
     * hidden throughout Instagram, X and Facebook while the system showed the status bar the whole time; there the
     * pill spans the camera in the band, where a wide count can reach the status bar's right-hand icons.
     */
    private var windowSaysShown = true
    /** The last pair of signals logged, so a change is logged once. */
    private var loggedSignals: String? = null
    /** Apps in the order they first appeared in the tally, so each keeps its colour while counts change. */
    private val colorOrder = ArrayList<String>()

    init {
        root.orientation = LinearLayout.VERTICAL
        root.gravity = Gravity.CENTER_HORIZONTAL
        buildCard()
        pill.setOnClickListener { toggleCard(card.visibility != View.VISIBLE) }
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
                MotionEvent.ACTION_UP -> {
                    if (!dragging) view.performClick()
                    // Dropped at the top of the screen: snap back into the status bar dock.
                    else if (edge == OverlayEdge.STATUS_BAR && params.y <= dockSnapY()) { moved = false; place(force = true) }
                    true
                }
                MotionEvent.ACTION_CANCEL -> { dragging = false; true }
                else -> false
            }
        }
        // A touch anywhere else closes the card, as a system pill's expanded card closes.
        root.setOnTouchListener { _, event ->
            if (event.actionMasked == MotionEvent.ACTION_OUTSIDE && card.visibility == View.VISIBLE) toggleCard(false)
            false
        }
        root.setOnApplyWindowInsetsListener { view, insets ->
            // Any change of insets may be the status bar showing or hiding: keep this window's report and place again
            // (place() also reads and logs the system's report).
            windowSaysShown = insets.isVisible(WindowInsets.Type.statusBars())
            view.post { place() }
            insets
        }
        // Wrap content: the pill is re-measured whenever its number changes, and keeps its own width under the card.
        root.addView(pill, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        root.addView(card, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) })
        root.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> place() }
    }

    val isShowing: Boolean get() = attached

    /** [count] is the total over every watched app; [shares] lists each app's own count. */
    fun show(count: Long, shares: List<AppShare>) {
        val options = try { (service.application as? MothApplication)?.model?.overlayOptions() } catch (_: RuntimeException) { null }
        pill.showValue(format.format(count))
        pill.setMilestone(milestoneIndexAt(count))
        pill.contentDescription = service.getString(R.string.tester_pill_description, count)
        fillCard(count, shares)
        val crossed = crossedMilestone(lastCount, count)
        lastCount = count
        if (!attached) {
            try { manager.addView(root, params); attached = true }
            catch (e: RuntimeException) { Log.w(TAG, "floating pill could not be added: ${e.javaClass.simpleName}: ${e.message}"); return }
        }
        edge = options?.edge
        place()
        if (crossed != null) celebrate(crossed, options?.reducedMotion ?: false, options?.haptics ?: true)
    }

    /**
     * The milestone effect for ladder [index] (MTH-046): the haptic, then the pill's pop, then the rings or island
     * around it. Reduced motion, or Android's animations off, keeps the haptic and the pill's colour only. With the
     * by-app card open the pill pops but nothing is drawn over the card.
     */
    private fun celebrate(index: Int, reducedMotion: Boolean, haptic: Boolean) {
        val tier = playedMilestoneTier(index)
        if (haptic) haptics.play(tier)
        pill.celebrate(tier, reducedMotion)
        if (reducedMotion || !ValueAnimator.areAnimatorsEnabled() || card.visibility == View.VISIBLE) return
        val label = format.format(milestoneAt(index))
        // After place(): the pill's window may move, so the effect is laid out on its next frame.
        pill.post { if (attached) effects.play(tier, pill, label, service.getString(R.string.tester_card_caption)) }
    }

    fun hide() {
        effects.cancel()
        pill.clearEmphasis()
        if (!attached) return
        attached = false
        toggleCard(false)
        try { manager.removeViewImmediate(root) } catch (_: RuntimeException) { /* Already detached. */ }
    }

    /**
     * While the card is open the window also hears that a touch landed elsewhere (never where: Android gives no
     * position for another app's touch), only so that touch can close the card.
     */
    private fun toggleCard(open: Boolean) {
        card.visibility = if (open) View.VISIBLE else View.GONE
        val flags = if (open) params.flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
            else params.flags and WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH.inv()
        if (flags == params.flags) return
        params.flags = flags
        if (attached) try { manager.updateViewLayout(root, params) } catch (_: RuntimeException) { /* Detached. */ }
    }

    private fun place(force: Boolean = false) {
        if (!attached) return
        val metrics = manager.currentWindowMetrics
        val screenWidth = metrics.bounds.width()
        val safe = metrics.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        val cutout = metrics.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.displayCutout())
        val left = safe.left + dp(8)
        val right = screenWidth - safe.right - dp(8)
        // Read even while an app hides the status bar: the band is where a hidden status bar would be.
        val band = metrics.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top
        if (!moved && edge == OverlayEdge.STATUS_BAR && band > 0) {
            val camera = metrics.windowInsets.displayCutout?.boundingRectTop
            // Owner decision (MTH-038): the window's own report alone decides. On the owner's phone it says hidden while
            // the status bar shows, so the pill spans the camera in the band there; the system's report is logged only.
            val metricsSaysShown = metrics.windowInsets.isVisible(WindowInsets.Type.statusBars())
            val shown = windowSaysShown
            val signals = "window=${if (windowSaysShown) "shown" else "hidden"} metrics=${if (metricsSaysShown) "shown" else "hidden"}"
            if (signals != loggedSignals) {
                loggedSignals = signals
                Log.i(TAG, "status bar $signals: docked pill ${if (shown) "below the band" else "in the band"}")
            }
            val spot = dockedPlacement(screenWidth, shown, camera?.left ?: 0, camera?.right ?: 0, dp(6))
            pill.dock(band, spot.cameraGap)
            card.maxWidthPx(screenWidth - dp(32))
            val width = root.width.takeIf { it > 0 } ?: pill.width
            val x = centredLeft(spot.centre, width, screenWidth)
            // In the band the pill's capsule is centred in it; below, its capsule starts 4dp under the band.
            val y = if (spot.inBand) 0 else band + dp(4) - pill.capsuleTop
            if (!force && params.x == x && params.y == y) return
            params.x = x; params.y = y
            try { manager.updateViewLayout(root, params) } catch (_: RuntimeException) { /* Detached. */ }
            return
        }
        pill.dock(null)
        card.maxWidthPx(right - left)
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

    /** A drag released at or above this top edge counts as a drop into the dock: just below the cutout, plus slack. */
    private fun dockSnapY(): Int {
        val insets = manager.currentWindowMetrics.windowInsets
        val cutout = insets.getInsetsIgnoringVisibility(WindowInsets.Type.displayCutout()).top
        val band = insets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top
        return maxOf(pillTopLimit(cutout, dp(4)), band) + dp(16)
    }

    /**
     * The card a tap opens, in the manner of a system pill's expanded card: the total large, then a panel with each
     * app's share as a segmented bar and one row per app, then Reset and Hide. Every number on it is the unverified
     * tester tally, and it says so.
     */
    private fun buildCard() {
        val ink = service.getColor(R.color.spruce_foreground)
        val muted = (ink and 0x00FFFFFF) or (0x99 shl 24)
        card.orientation = LinearLayout.VERTICAL
        card.visibility = View.GONE
        card.setPadding(dp(20), dp(16), dp(20), dp(12))
        card.background = GradientDrawable().apply {
            setColor(service.getColor(R.color.moth_pill_island)); cornerRadius = dp(28).toFloat()
            setStroke(maxOf(1, dp(1)), service.getColor(R.color.moth_pill_island_ring))
        }
        cardTotal.setTextColor(ink)
        cardTotal.textSize = 34f
        cardTotal.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        cardTotal.fontFeatureSettings = "tnum"
        cardTotal.gravity = Gravity.CENTER_HORIZONTAL
        card.addView(cardTotal, matchWidth())
        card.addView(label(R.string.tester_card_caption, 14f, ink, Gravity.CENTER_HORIZONTAL), matchWidth())
        card.addView(label(R.string.tester_card_note, 12f, muted, Gravity.CENTER_HORIZONTAL), matchWidth().apply { topMargin = dp(2) })
        val panel = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = GradientDrawable().apply {
                setColor(service.getColor(R.color.moth_pill_card_panel)); cornerRadius = dp(20).toFloat()
            }
        }
        panel.addView(label(R.string.tester_card_by_app, 13f, ink, Gravity.CENTER_HORIZONTAL).apply {
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }, matchWidth())
        cardBar.orientation = LinearLayout.HORIZONTAL
        panel.addView(cardBar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(6)).apply { topMargin = dp(8) })
        cardRows.orientation = LinearLayout.VERTICAL
        panel.addView(cardRows, matchWidth().apply { topMargin = dp(6) })
        card.addView(panel, matchWidth().apply { topMargin = dp(14) })
        val actions = LinearLayout(service).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        actions.addView(action(R.string.tester_reset, ink) {
            toggleCard(false); lastCount = null; onReset()
            effects.cancel(); pill.clearEmphasis(); pill.showValue("0"); pill.setMilestone(-1)
        })
        actions.addView(action(R.string.tester_hide, ink) { onHide() })
        card.addView(actions, matchWidth().apply { topMargin = dp(6) })
    }

    private fun fillCard(total: Long, shares: List<AppShare>) {
        val ink = service.getColor(R.color.spruce_foreground)
        cardTotal.text = format.format(total)
        shares.forEach { if (it.label !in colorOrder) colorOrder += it.label }
        val ordered = shares.sortedByDescending { it.count }
        cardBar.removeAllViews()
        cardRows.removeAllViews()
        val counted = ordered.filter { it.count > 0 }
        if (counted.isEmpty()) {
            cardBar.visibility = View.GONE
            cardRows.addView(label(R.string.tester_card_empty, 13f, (ink and 0x00FFFFFF) or (0x99 shl 24), Gravity.CENTER_HORIZONTAL), matchWidth())
            return
        }
        cardBar.visibility = View.VISIBLE
        counted.forEachIndexed { index, share ->
            cardBar.addView(View(service).apply {
                background = GradientDrawable().apply { setColor(colorOf(share.label)); cornerRadius = dp(3).toFloat() }
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, share.count.toFloat()).apply {
                if (index > 0) marginStart = dp(3)
            })
        }
        ordered.forEach { share ->
            val percent = if (total > 0) (share.count * 100.0 / total).roundToInt() else 0
            val row = LinearLayout(service).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                minimumHeight = dp(28)
            }
            row.addView(View(service).apply {
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(colorOf(share.label)) }
            }, LinearLayout.LayoutParams(dp(8), dp(8)).apply { marginEnd = dp(8) })
            row.addView(TextView(service).apply {
                text = share.label; textSize = 14f; setTextColor(ink)
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(TextView(service).apply {
                text = service.getString(R.string.tester_card_share, format.format(share.count), percent)
                textSize = 14f; setTextColor(ink); fontFeatureSettings = "tnum"
            })
            cardRows.addView(row, matchWidth())
        }
    }

    private fun colorOf(label: String) = appColors[colorOrder.indexOf(label).coerceAtLeast(0) % appColors.size]

    private fun label(text: Int, size: Float, color: Int, gravity: Int) = TextView(service).apply {
        setText(text); textSize = size; setTextColor(color); this.gravity = gravity
    }

    private fun action(text: Int, color: Int, onClick: () -> Unit) = TextView(service).apply {
        setText(text); textSize = 14f; setTextColor(color); gravity = Gravity.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        minHeight = dp(48); setPadding(dp(12), 0, dp(12), 0)
        isClickable = true; isFocusable = true
        setOnClickListener { onClick() }
    }

    private fun matchWidth() = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

    /** The card is 340dp wide, or [limit] where that is narrower, but never under 200dp. */
    private fun LinearLayout.maxWidthPx(limit: Int) {
        val width = minOf(dp(340), limit.coerceAtLeast(dp(200)))
        val lp = layoutParams as? LinearLayout.LayoutParams ?: return
        if (lp.width == width) return
        lp.width = width
        layoutParams = lp
    }

    private fun dp(value: Int): Int = (value * service.resources.displayMetrics.density).toInt()

    private companion object { const val TAG = "MothCalibration" }
}
