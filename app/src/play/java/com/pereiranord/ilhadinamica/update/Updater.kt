package com.pereiranord.ilhadinamica.update

import android.content.Context
import java.io.File

/** Play Store version: updates come from the store, so the app has no updater and no internet access at all. */
object Updater {
    const val supported = false
    suspend fun checkIfDue(ctx: Context): UpdateInfo? = null
    suspend fun releases(ctx: Context, force: Boolean = false): List<UpdateInfo> = emptyList()
    suspend fun download(ctx: Context, info: UpdateInfo, progress: (Float) -> Unit): File? = null
    fun install(ctx: Context, file: File): Boolean = false
}
