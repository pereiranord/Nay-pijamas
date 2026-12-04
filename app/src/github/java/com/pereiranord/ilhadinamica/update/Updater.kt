package com.pereiranord.ilhadinamica.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings as SysSettings
import com.pereiranord.ilhadinamica.BuildConfig
import com.pereiranord.ilhadinamica.data.Settings
import com.pereiranord.ilhadinamica.util.AppLocale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * GitHub version only: reads the public releases of the project on GitHub, downloads the APK the user chose and
 * hands it to Android's installer. This is the only thing in the app that uses the internet; it sends nothing
 * about the user (a plain anonymous request for the releases list).
 */
object Updater {
    const val supported = true
    private const val CHECK_EVERY_S = 12 * 3600

    private val api get() = "https://api.github.com/repos/${BuildConfig.UPDATE_REPO}/releases?per_page=30"

    suspend fun checkIfDue(ctx: Context): UpdateInfo? {
        if (!Settings.autoCheckUpdates.get()) return null
        val now = (System.currentTimeMillis() / 1000).toInt()
        val fresh = now - Settings.lastUpdateCheck.get() < CHECK_EVERY_S
        val list = releases(ctx, force = !fresh)
        return list.firstOrNull()?.takeIf { ReleaseNotes.newer(it.version, BuildConfig.VERSION_NAME) }
    }

    /** All releases of this app, newest first, notes in the app's language. Cached between checks. */
    suspend fun releases(ctx: Context, force: Boolean = false): List<UpdateInfo> = withContext(Dispatchers.IO) {
        val json = if (force || Settings.updateCache.get().isBlank()) {
            runCatching { fetch(api) }.getOrNull()?.also {
                Settings.updateCache.set(it)
                Settings.lastUpdateCheck.set((System.currentTimeMillis() / 1000).toInt())
            } ?: Settings.updateCache.get()
        } else Settings.updateCache.get()
        if (json.isBlank()) return@withContext emptyList()
        val lang = AppLocale.current(ctx)
        runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { arr.getJSONObject(it) }
                .filter { !it.optBoolean("draft") && !it.optBoolean("prerelease") && it.optString("tag_name").startsWith(BuildConfig.UPDATE_TAG_PREFIX) }
                .map { r ->
                    val assets = r.optJSONArray("assets") ?: JSONArray()
                    val apks = (0 until assets.length()).map { assets.getJSONObject(it) }.filter { it.optString("name").endsWith(".apk") }
                    val apk = apks.firstOrNull { it.optString("name").contains("github") } ?: apks.firstOrNull()
                    UpdateInfo(
                        version = r.getString("tag_name").removePrefix(BuildConfig.UPDATE_TAG_PREFIX),
                        notes = ReleaseNotes.localized(r.optString("body"), lang),
                        apkUrl = apk?.optString("browser_download_url"),
                        apkSize = apk?.optLong("size") ?: 0L,
                        publishedAt = r.optString("published_at").take(10),
                    )
                }
                .sortedWith { a, b -> if (ReleaseNotes.newer(a.version, b.version)) -1 else if (a.version == b.version) 0 else 1 }
        }.getOrDefault(emptyList())
    }

    private fun fetch(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.setRequestProperty("Accept", "application/vnd.github+json")
        c.setRequestProperty("User-Agent", "IlhaDinamica-Updater")
        c.connectTimeout = 15_000; c.readTimeout = 20_000
        try {
            if (c.responseCode !in 200..299) error("HTTP ${c.responseCode}")
            return c.inputStream.use { it.readBytes().decodeToString() }
        } finally { c.disconnect() }
    }

    suspend fun download(ctx: Context, info: UpdateInfo, progress: (Float) -> Unit): File? = withContext(Dispatchers.IO) {
        val url = info.apkUrl ?: return@withContext null
        runCatching {
            val dir = File(ctx.cacheDir, "updates").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
            val out = File(dir, "ilha-dinamica-${info.version}.apk")
            var conn = URL(url).openConnection() as HttpURLConnection
            conn.setRequestProperty("User-Agent", "IlhaDinamica-Updater")
            conn.instanceFollowRedirects = true
            conn.connectTimeout = 15_000; conn.readTimeout = 30_000
            // GitHub sends assets through a redirect to another host
            var hops = 0
            while (conn.responseCode in 300..399 && hops++ < 5) {
                val next = conn.getHeaderField("Location"); conn.disconnect()
                conn = URL(next).openConnection() as HttpURLConnection
                conn.setRequestProperty("User-Agent", "IlhaDinamica-Updater")
            }
            val total = conn.contentLengthLong.takeIf { it > 0 } ?: info.apkSize
            conn.inputStream.use { input ->
                out.outputStream().use { o ->
                    val buf = ByteArray(64 * 1024); var done = 0L
                    while (true) {
                        val n = input.read(buf); if (n < 0) break
                        o.write(buf, 0, n); done += n
                        if (total > 0) progress((done.toFloat() / total).coerceIn(0f, 1f))
                    }
                }
            }
            conn.disconnect()
            out
        }.getOrNull()
    }

    /** Asks Android to install the file. Returns false when the user still has to allow installs from this app. */
    fun install(ctx: Context, file: File): Boolean {
        if (Build.VERSION.SDK_INT >= 26 && !ctx.packageManager.canRequestPackageInstalls()) {
            ctx.startActivity(Intent(SysSettings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return false
        }
        val installer = ctx.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        params.setAppPackageName(ctx.packageName)
        if (Build.VERSION.SDK_INT >= 31) params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        val id = installer.createSession(params)
        installer.openSession(id).use { s ->
            s.openWrite("app.apk", 0, file.length()).use { out -> file.inputStream().use { it.copyTo(out) }; s.fsync(out) }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            val pi = PendingIntent.getBroadcast(ctx, id, Intent(ctx, InstallReceiver::class.java), flags)
            s.commit(pi.intentSender)
        }
        return true
    }
}

/** Receives the installer's answer; when Android needs the user to confirm, shows its dialog. */
class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -999)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirm = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                else intent.getParcelableExtra(Intent.EXTRA_INTENT)
                confirm?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)?.let { runCatching { context.startActivity(it) } }
            }
        }
    }
}
