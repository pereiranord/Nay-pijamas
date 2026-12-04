package com.pereiranord.ilhadinamica.island

import android.accessibilityservice.AccessibilityService
import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings as SysSettings
import android.widget.Toast
import com.pereiranord.ilhadinamica.MainActivity
import com.pereiranord.ilhadinamica.R
import com.pereiranord.ilhadinamica.data.GestureAction
import com.pereiranord.ilhadinamica.data.Settings
import com.pereiranord.ilhadinamica.data.SliderKind
import com.pereiranord.ilhadinamica.service.IslandAccessibilityService
import com.pereiranord.ilhadinamica.ui.qr.QrActivity
import com.pereiranord.ilhadinamica.util.AppLocale

/** Carries out what a gesture on the island was set to do. */
object IslandActions {

    fun run(ctx: Context, action: GestureAction, current: Ongoing?) {
        when (action) {
            GestureAction.NONE -> Unit
            GestureAction.EXPAND -> IslandController.toggleExpanded()
            GestureAction.OPEN_APP -> openFor(ctx, current)
            GestureAction.PLAY_PAUSE -> MediaTracker.playPause()
            GestureAction.NEXT_TRACK -> MediaTracker.next()
            GestureAction.PREVIOUS_TRACK -> MediaTracker.previous()
            GestureAction.NEXT_CARD -> IslandController.nextCard()
            GestureAction.HIDE -> IslandController.hideFor(15_000)
            GestureAction.FLASHLIGHT -> FlashlightControl.toggle(ctx)
            GestureAction.SCREENSHOT -> global(ctx, if (Build.VERSION.SDK_INT >= 28) AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT else -1)
            GestureAction.LOCK_SCREEN -> global(ctx, if (Build.VERSION.SDK_INT >= 28) AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN else -1)
            GestureAction.NOTIFICATIONS -> global(ctx, AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            GestureAction.QUICK_SETTINGS -> global(ctx, AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
            GestureAction.RECENTS -> global(ctx, AccessibilityService.GLOBAL_ACTION_RECENTS)
            GestureAction.QR_SCANNER -> start(ctx, Intent(ctx, QrActivity::class.java))
            GestureAction.SHORTCUTS -> IslandController.alert(ShortcutsAlert())
            GestureAction.SLIDER -> IslandController.alert(SliderAlert(Settings.sliderKind.get()))
            GestureAction.OPEN_ILHA -> start(ctx, Intent(ctx, MainActivity::class.java))
            GestureAction.LAUNCH_APP -> launchPackage(ctx, Settings.gestureLaunchApp.get())
        }
    }

    fun openFor(ctx: Context, item: Ongoing?) {
        val pi = when (item) {
            is CallOngoing -> item.contentIntent
            is TimerOngoing -> item.contentIntent
            is ProgressOngoing -> item.contentIntent
            is NavigationOngoing -> item.contentIntent
            else -> null
        }
        when {
            pi != null -> send(ctx, pi)
            item is MediaOngoing -> MediaTracker.sessionActivity()?.let { send(ctx, it) } ?: launchPackage(ctx, item.pkg)
            item is ChargingOngoing -> start(ctx, Intent(Intent.ACTION_POWER_USAGE_SUMMARY))
            item is FlashlightOngoing -> FlashlightControl.toggle(ctx)
            item?.pkg != null -> launchPackage(ctx, item.pkg)
        }
        IslandController.setExpanded(false)
    }

    fun launchPackage(ctx: Context, pkg: String?) {
        if (pkg.isNullOrBlank()) return
        val i = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: return
        start(ctx, i)
    }

    fun start(ctx: Context, intent: Intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(intent) }
    }

    /** Sends another app's PendingIntent (open a notification, press one of its buttons). */
    fun send(ctx: Context, pi: PendingIntent, fillIn: Intent? = null) {
        val opts: Bundle? = if (Build.VERSION.SDK_INT >= 34) {
            ActivityOptions.makeBasic().apply {
                @Suppress("DEPRECATION")
                setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
            }.toBundle()
        } else null
        runCatching { pi.send(ctx, 0, fillIn, null, null, null, opts) }
    }

    private fun global(ctx: Context, action: Int) {
        val svc = IslandAccessibilityService.instance
        if (svc == null || action < 0) {
            Toast.makeText(AppLocale.wrap(ctx), R.string.needs_accessibility, Toast.LENGTH_SHORT).show()
            return
        }
        svc.performGlobalAction(action)
    }

    // ---------- sliders ----------

    fun sliderValue(ctx: Context, kind: SliderKind): Float = when (kind) {
        SliderKind.BRIGHTNESS -> SysSettings.System.getInt(ctx.contentResolver, SysSettings.System.SCREEN_BRIGHTNESS, 128) / 255f
        SliderKind.VOLUME -> ctx.getSystemService(AudioManager::class.java).let {
            it.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / it.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        }
        SliderKind.FLASHLIGHT -> FlashlightControl.level(ctx)
    }

    fun setSlider(ctx: Context, kind: SliderKind, value: Float) {
        when (kind) {
            SliderKind.BRIGHTNESS -> if (SysSettings.System.canWrite(ctx)) {
                SysSettings.System.putInt(ctx.contentResolver, SysSettings.System.SCREEN_BRIGHTNESS_MODE, 0)
                SysSettings.System.putInt(ctx.contentResolver, SysSettings.System.SCREEN_BRIGHTNESS, (value * 255).toInt().coerceIn(1, 255))
            }
            SliderKind.VOLUME -> ctx.getSystemService(AudioManager::class.java).let {
                it.setStreamVolume(AudioManager.STREAM_MUSIC, (value * it.getStreamMaxVolume(AudioManager.STREAM_MUSIC)).toInt(), 0)
            }
            SliderKind.FLASHLIGHT -> FlashlightControl.setLevel(ctx, value)
        }
    }
}

object FlashlightControl {
    @Volatile var isTorchOn = false
        private set
    private var registered = false

    private fun cm(ctx: Context) = ctx.getSystemService(CameraManager::class.java)

    private fun ensure(ctx: Context) {
        if (registered) return
        registered = true
        cm(ctx).registerTorchCallback(object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                if (cameraId == SystemMonitor.flashCameraId(cm(ctx))) isTorchOn = enabled
            }
        }, null)
    }

    fun toggle(ctx: Context) {
        ensure(ctx)
        val id = SystemMonitor.flashCameraId(cm(ctx)) ?: return
        runCatching { cm(ctx).setTorchMode(id, !isTorchOn) }
    }

    fun level(ctx: Context): Float {
        ensure(ctx)
        val id = SystemMonitor.flashCameraId(cm(ctx)) ?: return 0f
        if (!isTorchOn) return 0f
        if (Build.VERSION.SDK_INT < 33) return 1f
        val c = cm(ctx)
        val max = c.getCameraCharacteristics(id).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
        return runCatching { c.getTorchStrengthLevel(id).toFloat() / max }.getOrDefault(1f)
    }

    fun setLevel(ctx: Context, v: Float) {
        ensure(ctx)
        val c = cm(ctx)
        val id = SystemMonitor.flashCameraId(c) ?: return
        if (v <= 0.02f) { runCatching { c.setTorchMode(id, false) }; return }
        if (Build.VERSION.SDK_INT >= 33) {
            val max = c.getCameraCharacteristics(id).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
            if (max > 1) { runCatching { c.turnOnTorchWithStrengthLevel(id, (v * max).toInt().coerceIn(1, max)) }; return }
        }
        runCatching { c.setTorchMode(id, true) }
    }
}
