package com.pereiranord.ilhadinamica.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings as SysSettings
import com.pereiranord.ilhadinamica.data.Settings

/**
 * "Hide the system pop-ups": turns off Android's heads-up notifications while the island shows them instead.
 * Needs WRITE_SECURE_SETTINGS, which only a computer can grant (adb), once:
 *   adb shell pm grant com.pereiranord.ilhadinamica android.permission.WRITE_SECURE_SETTINGS
 */
object HeadsUp {
    private const val KEY = "heads_up_notifications_enabled"

    fun canChange(ctx: Context) =
        ctx.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    fun apply(ctx: Context) {
        if (!canChange(ctx)) return
        runCatching { SysSettings.Global.putInt(ctx.contentResolver, KEY, if (Settings.hideSystemHeadsUp.get()) 0 else 1) }
    }

    fun restore(ctx: Context) {
        if (!canChange(ctx) || !Settings.hideSystemHeadsUp.get()) return
        runCatching { SysSettings.Global.putInt(ctx.contentResolver, KEY, 1) }
    }
}
