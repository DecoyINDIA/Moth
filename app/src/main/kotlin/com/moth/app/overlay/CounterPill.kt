package com.moth.app.overlay

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.util.TypedValue
import android.view.Gravity
import android.widget.TextView
import com.moth.app.R
import com.moth.app.ui.OverlayEdge
import kotlin.math.abs
import kotlin.math.ceil

internal class CounterPill(context: Context) : TextView(context) {
    private val ink = context.getColor(R.color.spruce_foreground)
    private val accent = context.getColor(R.color.pomelo_soft)
    private val capsule = GradientDrawable()
    private val mark = requireNotNull(context.getDrawable(R.drawable.moth_pill_symbol)).mutate()
    private var pulse: ValueAnimator? = null
    private var dockedBand: Int? = -1
    private var cameraGap = 0
    /** The faint ring a docked pill keeps against a dark background, as system status pills do; none when floating. */
    private var ringWidth = 0
    private var ringColor = 0

    /** Transparent space above the capsule inside this view. */
    var capsuleTop = 0
        private set

    init {
        gravity = Gravity.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        fontFeatureSettings = "tnum"
        setTextColor(ink)
        isClickable = true
        isFocusable = true
        dock(null)
    }

    /**
     * Sizes the capsule. [statusBarHeight] null: the floating pill, a 32dp capsule in a 48dp touch target.
     * Otherwise the docked pill: a smaller black capsule with a faint ring, sized to the status bar band, its
     * capsule centred in a band-high space at the top of the view. Either way the mark is half the capsule height
     * and inset equally from the top, bottom and leading edge, so it nests concentrically in the rounded end (the
     * way system status pills do it). [cameraGap] above 0 (docked only) spans the camera: the mark stays at the
     * leading end, the number moves to the trailing end, and that much is kept clear in the exact middle.
     */
    fun dock(statusBarHeight: Int?, cameraGap: Int = 0) {
        val gap = if (statusBarHeight == null) 0 else cameraGap.coerceAtLeast(0)
        if (statusBarHeight == dockedBand && gap == this.cameraGap) return
        dockedBand = statusBarHeight
        this.cameraGap = gap
        val g = pillGeometry(statusBarHeight, resources.displayMetrics.density)
        capsuleTop = g.top
        val docked = statusBarHeight != null
        capsule.setColor(context.getColor(if (docked) R.color.moth_pill_island else R.color.moth_brand_spruce))
        ringWidth = if (docked) maxOf(1, dp(1)) else 0
        ringColor = context.getColor(R.color.moth_pill_island_ring)
        if (pulse?.isRunning != true) capsule.setStroke(ringWidth, ringColor)
        capsule.cornerRadius = g.capsule / 2f
        background = InsetDrawable(capsule, 0, g.top, 0, g.bottom)
        minHeight = g.top + g.capsule + g.bottom
        minWidth = g.minWidth
        setPadding(g.lead, g.top, g.trail, g.bottom)
        mark.setBounds(0, 0, g.mark, g.mark)
        setCompoundDrawablesRelative(mark, null, null, null)
        compoundDrawablePadding = if (gap > 0) 0 else g.lead
        gravity = if (gap > 0) Gravity.END or Gravity.CENTER_VERTICAL else Gravity.CENTER
        if (statusBarHeight == null) textSize = 14f
        else setTextSize(TypedValue.COMPLEX_UNIT_PX, g.capsule / 2f)
        requestLayout()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        if (cameraGap <= 0) return super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val markSide = paddingStart + mark.bounds.width()
        val textSide = ceil(paint.measureText(text.toString())).toInt() + paddingEnd
        val width = splitPillWidth(markSide, textSide, cameraGap)
        super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), heightMeasureSpec)
    }

    fun showValue(value: String, reducedMotion: Boolean) {
        if (reducedMotion && pulse?.isRunning == true) emphasize(reducedMotion = true)
        if (text.toString() == value) return
        if (pulse?.isRunning != true) clearEmphasis()
        text = value
        // The spanning pill's width depends on the number; a TextView of fixed width would not measure again.
        if (cameraGap > 0) requestLayout()
    }

    fun emphasize(reducedMotion: Boolean) {
        clearEmphasis()
        if (reducedMotion || !ValueAnimator.areAnimatorsEnabled()) {
            setTextColor(accent)
            return
        }
        pulse = ValueAnimator.ofFloat(0f, 1f, 0f).apply {
            duration = 760
            val color = ArgbEvaluator()
            addUpdateListener {
                val amount = it.animatedValue as Float
                setTextColor(color.evaluate(amount, ink, accent) as Int)
                capsule.setStroke(dp(2), color.evaluate(amount, accent and 0x00ffffff, accent) as Int)
            }
            start()
        }
    }

    fun clearEmphasis() {
        pulse?.cancel()
        pulse = null
        setTextColor(ink)
        capsule.setStroke(ringWidth, ringColor)
    }

    override fun onDetachedFromWindow() {
        clearEmphasis()
        super.onDetachedFromWindow()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}

/** Pixel sizes of the pill. [top] and [bottom] are the transparent space above and below the capsule. */
internal data class PillGeometry(
    val capsule: Int, val top: Int, val bottom: Int, val mark: Int, val lead: Int, val trail: Int, val minWidth: Int,
)

/** [statusBarHeight] null gives the floating pill; otherwise the pill docked in the status bar band. */
internal fun pillGeometry(statusBarHeight: Int?, density: Float): PillGeometry {
    fun dp(v: Int) = (v * density).toInt()
    val capsule = if (statusBarHeight == null) dp(32) else (statusBarHeight - dp(6)).coerceIn(dp(20), dp(28))
    val top = if (statusBarHeight == null) dp(8) else ((statusBarHeight - capsule) / 2).coerceAtLeast(0)
    val height = maxOf(dp(48), top + capsule)
    val mark = capsule / 2
    val lead = (capsule - mark) / 2
    return PillGeometry(capsule, top, height - top - capsule, mark, lead, lead + capsule * 3 / 16, capsule * 7 / 4)
}

/**
 * Where the docked pill goes (MTH-038). [centre] is the x the pill is centred on. [inBand]: the pill sits in the
 * status bar band (y 0), spanning the camera with [cameraGap] kept clear in its middle; otherwise it hangs just
 * below the band (TesterBar keeps 4dp) and [cameraGap] is 0.
 */
internal data class DockedPlacement(val centre: Int, val inBand: Boolean, val cameraGap: Int)

/**
 * The docked pill enters the status bar band only when [statusBarShown] is false (the caller's report that an app
 * hid the status bar; see TesterBar for which report and its limits). A shown status bar fills the band beside the
 * camera with the clock, notification icons and system icons, which Moth can neither see (it reads no window content) nor move: on the owner's phone only 22 dp was free
 * right of the camera hole, so a pill beside or across the camera covered the network icons. Shown, the pill hangs
 * just below the band instead, where nothing of the status bar can be.
 *
 * Either way it is centred on a camera cutout in the middle of the top edge (a punch hole, waterdrop or notch, its
 * centre within an eighth of the width of the screen's), or on the screen with a corner cutout or none. In the band
 * the mark sits left of a centred camera and the number right of it, [clearance] away on both sides.
 */
internal fun dockedPlacement(
    screenWidth: Int, statusBarShown: Boolean, cutoutLeft: Int, cutoutRight: Int, clearance: Int,
): DockedPlacement {
    val camera = cutoutRight > cutoutLeft && abs((cutoutLeft + cutoutRight) / 2 - screenWidth / 2) <= screenWidth / 8
    val centre = if (camera) (cutoutLeft + cutoutRight) / 2 else screenWidth / 2
    if (statusBarShown) return DockedPlacement(centre, inBand = false, cameraGap = 0)
    return DockedPlacement(centre, inBand = true, cameraGap = if (camera) cutoutRight - cutoutLeft + 2 * clearance else 0)
}

/** Left edge for a view [width] wide centred on [centre], kept on the screen. */
internal fun centredLeft(centre: Int, width: Int, screenWidth: Int): Int =
    (centre - width / 2).coerceIn(0, (screenWidth - width).coerceAtLeast(0))

/**
 * Width of the pill spanning the camera: the mark side ([markSide]: leading inset and mark) and the number side
 * ([textSide]: number and trailing inset) are made equally wide, so the camera sits in the exact middle of the gap.
 */
internal fun splitPillWidth(markSide: Int, textSide: Int, cameraGap: Int): Int = 2 * maxOf(markSide, textSide) + cameraGap

internal fun OverlayEdge.pillLeft(left: Int, right: Int, width: Int) = when (this) {
    OverlayEdge.LEFT -> left
    // The docked position needs the camera cutout; a bar that cannot read it starts centred.
    OverlayEdge.STATUS_BAR, OverlayEdge.CENTER -> left + (right - left - width) / 2
    OverlayEdge.RIGHT -> right - width
}

/** Default vertical position: the pill centred between the top and bottom safe insets. */
internal fun pillTop(screenHeight: Int, safeTop: Int, safeBottom: Int, pillHeight: Int) =
    safeTop + (screenHeight - safeTop - safeBottom - pillHeight) / 2

/** Highest allowed top edge when dragging: just below the camera cutout, with no cutout just under the screen edge. */
internal fun pillTopLimit(cutoutBottom: Int, gap: Int) = cutoutBottom + gap

internal fun crossedReelMilestone(previous: Long?, current: Long): Boolean =
    previous != null && (previous < 50 && current >= 50 || previous < 100 && current >= 100)
