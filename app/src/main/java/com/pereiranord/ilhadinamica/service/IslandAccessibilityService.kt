package com.pereiranord.ilhadinamica.service

import android.accessibilityservice.AccessibilityService
import android.content.res.Configuration
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import com.pereiranord.ilhadinamica.data.Prefs
import com.pereiranord.ilhadinamica.island.IslandRuntime

/**
 * Optional "advanced mode". Used only to draw the island above the status bar and on the lock screen, to know
 * which app is in front (so the island can hide in the apps the user picked) and for the gesture actions the user
 * chooses (screenshot, lock screen, open notifications). It does not read screen content.
 */
class IslandAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        Prefs.init(this)
        instance = this
        IslandOverlayService.stop(this)
        IslandRuntime.start(this, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString() ?: return
            // ignore the system UI (shade, keyboard) so the island does not think the app changed
            if (pkg == "com.android.systemui" || event.className?.contains("InputMethod") == true) return
            IslandRuntime.onForegroundApp(pkg)
        }
    }

    override fun onInterrupt() = Unit

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        IslandRuntime.onConfigurationChanged(newConfig)
    }

    override fun onDestroy() {
        if (IslandRuntime.viaAccessibility) IslandRuntime.stop(this)
        instance = null
        super.onDestroy()
        // fall back to the overlay window when the user turns the accessibility service off
        IslandOverlayService.startIfAllowed(applicationContext)
    }

    companion object {
        @Volatile var instance: IslandAccessibilityService? = null
            private set

        fun isEnabled(context: android.content.Context): Boolean {
            val flat = android.provider.Settings.Secure.getString(context.contentResolver, android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
            val me = android.content.ComponentName(context, IslandAccessibilityService::class.java)
            return flat.split(":").any { android.content.ComponentName.unflattenFromString(it) == me }
        }
    }
}
