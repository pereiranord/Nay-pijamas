package com.pereira.music.download

import android.content.Intent
import android.os.Build
import android.os.Environment
import android.util.Log
import androidx.core.content.ContextCompat
import com.pereira.music.App
import com.pereira.music.core.DownloadOptions
import com.pereira.music.core.YtDlpArgs
import com.pereira.music.data.DownloadRecord
import com.pereira.music.data.OnlineTrack
import com.pereira.music.tags.EnrichOptions
import com.pereira.music.tags.TagIO
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

enum class DlStatus { QUEUED, RUNNING, ENRICHING, DONE, FAILED, CANCELED }

data class DownloadTask(
    val id: String,
    val track: OnlineTrack,
    val options: DownloadOptions,
    val status: DlStatus = DlStatus.QUEUED,
    val progress: Float = 0f,
    val stage: String = "Na fila",
    val path: String? = null,
    val error: String? = null,
)

/**
 * Fila de downloads, um por vez: o YouTube limita conexoes paralelas e o
 * Python embutido e pesado. O servico em primeiro plano so mantem o processo
 * vivo e mostra a notificacao; o trabalho fica aqui.
 */
class DownloadQueue(private val app: App) {
    private val _tasks = MutableStateFlow<List<DownloadTask>>(emptyList())
    val tasks: StateFlow<List<DownloadTask>> = _tasks

    private val channel = Channel<String>(Channel.UNLIMITED)
    private var worker: Job? = null

    val active: Boolean get() = _tasks.value.any { it.status == DlStatus.QUEUED || it.status == DlStatus.RUNNING || it.status == DlStatus.ENRICHING }

    fun musicDir(custom: String): File =
        (if (custom.isNotBlank()) File(custom) else File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "Pereira Music")).apply { mkdirs() }

    fun clipsDir(): File = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "Pereira Music").apply { mkdirs() }

    /** Clipe salvo junto com a faixa: mesmo nome, outra pasta (Android so aceita video em Movies). */
    fun clipFor(audioPath: String): File? {
        val f = File(clipsDir(), File(audioPath).nameWithoutExtension + ".mp4")
        return f.takeIf { it.exists() }
    }

    fun enqueue(track: OnlineTrack, options: DownloadOptions) {
        if (_tasks.value.any { it.track.videoId == track.videoId && it.status in setOf(DlStatus.QUEUED, DlStatus.RUNNING, DlStatus.ENRICHING) }) return
        val t = DownloadTask(UUID.randomUUID().toString(), track, options)
        _tasks.update { it + t }
        persist(t)
        ensureWorker()
        channel.trySend(t.id)
        startService()
    }

    fun cancel(id: String) {
        app.ytdl.cancel(id)
        set(id) { it.copy(status = DlStatus.CANCELED, stage = "Cancelado") }
    }

    fun retry(id: String) {
        val t = _tasks.value.firstOrNull { it.id == id } ?: return
        set(id) { it.copy(status = DlStatus.QUEUED, progress = 0f, stage = "Na fila", error = null) }
        ensureWorker(); channel.trySend(t.id); startService()
    }

    fun clearFinished() {
        _tasks.update { list -> list.filter { it.status == DlStatus.QUEUED || it.status == DlStatus.RUNNING || it.status == DlStatus.ENRICHING } }
        app.scope.launch { app.db.dao().clearFinishedDownloads() }
    }

    private fun startService() {
        val i = Intent(app, DownloadService::class.java)
        runCatching { ContextCompat.startForegroundService(app, i) }
            .onFailure { Log.w(App.TAG, "servico de download nao iniciou", it) }
    }

    private fun ensureWorker() {
        if (worker?.isActive == true) return
        worker = app.scope.launch(Dispatchers.IO) {
            for (id in channel) {
                val t = _tasks.value.firstOrNull { it.id == id } ?: continue
                if (t.status != DlStatus.QUEUED) continue
                run(t)
            }
        }
    }

    private suspend fun run(t: DownloadTask) {
        val settings = app.prefs.current()
        val work = File(app.cacheDir, "dl/${t.id}").apply { deleteRecursively(); mkdirs() }
        try {
            set(t.id) { it.copy(status = DlStatus.RUNNING, stage = "Baixando audio") }
            val out = app.ytdl.execute(t.track.url, YtDlpArgs.audio(t.options, work.absolutePath), t.id) { p, _, _ ->
                set(t.id) { it.copy(progress = (p / 100f).coerceIn(0f, 1f) * (if (t.options.withVideo) 0.5f else 0.9f)) }
            }
            val audio = YtDlpArgs.pathFromOutput(out)?.let { File(it) }?.takeIf { it.exists() }
                ?: work.listFiles()?.firstOrNull { it.extension.lowercase() in TagIO.writable }
                ?: throw IllegalStateException("arquivo final nao encontrado")

            var clip: File? = null
            if (t.options.withVideo) {
                set(t.id) { it.copy(stage = "Baixando clipe") }
                val vdir = File(work, "video").apply { mkdirs() }
                val vout = app.ytdl.execute(t.track.url, YtDlpArgs.video(t.options, vdir.absolutePath), t.id + "v") { p, _, _ ->
                    set(t.id) { it.copy(progress = 0.5f + (p / 100f).coerceIn(0f, 1f) * 0.4f) }
                }
                clip = YtDlpArgs.pathFromOutput(vout)?.let { File(it) }?.takeIf { it.exists() }
            }

            if (t.options.enrichMetadata || t.options.embedLyrics) {
                set(t.id) { it.copy(status = DlStatus.ENRICHING, stage = "Capa, metadados e letra", progress = 0.92f) }
                runCatching {
                    app.enricher.enrich(
                        audio,
                        EnrichOptions(
                            metadata = t.options.enrichMetadata, cover = t.options.enrichMetadata,
                            lyrics = t.options.embedLyrics, saveLrcFile = false, overwrite = true,
                        ),
                        // artista ja limpo pela busca ("Scorpions", nao "ScorpionsVEVO")
                        channel = t.track.artist,
                    )
                }.onFailure { Log.w(App.TAG, "enriquecimento falhou; o audio fica com as tags do YouTube", it) }
            }

            // nome final a partir das tags ja corrigidas
            val tags = runCatching { TagIO.read(audio) }.getOrNull()
            val base = safeName(listOfNotNull(tags?.artist?.ifBlank { null } ?: t.track.artist, tags?.title?.ifBlank { null } ?: t.track.title).joinToString(" - "))
            val destDir = musicDir(settings.downloadDir)
            val dest = uniqueFile(destDir, base, audio.extension)
            audio.copyTo(dest, overwrite = false)
            val lyricsText = tags?.lyrics.orEmpty()
            if (t.options.saveLrcFile && lyricsText.isNotBlank()) {
                // .lrc nao e midia: sem acesso total o Android recusa na pasta Music.
                // A letra ja esta embutida; perder o sidecar nao pode falhar o download.
                runCatching { File(destDir, dest.nameWithoutExtension + ".lrc").writeText(lyricsText) }
                    .onFailure { Log.w(App.TAG, "sem permissao para gravar .lrc", it) }
            }
            clip?.copyTo(File(clipsDir(), dest.nameWithoutExtension + ".mp4"), overwrite = true)
            app.library.scanFile(dest.absolutePath)
            clip?.let { app.library.scanFile(File(clipsDir(), dest.nameWithoutExtension + ".mp4").absolutePath) }
            set(t.id) { it.copy(status = DlStatus.DONE, progress = 1f, stage = "Pronto", path = dest.absolutePath) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val canceled = _tasks.value.firstOrNull { it.id == t.id }?.status == DlStatus.CANCELED
            if (!canceled) {
                Log.e(App.TAG, "download falhou: ${t.track.title}", e)
                set(t.id) { it.copy(status = DlStatus.FAILED, stage = "Falhou", error = friendly(e)) }
            }
        } finally {
            work.deleteRecursively()
        }
    }

    private fun friendly(e: Exception): String {
        val m = e.message.orEmpty()
        return when {
            "Sign in to confirm" in m || "bot" in m -> "O YouTube pediu verificacao. Atualize o yt-dlp nas configuracoes e tente de novo."
            "Video unavailable" in m -> "Video indisponivel no YouTube"
            "Unable to download" in m || "timed out" in m || "resolve host" in m -> "Sem conexao: tente de novo"
            "nsig" in m || "Requested format" in m -> "O YouTube mudou o site. Atualize o yt-dlp em Configuracoes > Downloads."
            else -> m.take(180)
        }
    }

    private fun safeName(s: String) = s.replace(Regex("""[\\/:*?"<>|]"""), "_").trim().take(150).ifBlank { "faixa" }

    private fun uniqueFile(dir: File, base: String, ext: String): File {
        var f = File(dir, "$base.$ext")
        var n = 2
        while (f.exists()) { f = File(dir, "$base ($n).$ext"); n++ }
        return f
    }

    private fun set(id: String, f: (DownloadTask) -> DownloadTask) {
        var changed: DownloadTask? = null
        _tasks.update { list -> list.map { if (it.id == id) f(it).also { n -> changed = n } else it } }
        changed?.let { if (it.status != DlStatus.RUNNING || it.progress == 0f) persist(it) }
    }

    private fun persist(t: DownloadTask) = app.scope.launch {
        app.db.dao().upsertDownload(
            DownloadRecord(t.id, t.track.videoId, t.track.title, t.track.artist, t.track.thumbnail, t.status.name.lowercase(), t.path, t.error, System.currentTimeMillis()),
        )
    }

    companion object {
        val isAtLeastO = Build.VERSION.SDK_INT >= 26
    }
}
