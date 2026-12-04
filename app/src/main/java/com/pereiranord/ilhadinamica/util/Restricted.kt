package com.pereiranord.ilhadinamica.util

import android.app.AppOpsManager
import android.content.Context
import android.os.Build
import android.os.Process

/**
 * Android 13+ "restricted settings": for apps installed from a file (not from a store), Android greys out
 * notification access and accessibility until the user allows it once in App info > ⋮ > Allow restricted settings.
 * Apps installed from the Play Store never see this.
 */
object Restricted {
    private const val OP = "android:access_restricted_settings"

    /** true = allowed, false = still blocked, null = this phone does not say. */
    fun allowed(ctx: Context): Boolean? {
        if (Build.VERSION.SDK_INT < 33) return true
        return runCatching {
            val ops = ctx.getSystemService(AppOpsManager::class.java)
            ops.unsafeCheckOpNoThrow(OP, Process.myUid(), ctx.packageName) == AppOpsManager.MODE_ALLOWED
        }.getOrNull()
    }

    fun fromStore(ctx: Context): Boolean = runCatching {
        val pm = ctx.packageManager
        val installer = if (Build.VERSION.SDK_INT >= 30) pm.getInstallSourceInfo(ctx.packageName).installingPackageName
        else @Suppress("DEPRECATION") pm.getInstallerPackageName(ctx.packageName)
        installer == "com.android.vending"
    }.getOrDefault(false)

    /** Whether to show the one-time guide before opening notification access / accessibility. */
    fun needsGuide(ctx: Context): Boolean =
        Build.VERSION.SDK_INT >= 33 && !fromStore(ctx) && allowed(ctx) != true
}
