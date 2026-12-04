package com.pereiranord.ilhadinamica.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings as SysSettings
import com.pereiranord.ilhadinamica.service.IslandAccessibilityService
import com.pereiranord.ilhadinamica.service.NotificationListener

/** Status of every permission the app can use, and how to open the screen that grants it. */
object Perms {
    fun overlay(ctx: Context) = SysSettings.canDrawOverlays(ctx)
    fun notificationAccess(ctx: Context) = NotificationListener.isEnabled(ctx)
    fun accessibility(ctx: Context) = IslandAccessibilityService.isEnabled(ctx)
    fun batteryUnrestricted(ctx: Context) = ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)
    fun writeSettings(ctx: Context) = SysSettings.System.canWrite(ctx)
    fun postNotifications(ctx: Context) = Build.VERSION.SDK_INT < 33 || granted(ctx, Manifest.permission.POST_NOTIFICATIONS)
    fun bluetooth(ctx: Context) = Build.VERSION.SDK_INT < 31 || granted(ctx, Manifest.permission.BLUETOOTH_CONNECT)
    fun camera(ctx: Context) = granted(ctx, Manifest.permission.CAMERA)
    fun secureSettings(ctx: Context) = HeadsUp.canChange(ctx)

    fun granted(ctx: Context, p: String) = ctx.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

    fun overlayIntent(ctx: Context) = Intent(SysSettings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}"))

    fun notificationAccessIntent(ctx: Context): Intent =
        if (Build.VERSION.SDK_INT >= 30) Intent(SysSettings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(SysSettings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, android.content.ComponentName(ctx, NotificationListener::class.java).flattenToString())
        else Intent(SysSettings.ACTION_NOTIFICATION_LISTENER_SETTINGS)

    fun accessibilityIntent(ctx: Context): Intent {
        val i = Intent(SysSettings.ACTION_ACCESSIBILITY_SETTINGS)
        // opens our entry directly on many phones
        val comp = android.content.ComponentName(ctx, IslandAccessibilityService::class.java).flattenToString()
        i.putExtra(":settings:fragment_args_key", comp)
        i.putExtra(":settings:show_fragment_args", android.os.Bundle().apply { putString(":settings:fragment_args_key", comp) })
        return i
    }

    /** Opens the list where the user can exempt the app from battery optimization (no special permission needed). */
    fun batteryIntent(): Intent = Intent(SysSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)

    fun appDetailsIntent(ctx: Context) = Intent(SysSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))

    fun writeSettingsIntent(ctx: Context) = Intent(SysSettings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${ctx.packageName}"))

    fun start(ctx: Context, i: Intent) {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(i) }.onFailure {
            runCatching { ctx.startActivity(appDetailsIntent(ctx).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }
}
