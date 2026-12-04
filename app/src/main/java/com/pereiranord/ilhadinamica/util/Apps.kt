package com.pereiranord.ilhadinamica.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import com.pereiranord.ilhadinamica.service.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AppInfo(val pkg: String, val label: String, val icon: Bitmap?)

/** Apps with a launcher icon, for the pickers. Loaded off the main thread and cached. */
object Apps {
    @Volatile private var cache: List<AppInfo>? = null

    suspend fun launchable(ctx: Context): List<AppInfo> = cache ?: withContext(Dispatchers.IO) {
        val pm = ctx.packageManager
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(i, 0)
            .asSequence()
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName != ctx.packageName }
            .map { ai -> AppInfo(ai.packageName, pm.getApplicationLabel(ai).toString(), runCatching { pm.getApplicationIcon(ai).toBitmap(96) }.getOrNull()) }
            .sortedBy { it.label.lowercase() }
            .toList()
            .also { cache = it }
    }

    fun label(ctx: Context, pkg: String): String =
        runCatching { ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)

    fun icon(ctx: Context, pkg: String): Bitmap? = runCatching { ctx.packageManager.getApplicationIcon(pkg).toBitmap(96) }.getOrNull()
}
