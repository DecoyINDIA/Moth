package com.moth.app.overlay

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.animation.LinearInterpolator
import android.widget.TextView
import com.moth.app.R
import com.moth.app.ui.OverlayEdge
import kotlin.math.abs
import kotlin.math.ceil

internal class CounterPill(context: Context) : TextView(context) {
    private val ink = context.getColor(R.color.spruce_foreground)
    /** The number's colour for each milestone tier (MTH-046), pale to ember. */
    private val tierTints = context.resources.obtainTypedArray(R.array.moth_milestone_tints).let { colors ->
        try { IntArray(colors.length()) { colors.getColor(it, 0) } } finally { colors.recycle() }
    }
    private val capsule = GradientDrawable()
    private val mark = requireNotNull(context.getDrawable(R.drawable.moth_pill_symbol)).mutate()
    private var celebration: ValueAnimator? = null
    private var dockedBand: Int? = -1
    private var cameraGap = 0
    private var markSize = 0
    /** The faint ring a docked pill keeps against a dark background, as system status pills do; none when floating. */
    private var ringWidth = 0
    private var ringColor = 0

    /** Transparent space above the capsule inside this view. */
    var capsuleTop = 0
        private set

    /** Height of the capsule; it spans the view's full width. */
    var capsuleHeight = 0
        private set

    /** The capsule's fill: black docked, spruce floating. */
    var capsuleFill = 0
        private set

    /** The number's colour: [ink], or the tint of the highest milestone reached. */
    var tint = ink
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
        capsuleHeight = g.capsule
        val docked = statusBarHeight != null
        capsuleFill = context.getColor(if (docked) R.color.moth_pill_island else R.color.moth_brand_spruce)
        capsule.setColor(capsuleFill)
        ringWidth = if (docked) maxOf(1, dp(1)) else 0
        ringColor = context.getColor(R.color.moth_pill_island_ring)
        if (celebration?.isRunning != true) capsule.setStroke(ringWidth, ringColor)
        capsule.cornerRadius = g.capsule / 2f
        background = InsetDrawable(capsule, 0, g.top, 0, g.bottom)
        minHeight = g.top + g.capsule + g.bottom
        minWidth = g.minWidth
        setPadding(g.lead, g.top, g.trail, g.bottom)
        markSize = g.mark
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

    fun showValue(value: String) {
        if (text.toString() == value) return
        text = value
        // The spanning pill's width depends on the number; a TextView of fixed width would not measure again.
        if (cameraGap > 0) requestLayout()
    }

    /**
     * Colours the number for the highest milestone reached ([index] on the ladder; -1 below the first, the plain ink).
     * Not animated, so a restarted counter shows the colour of where it stands without replaying anything.
     */
    fun setMilestone(index: Int) {
        val color = if (index < 0) ink else tierTints[milestoneTier(index).coerceAtMost(tierTints.size - 1)]
        if (color == tint) return
        tint = color
        setTextColor(color)
    }

    /**
     * The pill's part of a milestone effect at [tier]: a spring pop, the moth's wings beating and a ring of the tier's
     * colour fading from the capsule. Nothing with [reducedMotion] or with Android's animations off; the colour from
     * [setMilestone] stays either way. The pop never widens the pill past its own window, which wraps it exactly: the
     * width only ever narrows while the height swings both ways, a squash and stretch.
     */
    fun celebrate(tier: Int, reducedMotion: Boolean) {
        clearEmphasis()
        if (reducedMotion || !ValueAnimator.areAnimatorsEnabled() || width == 0) return
        val t = tier.coerceIn(0, POP_MS.size - 1)
        pivotX = width / 2f
        pivotY = capsuleTop + capsuleHeight / 2f
        val ring = dp(2)
        celebration = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = POP_MS[t]
            interpolator = LinearInterpolator()
            addUpdateListener {
                val f = it.animatedFraction
                val scale = 1f + springPop(f, POP_AMPLITUDE[t])
                scaleX = minOf(scale, 1f)
                scaleY = scale
                foldMark(wingFold(f, WING_BEATS[t]))
                capsule.setStroke(ring, (tint and 0x00FFFFFF) or (((1f - f) * 230).toInt() shl 24))
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) { settle() }
            })
            start()
        }
    }

    fun clearEmphasis() {
        celebration?.cancel()
        celebration = null
        settle()
    }

    private fun settle() {
        scaleX = 1f
        scaleY = 1f
        foldMark(0f)
        capsule.setStroke(ringWidth, ringColor)
    }

    /** Narrows the mark about its centre: [fold] 0 open, 0.5 half its width, as the wings beat. */
    private fun foldMark(fold: Float) {
        val inset = (markSize * fold / 2f).toInt()
        if (mark.bounds.left == inset) return
        mark.setBounds(inset, 0, markSize - inset, markSize)
        invalidate()
    }

    override fun onDetachedFromWindow() {
        clearEmphasis()
        super.onDetachedFromWindow()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        /** Per tier: Flicker, Halo, Dust. */
        val POP_MS = longArrayOf(620, 760, 820)
        val POP_AMPLITUDE = floatArrayOf(0.10f, 0.13f, 0.09f)
        val WING_BEATS = intArrayOf(2, 3, 3)
    }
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
