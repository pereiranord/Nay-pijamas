package com.pereiranord.ilhadinamica.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.os.Build
import android.os.IBinder
import android.provider.Settings as SysSettings
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.pereiranord.ilhadinamica.MainActivity
import com.pereiranord.ilhadinamica.R
import com.pereiranord.ilhadinamica.data.Prefs
import com.pereiranord.ilhadinamica.data.Settings
import com.pereiranord.ilhadinamica.island.IslandRuntime
import com.pereiranord.ilhadinamica.util.AppLocale

/** Keeps the island on screen with "display over other apps" when the accessibility service is not on. */
class IslandOverlayService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Prefs.init(this)
        if (IslandAccessibilityService.instance != null || !SysSettings.canDrawOverlays(this) || !Settings.enabled.get()) {
            stopSelf()
            return START_NOT_STICKY
        }
        startInForeground()
        IslandRuntime.start(this, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
        return START_STICKY
    }

    private fun startInForeground() {
        val ctx = AppLocale.wrap(this)
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, ctx.getString(R.string.fg_channel), NotificationManager.IMPORTANCE_MIN).apply {
                    setShowBadge(false)
                    description = ctx.getString(R.string.fg_channel_desc)
                }
            )
        }
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n: Notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_island)
            .setContentTitle(ctx.getString(R.string.fg_title))
            .setContentText(ctx.getString(R.string.fg_text))
            .setContentIntent(open)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, ID, n, type)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        IslandRuntime.onConfigurationChanged(newConfig)
    }

    override fun onDestroy() {
        if (!IslandRuntime.viaAccessibility) IslandRuntime.stop(this)
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "island_running"
        private const val ID = 7

        fun startIfAllowed(context: Context) {
            Prefs.init(context)
            if (!Settings.enabled.get() || IslandAccessibilityService.instance != null || !SysSettings.canDrawOverlays(context)) return
            runCatching {
                val i = Intent(context, IslandOverlayService::class.java)
                if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(i) else context.startService(i)
            }
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, IslandOverlayService::class.java)) }
        }
    }
}
