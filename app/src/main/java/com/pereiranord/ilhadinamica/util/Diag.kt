package com.pereiranord.ilhadinamica.util

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Small local diary of what the island did and of crashes, shown in Settings > Diagnostics so the user can copy it
 * and send it if something goes wrong. Kept only on the phone, never sent anywhere.
 */
object Diag {
    private const val MAX = 120
    private val lines = ArrayDeque<String>()
    private var crashFile: File? = null
    private val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    fun init(ctx: Context) {
        if (crashFile != null) return
        crashFile = File(ctx.filesDir, "last-crash.txt")
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            runCatching {
                crashFile?.writeText("${Date()}\nthread=${t.name}\n${Log.getStackTraceString(e)}\n\n--- log ---\n${dump()}")
            }
            previous?.uncaughtException(t, e)
        }
    }

    @Synchronized fun log(msg: String) {
        Log.d("Ilha", msg)
        lines.addLast("${fmt.format(Date())} $msg")
        while (lines.size > MAX) lines.removeFirst()
    }

    fun error(where: String, e: Throwable) = log("ERRO $where: ${e.javaClass.simpleName}: ${e.message}\n${Log.getStackTraceString(e).lines().take(6).joinToString("\n")}")

    @Synchronized fun dump(): String = lines.joinToString("\n")

    fun lastCrash(): String? = crashFile?.takeIf { it.exists() }?.readText()
    fun clearCrash() { crashFile?.delete() }

    inline fun <T> guard(where: String, block: () -> T): T? = try { block() } catch (e: Throwable) { error(where, e); null }
}
