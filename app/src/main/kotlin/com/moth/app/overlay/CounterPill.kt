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

internal class CounterPill(context: Context) : TextView(context) {
    private val ink = context.getColor(R.color.spruce_foreground)
    private val accent = context.getColor(R.color.lilac_mist)
    private val capsule = GradientDrawable().apply { setColor(context.getColor(R.color.moth_brand_spruce)) }
    private val mark = requireNotNull(context.getDrawable(R.drawable.moth_pill_symbol)).mutate()
    private var pulse: ValueAnimator? = null
    private var dockedBand: Int? = -1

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
     * Otherwise the docked pill: a smaller capsule centred in the status bar band at the top of the view.
     * Either way the mark is half the capsule height and inset equally from the top, bottom and leading
     * edge, so it nests concentrically in the rounded end (the way system status pills do it).
     */
    fun dock(statusBarHeight: Int?) {
        if (statusBarHeight == dockedBand) return
        dockedBand = statusBarHeight
        val g = pillGeometry(statusBarHeight, resources.displayMetrics.density)
        capsule.cornerRadius = g.capsule / 2f
        background = InsetDrawable(capsule, 0, g.top, 0, g.bottom)
        minHeight = g.top + g.capsule + g.bottom
        minWidth = g.minWidth
        setPadding(g.lead, g.top, g.trail, g.bottom)
        mark.setBounds(0, 0, g.mark, g.mark)
        setCompoundDrawablesRelative(mark, null, null, null)
        compoundDrawablePadding = g.lead
        if (statusBarHeight == null) textSize = 14f
        else setTextSize(TypedValue.COMPLEX_UNIT_PX, g.capsule / 2f)
        requestLayout()
    }

    fun showValue(value: String, reducedMotion: Boolean) {
        if (reducedMotion && pulse?.isRunning == true) emphasize(reducedMotion = true)
        if (text.toString() == value) return
        if (pulse?.isRunning != true) clearEmphasis()
        text = value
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
        capsule.setStroke(0, 0)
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
 * Left edge of the docked pill. With a centred camera cutout (a punch hole or notch in the middle of the top
 * edge), just right of it, where the status bar is normally empty, or just left of it when there is no room.
 * With a corner cutout the clock or system icons sit beside the camera, so the pill is centred between [left]
 * and [right] instead, as it is with no top cutout.
 */
internal fun dockedPillLeft(cutoutLeft: Int, cutoutRight: Int, left: Int, right: Int, width: Int, gap: Int): Int {
    val centred = left + (right - left - width) / 2
    if (cutoutRight <= cutoutLeft) return centred
    val middle = (left + right) / 2
    if (abs((cutoutLeft + cutoutRight) / 2 - middle) > (right - left) / 8) return centred
    val beside = cutoutRight + gap
    return if (beside + width <= right) beside else (cutoutLeft - gap - width).coerceAtLeast(left)
}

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
