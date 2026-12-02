package com.moth.app.overlay

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.TextView
import com.moth.app.R
import com.moth.app.ui.OverlayEdge

internal class CounterPill(context: Context) : TextView(context) {
    private val ink = context.getColor(R.color.spruce_foreground)
    private val accent = context.getColor(R.color.canary_volt)
    private val capsule = GradientDrawable().apply {
        setColor(context.getColor(R.color.moth_brand_spruce))
        cornerRadius = dp(40).toFloat()
    }
    private var pulse: ValueAnimator? = null

    init {
        minHeight = dp(48)
        minWidth = dp(88)
        setPadding(dp(14), dp(4), dp(14), dp(4))
        gravity = Gravity.CENTER
        textSize = 18f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        fontFeatureSettings = "tnum"
        setTextColor(ink)
        background = capsule
        val mark = requireNotNull(context.getDrawable(R.drawable.moth_brand_symbol_dark)).mutate()
        mark.setBounds(0, 0, dp(26), dp(26))
        setCompoundDrawablesRelative(mark, null, null, null)
        compoundDrawablePadding = dp(8)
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

internal fun crossedReelMilestone(previous: Long?, current: Long): Boolean =
    previous != null && (previous < 50 && current >= 50 || previous < 100 && current >= 100)
