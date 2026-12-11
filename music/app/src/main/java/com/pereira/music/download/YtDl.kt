package com.pereira.music.download

import android.content.Context
import com.pereira.music.App
import com.pereira.music.core.YtTitle
import com.pereira.music.data.OnlineTrack
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * yt-dlp embutido (Python + ffmpeg dentro do APK). O YouTube muda o site a
 * cada poucas semanas; por isso o yt-dlp e atualizado de dentro do app, sem
 * precisar de APK novo.
 */
class YtDl(private val context: Context) {
    @Volatile var ready = false
        private set
    @Volatile var initError: String? = null
        private set
    private val initLock = Mutex()

    suspend fun init() = initLock.withLock {
        if (ready) return@withLock
        withContext(Dispatchers.IO) {
            try {
                YoutubeDL.getInstance().init(context)
                FFmpeg.getInstance().init(context)
                ready = true
                initError = null
            } catch (e: Exception) {
                initError = e.message ?: e.javaClass.simpleName
                throw e
            }
        }
    }

    private suspend fun ensure() { if (!ready) init() }

    fun version(): String = runCatching { YoutubeDL.getInstance().versionName(context) ?: YoutubeDL.getInstance().version(context) }.getOrNull() ?: "?"

    suspend fun search(query: String, musicOnly: Boolean): List<OnlineTrack> = withContext(Dispatchers.IO) {
        ensure()
        val url = com.pereira.music.core.YtDlpArgs.searchUrl(query, musicOnly)
        val req = YoutubeDLRequest(url).apply {
            addOption("--flat-playlist"); addOption("-J"); addOption("--playlist-end", 25)
        }
        val out = YoutubeDL.getInstance().execute(req, null, null).out
        val entries = JSONObject(out).optJSONArray("entries") ?: return@withContext emptyList()
        (0 until entries.length()).mapNotNull { i ->
            val e = entries.optJSONObject(i) ?: return@mapNotNull null
            val id = e.optString("id").takeIf { it.length == 11 } ?: return@mapNotNull null
            val channel = e.optString("channel").ifBlank { e.optString("uploader") }
            val artists = e.optJSONArray("artists")?.let { a -> (0 until a.length()).joinToString(", ") { a.optString(it) } }.orEmpty()
            val parsed = YtTitle.parse(e.optString("title"), channel)
            OnlineTrack(
                videoId = id,
                title = if (artists.isNotBlank()) YtTitle.clean(e.optString("title")) else parsed.title,
                artist = artists.ifBlank { parsed.artist },
                durationMs = (e.optDouble("duration", 0.0) * 1000).toLong(),
                thumbnail = bestThumb(e, id),
            )
        }
    }

    private fun bestThumb(e: JSONObject, id: String): String {
        val arr = e.optJSONArray("thumbnails")
        val last = arr?.optJSONObject(arr.length() - 1)?.optString("url").orEmpty()
        // capa do YouTube Music (lh3) ja vem quadrada; a do video vem 16:9
        return if (last.contains("googleusercontent")) last.replace(Regex("=w\\d+-h\\d+.*$"), "=w544-h544-l90-rj")
        else "https://i.ytimg.com/vi/$id/mqdefault.jpg"
    }

    /** URL direta do audio para tocar sem baixar. Expira em algumas horas. */
    suspend fun streamUrl(videoId: String): String = withContext(Dispatchers.IO) {
        ensure()
        val req = YoutubeDLRequest("https://www.youtube.com/watch?v=$videoId").apply {
            addOption("-f", "bestaudio[ext=m4a]/bestaudio")
            addOption("-g")
            addOption("--no-playlist")
        }
        YoutubeDL.getInstance().execute(req, null, null).out.lineSequence().map { it.trim() }.firstOrNull { it.startsWith("http") }
            ?: throw IllegalStateException("o YouTube nao devolveu link de audio")
    }

    data class LinkInfo(val tracks: List<OnlineTrack>, val isPlaylist: Boolean, val title: String)

    /** Link compartilhado (video, musica ou playlist). */
    suspend fun resolve(url: String): LinkInfo = withContext(Dispatchers.IO) {
        ensure()
        val req = YoutubeDLRequest(url).apply { addOption("--flat-playlist"); addOption("-J") }
        val o = JSONObject(YoutubeDL.getInstance().execute(req, null, null).out)
        val entries = o.optJSONArray("entries")
        if (entries != null) {
            val list = (0 until entries.length()).mapNotNull { entries.optJSONObject(it) }.mapNotNull { e ->
                val id = e.optString("id").takeIf { it.length == 11 } ?: return@mapNotNull null
                val p = YtTitle.parse(e.optString("title"), e.optString("channel").ifBlank { e.optString("uploader") })
                OnlineTrack(id, p.title, p.artist, (e.optDouble("duration", 0.0) * 1000).toLong(), bestThumb(e, id))
            }
            LinkInfo(list, true, o.optString("title"))
        } else {
            val id = o.optString("id")
            val channel = o.optString("channel").ifBlank { o.optString("uploader") }
            val title = o.optString("track").ifBlank { o.optString("title") }
            val artist = o.optString("artist").ifBlank { YtTitle.parse(o.optString("title"), channel).artist }
            LinkInfo(listOf(OnlineTrack(id, YtTitle.clean(title), artist, (o.optDouble("duration", 0.0) * 1000).toLong(), bestThumb(o, id))), false, title)
        }
    }

    suspend fun execute(url: String, args: List<String>, processId: String, onProgress: (Float, Long, String) -> Unit): String =
        withContext(Dispatchers.IO) {
            ensure()
            val req = YoutubeDLRequest(url)
            req.addCommands(args)
            val resp = YoutubeDL.getInstance().execute(req, processId) { p, eta, line -> onProgress(p, eta, line) }
            if (resp.exitCode != 0) throw IllegalStateException(resp.err.lines().lastOrNull { it.isNotBlank() } ?: "yt-dlp saiu com ${resp.exitCode}")
            resp.out
        }

    fun cancel(processId: String) = YoutubeDL.getInstance().destroyProcessById(processId)

    /** Retorna true se baixou versao nova. */
    suspend fun update(nightly: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        ensure()
        val ch = if (nightly) YoutubeDL.UpdateChannel._NIGHTLY else YoutubeDL.UpdateChannel._STABLE
        YoutubeDL.getInstance().updateYoutubeDL(context, ch) == YoutubeDL.UpdateStatus.DONE
    }

    companion object {
        fun from(app: App) = app.ytdl
    }
}
