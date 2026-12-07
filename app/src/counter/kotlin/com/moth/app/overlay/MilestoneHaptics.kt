package com.moth.app.overlay

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * The haptic part of a milestone effect (MTH-046), stronger at each tier: Flicker one tick, Halo a double tick, Dust a
 * rising swell ending in a firm click. Each uses the phone's own haptic primitives where it has them, else the
 * nearest predefined effect, and plays as a notification vibration, so the phone's vibration and Do Not Disturb
 * settings apply.
 */
internal class MilestoneHaptics(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION") context.getSystemService(Vibrator::class.java)
    }

    fun play(tier: Int) {
        val v = vibrator?.takeIf { it.hasVibrator() } ?: return
        val effect = effectFor(tier.coerceIn(0, 2), v)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                v.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_NOTIFICATION))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            }
        } catch (_: RuntimeException) { /* A vibrator that refuses is not worth failing the count over. */ }
    }

    private fun effectFor(tier: Int, v: Vibrator): VibrationEffect = when (tier) {
        0 -> if (v.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)) {
            VibrationEffect.startComposition().addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.8f).compose()
        } else VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
        1 -> if (v.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.7f)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1f, 70)
                .compose()
        } else VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK)
        else -> when {
            v.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_SLOW_RISE, VibrationEffect.Composition.PRIMITIVE_CLICK) ->
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_SLOW_RISE, 0.6f)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1f)
                    .compose()
            v.hasAmplitudeControl() ->
                VibrationEffect.createWaveform(longArrayOf(0, 8, 30, 14, 30, 26), intArrayOf(0, 90, 0, 160, 0, 255), -1)
            else -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
        }
    }
}
