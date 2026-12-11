package com.pereira.music.update

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.pereira.music.App
import com.pereira.music.BuildConfig
import com.pereira.music.core.AppVersion
import com.pereira.music.core.ReleaseInfo
import com.pereira.music.core.UpdatePicker
import com.pereira.music.data.getText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import java.io.File

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val release: ReleaseInfo) : UpdateState
    data class Downloading(val release: ReleaseInfo, val progress: Float) : UpdateState
    data class ReadyToInstall(val release: ReleaseInfo, val file: File) : UpdateState
    data class Failed(val message: String) : UpdateState
}

/**
 * Atualizacao pelas Releases do GitHub. O repositorio tem releases de outro
 * projeto tambem; so contam as com tag `music-v*` e APK anexado.
 */
class Updater(private val app: App) {
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state

    val current: AppVersion = AppVersion.parse(BuildConfig.VERSION_NAME) ?: AppVersion(0, 0, 0)

    suspend fun check(): UpdateState = withContext(Dispatchers.IO) {
        _state.value = UpdateState.Checking
        val result = runCatching {
            val body = app.http.getText(
                "https://api.github.com/repos/${BuildConfig.UPDATE_REPO}/releases?per_page=40",
                mapOf("Accept" to "application/vnd.github+json"),
            ) ?: "[]"
            val arr = JSONArray(body)
            val list = (0 until arr.length()).map { arr.getJSONObject(it) }.filter { !it.optBoolean("draft") }.map { r ->
                val assets = r.optJSONArray("assets") ?: JSONArray()
                val apk = (0 until assets.length()).map { assets.getJSONObject(it) }.firstOrNull { it.optString("name").endsWith(".apk") }
                ReleaseInfo(r.optString("tag_name"), r.optString("name"), r.optString("body"), apk?.optString("browser_download_url"), apk?.optLong("size") ?: 0)
            }
            UpdatePicker.newest(current, list)?.let { UpdateState.Available(it) } ?: UpdateState.UpToDate
        }.getOrElse { UpdateState.Failed("Nao consegui falar com o GitHub: ${it.message}") }
        _state.value = result
        result
    }

    suspend fun download(release: ReleaseInfo) = withContext(Dispatchers.IO) {
        val url = release.apkUrl ?: return@withContext
        val dir = File(app.cacheDir, "updates").apply { deleteRecursively(); mkdirs() }
        val file = File(dir, "pereira-music-${release.tag}.apk")
        try {
            app.http.newCall(Request.Builder().url(url).build()).execute().use { r ->
                if (!r.isSuccessful) throw IllegalStateException("HTTP ${r.code}")
                val body = r.body ?: throw IllegalStateException("resposta vazia")
                val total = body.contentLength().takeIf { it > 0 } ?: release.apkSize
                body.byteStream().use { input ->
                    file.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        var read = 0L
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            read += n
                            if (total > 0) _state.value = UpdateState.Downloading(release, read.toFloat() / total)
                        }
                    }
                }
            }
            _state.value = UpdateState.ReadyToInstall(release, file)
        } catch (e: Exception) {
            file.delete()
            _state.value = UpdateState.Failed("Download da atualizacao falhou: ${e.message}")
        }
    }

    fun canInstall(): Boolean = Build.VERSION.SDK_INT < 26 || app.packageManager.canRequestPackageInstalls()

    fun installPermissionIntent(): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${app.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun installIntent(file: File): Intent {
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.files", file)
        return Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
