package com.pereiranord.ilhadinamica.island

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.pereiranord.ilhadinamica.data.Settings

/** Vibration and sound when the island shows something. Both are off until the user turns them on. */
object IslandFeedback {
    private var appContext: Context? = null
    private var tone: ToneGenerator? = null

    fun init(context: Context) { appContext = context.applicationContext }

    fun onAlert(a: IslandAlert) {
        if (a is VolumeAlert || a is SliderAlert) return
        if (Settings.vibration.get()) vibrate(Settings.vibrationStrength.get())
        if (Settings.sound.get()) beep()
    }

    /** Light tick for touches on the island. */
    fun tick() { if (Settings.vibration.get()) vibrate(1) }

    @SuppressLint("MissingPermission")
    fun vibrate(strength: Int) {
        val ctx = appContext ?: return
        val v: Vibrator = if (Build.VERSION.SDK_INT >= 31) {
            (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION") ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        if (!v.hasVibrator()) return
        val effect = if (Build.VERSION.SDK_INT >= 29) {
            VibrationEffect.createPredefined(
                when (strength) {
                    0, 1 -> VibrationEffect.EFFECT_TICK
                    2 -> VibrationEffect.EFFECT_CLICK
                    else -> VibrationEffect.EFFECT_HEAVY_CLICK
                }
            )
        } else {
            VibrationEffect.createOneShot(longArrayOf(8, 18, 30, 45)[strength.coerceIn(0, 3)], VibrationEffect.DEFAULT_AMPLITUDE)
        }
        v.vibrate(effect)
    }

    private fun beep() {
        try {
            val t = tone ?: ToneGenerator(AudioManager.STREAM_NOTIFICATION, 35).also { tone = it }
            t.startTone(ToneGenerator.TONE_PROP_ACK, 90)
        } catch (_: RuntimeException) {
            tone = null
        }
    }
}
