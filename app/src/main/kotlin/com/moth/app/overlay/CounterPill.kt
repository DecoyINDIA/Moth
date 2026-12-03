package com.moth.app.overlay

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.view.Gravity
import android.widget.TextView
import com.moth.app.R
import com.moth.app.ui.OverlayEdge

internal class CounterPill(context: Context) : TextView(context) {
    private val ink = context.getColor(R.color.spruce_foreground)
    private val accent = context.getColor(R.color.lilac_mist)
    private val capsule = GradientDrawable().apply {
        setColor(context.getColor(R.color.moth_brand_spruce))
        cornerRadius = dp(40).toFloat()
    }
    private var pulse: ValueAnimator? = null

    init {
        // A small island: 32dp capsule, 16dp mark, number. The view keeps a 48dp touch target.
        minHeight = dp(48)
        minWidth = dp(56)
        setPadding(dp(12), 0, dp(12), 0)
        gravity = Gravity.CENTER
        textSize = 14f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        fontFeatureSettings = "tnum"
        setTextColor(ink)
        background = InsetDrawable(capsule, 0, dp(8), 0, dp(8))
        val mark = requireNotNull(context.getDrawable(R.drawable.moth_brand_symbol_dark)).mutate()
        mark.setBounds(0, 0, dp(16), dp(16))
        setCompoundDrawablesRelative(mark, null, null, null)
        compoundDrawablePadding = dp(6)
        isClickable = true
        isFocusable = true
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

internal fun OverlayEdge.pillLeft(left: Int, right: Int, width: Int) = when (this) {
    OverlayEdge.LEFT -> left
    OverlayEdge.CENTER -> left + (right - left - width) / 2
    OverlayEdge.RIGHT -> right - width
}

/** Default vertical position: the pill centred between the top and bottom safe insets. */
internal fun pillTop(screenHeight: Int, safeTop: Int, safeBottom: Int, pillHeight: Int) =
    safeTop + (screenHeight - safeTop - safeBottom - pillHeight) / 2

/** Highest allowed top edge when dragging: just below the camera cutout, with no cutout just under the screen edge. */
internal fun pillTopLimit(cutoutBottom: Int, gap: Int) = cutoutBottom + gap

internal fun crossedReelMilestone(previous: Long?, current: Long): Boolean =
    previous != null && (previous < 50 && current >= 50 || previous < 100 && current >= 100)
