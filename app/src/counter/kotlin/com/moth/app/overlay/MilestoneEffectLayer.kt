package com.moth.app.overlay

import android.accessibilityservice.AccessibilityService
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * The part of a milestone effect drawn around the pill (MTH-046): Halo's two spreading rings, and Dust's island card
 * with the count and its glowing dust. It is a window of its own, added when an effect starts and removed when it
 * ends, so nothing is drawn or composited between milestones. The window takes no touch: taps reach the app below.
 *
 * A frame allocates nothing: paints, paths, the glow images and the dust arrays are built once and reused, and
 * motion follows elapsed time, so a 60 Hz and a 120 Hz screen show the same effect.
 */
@SuppressLint("RtlHardcoded")
internal class MilestoneEffectLayer(private val service: AccessibilityService) {
    private val manager = service.getSystemService(WindowManager::class.java)
    private val view = EffectView(service)
    private val params = WindowManager.LayoutParams(0, 0, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
        PixelFormat.TRANSLUCENT).apply {
        gravity = Gravity.TOP or Gravity.LEFT
        setFitInsetsTypes(0)
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        title = "Moth milestone"
    }
    private val location = IntArray(2)
    private var attached = false
    private var animator: ValueAnimator? = null

    /**
     * Plays [tier] around [pill]: 1 Halo, 2 Dust (0, Flicker, is the pill's alone). [label] is the milestone as shown,
     * [caption] what was counted. Call after the pill is placed; a pill not yet laid out plays nothing here.
     */
    fun play(tier: Int, pill: CounterPill, label: String, caption: String) {
        cancel()
        if (tier < 1 || !pill.isAttachedToWindow || pill.width == 0 || pill.capsuleHeight == 0) return
        pill.getLocationOnScreen(location)
        val screen = manager.currentWindowMetrics.bounds
        val dust = tier >= 2
        val capsuleTop = location[1] + pill.capsuleTop
        // The card opens below the pill, or above it when the pill sits too low for the card and its falling dust.
        val up = dust && capsuleTop + pill.capsuleHeight + dp(DUST_ROOM_DP) > screen.bottom
        val padTop = dp(if (up) 120 else 40)
        val below = dp(if (dust) 240 else 44)
        // Halo's rings stay near the pill; Dust's card may move sideways, so its window spans the screen's width.
        params.x = if (dust) screen.left else location[0] - dp(44)
        params.width = if (dust) screen.width() else pill.width + 2 * dp(44)
        params.height = padTop + pill.capsuleHeight + below
        params.y = capsuleTop - padTop
        val padX = location[0] - params.x
        // The card is centred on the pill, then moved sideways as far as it needs to stay on screen.
        val half = maxOf(pill.width + dp(112), dp(240)) / 2f
        val centre = (location[0] + pill.width / 2f)
            .coerceIn(screen.left + half, maxOf(screen.left + half, screen.right - half)) - params.x
        view.prepare(if (dust) 2 else 1, padX.toFloat(), padTop.toFloat(), pill.width.toFloat(),
            pill.capsuleHeight.toFloat(), centre, up, pill.capsuleFill, pill.tint, label, caption)
        try { manager.addView(view, params); attached = true }
        catch (e: RuntimeException) { Log.w(TAG, "milestone effect could not be added: ${e.javaClass.simpleName}"); return }
        val run = ValueAnimator.ofFloat(0f, 1f)
        // Signalled once, when the last dust has faded; ending this run (not a later one) removes the window.
        view.onFinished = { view.post { if (animator === run && run.isRunning) run.end() } }
        animator = run.apply {
            // Dust's run is the effect and the last dust fading; it ends early once nothing is left to draw.
            duration = if (dust) DUST_MS + DUST_TAIL_MS else HALO_MS
            interpolator = LinearInterpolator()
            addUpdateListener { view.step(it.currentPlayTime) }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) { remove() }
            })
            start()
        }
    }

    fun cancel() {
        animator?.cancel()
        animator = null
        remove()
    }

    private fun remove() {
        if (!attached) return
        attached = false
        view.reset()
        try { manager.removeViewImmediate(view) } catch (_: RuntimeException) { /* Already detached. */ }
    }

    private fun dp(value: Int) = (value * service.resources.displayMetrics.density).toInt()

    private companion object {
        const val TAG = "MothMilestone"
        const val HALO_MS = 950L
        const val DUST_MS = 1_700L
        const val DUST_TAIL_MS = 2_000L
        /** Space the card and its dust need below the pill, else the card opens above it. */
        const val DUST_ROOM_DP = 200
    }

    /** Draws one effect from its elapsed time. */
    private class EffectView(context: Context) : View(context) {
        private val density = resources.displayMetrics.density
        private var tier = 0
        private var elapsed = 0L
        private var finished = false
        private val capsule = RectF()
        private var capsuleRadius = 0f
        private var centre = 0f
        private var up = false
        private var tint = Color.WHITE
        private var label = ""
        private var caption = ""
        var onFinished: (() -> Unit)? = null

        private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        private val island = Paint(Paint.ANTI_ALIAS_FLAG)
        // In dp, not sp: the card is a fixed size and the same number is in the pill, which follows the font size.
        private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            fontFeatureSettings = "tnum"
            textSize = 40f * density
            color = context.getColor(com.moth.app.R.color.spruce_foreground)
        }
        private val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = 13f * density
            color = CAPTION
        }

        init {
            // Decoration: the pill already says the count to TalkBack.
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        }
        private val glowPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply { blendMode = BlendMode.PLUS }
        private val hole = Path()
        private val box = RectF()
        private val spot = RectF()
        private val glows by lazy { arrayOf(glow(DUST_GOLD), glow(DUST_PEACH)) }

        // Dust, as parallel arrays: position, velocity (px/s), age and life (s), radius (px) and glow.
        private val x = FloatArray(MAX_DUST); private val y = FloatArray(MAX_DUST)
        private val vx = FloatArray(MAX_DUST); private val vy = FloatArray(MAX_DUST)
        private val age = FloatArray(MAX_DUST); private val life = FloatArray(MAX_DUST)
        private val radius = FloatArray(MAX_DUST); private val kind = IntArray(MAX_DUST)
        private var live = 0
        private var owed = 0f
        private var cursor = 0

        fun prepare(
            tier: Int, left: Float, top: Float, width: Float, height: Float, centre: Float, up: Boolean, fill: Int,
            tint: Int, label: String, caption: String,
        ) {
            reset()
            this.tier = tier
            capsule.set(left, top, left + width, top + height)
            capsuleRadius = height / 2f
            this.centre = centre
            this.up = up
            hole.rewind()
            hole.addRoundRect(capsule, capsuleRadius, capsuleRadius, Path.Direction.CW)
            island.color = fill
            this.tint = tint
            this.label = label
            this.caption = caption
        }

        fun reset() {
            elapsed = 0L
            finished = false
            life.fill(0f)
            live = 0; owed = 0f; cursor = 0
        }

        /** Advances to [playTime] ms of the effect. */
        fun step(playTime: Long) {
            val dt = ((playTime - elapsed).coerceIn(0L, 50L)) / 1000f
            elapsed = playTime
            if (tier >= 2) {
                val t = elapsed / DUST_MS.toFloat()
                if (t in 0.12f..0.70f) {
                    owed += DUST_PER_SECOND * dt
                    while (owed >= 1f) { emit(); owed -= 1f }
                }
                moveDust(dt)
                if (t >= 1f && live == 0 && !finished) { finished = true; onFinished?.invoke() }
            }
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            when (tier) {
                1 -> {
                    val t = elapsed / HALO_MS.toFloat()
                    halo(canvas, segment(t, 0f, 0.8f))
                    halo(canvas, segment(t, 0.14f, 0.95f))
                }
                2 -> {
                    islandCard(canvas, islandOpen(elapsed / DUST_MS.toFloat()))
                    drawDust(canvas)
                }
            }
        }

        private fun halo(canvas: Canvas, p: Float) {
            if (p <= 0f || p >= 1f) return
            val grow = easeOutCubic(p) * 34f * density
            ring.strokeWidth = (2.2f * (1f - p) + 0.4f) * density
            ring.color = withAlpha(tint, 0.9f * (1f - p))
            box.set(capsule.left - grow, capsule.top - grow, capsule.right + grow, capsule.bottom + grow)
            canvas.drawRoundRect(box, capsuleRadius + grow, capsuleRadius + grow, ring)
        }

        /**
         * The card grows out of the capsule's sides and its bottom (top when [up]); the pill shows through it. The
         * words sit in the [WORDS_DP] band the card adds beyond the capsule.
         */
        private fun islandCard(canvas: Canvas, open: Float) {
            if (open <= 0.001f) return
            val wide = maxOf(capsule.width() + 112f * density, 240f * density)
            val band = WORDS_DP * density
            val left = minOf(centre - wide / 2f, capsule.left)
            val right = maxOf(centre + wide / 2f, capsule.right)
            if (up) box.set(lerp(capsule.left, left, open), lerp(capsule.top, capsule.top - band, open),
                lerp(capsule.right, right, open), capsule.bottom)
            else box.set(lerp(capsule.left, left, open), capsule.top,
                lerp(capsule.right, right, open), lerp(capsule.bottom, capsule.bottom + band, open))
            val r = lerp(capsuleRadius, 30f * density, open)
            canvas.save()
            canvas.clipOutPath(hole)
            canvas.drawRoundRect(box, r, r, island)
            canvas.restore()
            val words = segment(open, 0.6f, 1f)
            if (words <= 0f) return
            labelPaint.alpha = (words * 255).toInt()
            captionPaint.alpha = (words * 255).toInt()
            val bandTop = if (up) capsule.top - band else capsule.bottom
            canvas.drawText(label, centre, bandTop + 42f * density, labelPaint)
            canvas.drawText(caption, centre, bandTop + 61f * density, captionPaint)
        }

        private fun emit() {
            for (j in 0 until MAX_DUST) {
                val i = (cursor + j) % MAX_DUST
                if (life[i] > 0f) continue
                val side = if (Random.nextBoolean()) -1f else 1f
                // From the card's sides, around the words, falling past its lower edge.
                x[i] = centre + side * (capsule.width() / 2f + (6f + Random.nextFloat() * 48f) * density)
                y[i] = (if (up) capsule.top - WORDS_DP * density else capsule.bottom) +
                    (4f + Random.nextFloat() * 56f) * density
                vx[i] = side * (10f + Random.nextFloat() * 30f) * density
                vy[i] = (20f + Random.nextFloat() * 30f) * density
                age[i] = 0f
                life[i] = 1.1f + Random.nextFloat() * 0.8f
                radius[i] = (6f + Random.nextFloat() * 6f) * density
                kind[i] = if (Random.nextFloat() < 0.6f) 0 else 1
                cursor = i + 1
                return
            }
        }

        private fun moveDust(dt: Float) {
            val drag = 0.985f.pow(dt * 60f)
            val fall = DUST_GRAVITY * density * dt
            live = 0
            for (i in 0 until MAX_DUST) {
                if (life[i] <= 0f) continue
                age[i] += dt
                if (age[i] >= life[i]) { life[i] = 0f; continue }
                live++
                vx[i] *= drag
                vy[i] = vy[i] * drag + fall
                x[i] += vx[i] * dt
                y[i] += vy[i] * dt
            }
        }

        private fun drawDust(canvas: Canvas) {
            for (i in 0 until MAX_DUST) {
                if (life[i] <= 0f) continue
                val u = age[i] / life[i]
                val twinkle = 0.75f + 0.25f * sin(age[i] * 28f + i)
                glowPaint.alpha = ((1f - u) * (1f - u) * twinkle * 255).toInt().coerceIn(0, 255)
                val r = radius[i] * (1f - 0.4f * u)
                spot.set(x[i] - r, y[i] - r, x[i] + r, y[i] + r)
                canvas.drawBitmap(glows[kind[i]], null, spot, glowPaint)
            }
        }

        /** A soft dot, white at the centre, [color] around it, fading to nothing at the edge. */
        private fun glow(color: Int): Bitmap {
            val size = (24f * density).toInt().coerceAtLeast(8)
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val half = size / 2f
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(half, half, half, intArrayOf(Color.WHITE, color, withAlpha(color, 0.33f), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.18f, 0.5f, 1f), Shader.TileMode.CLAMP)
            }
            Canvas(bitmap).drawCircle(half, half, half, paint)
            return bitmap
        }

        private companion object {
            /** Height the card adds beyond the capsule, for the number and caption. */
            const val WORDS_DP = 70f
            const val MAX_DUST = 64
            const val DUST_PER_SECOND = 45f
            /** dp per second squared. */
            const val DUST_GRAVITY = 26f
            const val DUST_GOLD = 0xFFFFE9B0.toInt()
            const val DUST_PEACH = 0xFFFFD6C9.toInt()
            const val CAPTION = 0xFFC9C2BB.toInt()

            fun lerp(from: Float, to: Float, amount: Float) = from + (to - from) * amount
            fun withAlpha(color: Int, alpha: Float) = (color and 0x00FFFFFF) or ((alpha.coerceIn(0f, 1f) * 255).toInt() shl 24)
        }
    }
}
