package com.pereira.music.lyrics

import android.util.Base64
import com.pereira.music.core.Candidate
import com.pereira.music.core.CandidateScore
import com.pereira.music.core.Lrc
import com.pereira.music.core.LyricsCleaner
import com.pereira.music.core.Lyrics
import com.pereira.music.core.Yrc
import com.pereira.music.data.enc
import com.pereira.music.data.getText
import okhttp3.OkHttpClient
import org.json.JSONArray
import org.json.JSONObject

data class LyricsQuery(val title: String, val artist: String, val album: String, val durationMs: Long)

interface LyricsProvider {
    val name: String
    suspend fun find(q: LyricsQuery): Lyrics?
}

/** LRCLIB: aberto, sem chave, o melhor acervo de LRC sincronizado. */
class LrcLibProvider(private val http: OkHttpClient) : LyricsProvider {
    override val name = "LRCLIB"

    override suspend fun find(q: LyricsQuery): Lyrics? {
        val exact = http.getText(
            "https://lrclib.net/api/get?track_name=${enc(q.title)}&artist_name=${enc(q.artist)}" +
                (if (q.album.isNotBlank()) "&album_name=${enc(q.album)}" else "") +
                (if (q.durationMs > 0) "&duration=${q.durationMs / 1000}" else ""),
        )?.let { JSONObject(it) }
        exact?.let { toLyrics(it) }?.takeIf { it.synced }?.let { return it }

        val arr = http.getText("https://lrclib.net/api/search?track_name=${enc(q.title)}&artist_name=${enc(q.artist)}")
            ?.let { JSONArray(it) } ?: return exact?.let { toLyrics(it) }
        val cands = (0 until arr.length()).map { arr.getJSONObject(it) }.map {
            Candidate(it.optString("trackName"), it.optString("artistName"), (it.optDouble("duration", 0.0) * 1000).toLong(), it, it.optString("albumName"))
        }
        val synced = cands.filter { it.payload.optString("syncedLyrics").isNotBlank() }
        val best = CandidateScore.best(q.title, q.artist, q.durationMs, synced)
            ?: CandidateScore.best(q.title, q.artist, q.durationMs, cands)
        return best?.let { toLyrics(it.payload) } ?: exact?.let { toLyrics(it) }
    }

    private fun toLyrics(o: JSONObject): Lyrics? {
        if (o.optBoolean("instrumental")) return null
        val synced = o.optString("syncedLyrics").takeIf { it.isNotBlank() && it != "null" }
        val plain = o.optString("plainLyrics").takeIf { it.isNotBlank() && it != "null" }
        return (synced ?: plain)?.let { Lrc.parse(it, name) }
    }
}

/** NetEase: muita coisa fora do LRCLIB e letra palavra por palavra (YRC). */
class NetEaseProvider(private val http: OkHttpClient) : LyricsProvider {
    override val name = "NetEase"
    private val headers = mapOf("Referer" to "https://music.163.com", "Cookie" to "os=pc")

    override suspend fun find(q: LyricsQuery): Lyrics? {
        val body = http.getText("https://music.163.com/api/cloudsearch/pc?s=${enc("${q.title} ${q.artist}")}&type=1&limit=10", headers) ?: return null
        val songs = JSONObject(body).optJSONObject("result")?.optJSONArray("songs") ?: return null
        val cands = (0 until songs.length()).map { songs.getJSONObject(it) }.map { s ->
            val artists = s.optJSONArray("ar")?.let { a -> (0 until a.length()).joinToString(", ") { a.getJSONObject(it).optString("name") } }.orEmpty()
            Candidate(s.optString("name"), artists, s.optLong("dt"), s.optLong("id"), s.optJSONObject("al")?.optString("name").orEmpty())
        }
        val best = CandidateScore.best(q.title, q.artist, q.durationMs, cands) ?: return null
        val lyr = http.getText("https://music.163.com/api/song/lyric/v1?id=${best.payload}&lv=1&yv=1&tv=-1", headers)?.let { JSONObject(it) } ?: return null
        val yrc = lyr.optJSONObject("yrc")?.optString("lyric").orEmpty()
        if (yrc.isNotBlank()) Yrc.parse(yrc, name)?.let { return LyricsCleaner.clean(it, q.title) }
        val lrc = lyr.optJSONObject("lrc")?.optString("lyric").orEmpty()
        if (lrc.isBlank()) return null
        return LyricsCleaner.clean(Lrc.parse(lrc, name), q.title).takeIf { it.lines.isNotEmpty() }
    }
}

/** Kugou: reserva final, forte em catalogo asiatico e latino. */
class KugouProvider(private val http: OkHttpClient) : LyricsProvider {
    override val name = "Kugou"

    override suspend fun find(q: LyricsQuery): Lyrics? {
        val kw = enc("${q.artist} - ${q.title}")
        val body = http.getText("https://lyrics.kugou.com/search?ver=1&man=yes&client=pc&keyword=$kw&duration=${q.durationMs}") ?: return null
        val list = JSONObject(body).optJSONArray("candidates") ?: return null
        val cands = (0 until list.length()).map { list.getJSONObject(it) }.map {
            Candidate(it.optString("song"), it.optString("singer"), it.optLong("duration"), it)
        }
        val best = CandidateScore.best(q.title, q.artist, q.durationMs, cands) ?: return null
        val dl = http.getText(
            "https://lyrics.kugou.com/download?ver=1&client=pc&id=${best.payload.optString("id")}" +
                "&accesskey=${best.payload.optString("accesskey")}&fmt=lrc&charset=utf8",
        ) ?: return null
        val content = JSONObject(dl).optString("content")
        if (content.isBlank()) return null
        val text = String(Base64.decode(content, Base64.DEFAULT), Charsets.UTF_8)
        return LyricsCleaner.clean(Lrc.parse(text, name), q.title).takeIf { it.lines.isNotEmpty() }
    }
}
