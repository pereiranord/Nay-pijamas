package com.pereira.music.lastfm

import android.util.Log
import com.pereira.music.App
import com.pereira.music.core.LastFmSign
import com.pereira.music.data.PendingScrobble
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException

class LastFmException(val code: Int, msg: String) : Exception(msg) {
    /** 11 servico offline, 16 erro temporario, 29 limite: re-tenta depois. */
    val transient: Boolean get() = code in setOf(11, 16, 29) || code < 0
}

/**
 * Scrobble do Last.fm. A chave de API e o segredo sao do usuario (criados em
 * last.fm/api/account/create) e ficam so no aparelho: repositorio publico.
 * Sem rede, o scrobble vai pra fila no banco e sai na proxima chance.
 */
class LastFm(private val app: App) {
    private val endpoint = "https://ws.audioscrobbler.com/2.0/"
    private val flushLock = Mutex()

    suspend fun login(username: String, password: String): String = withContext(Dispatchers.IO) {
        val s = app.prefs.current()
        require(s.lastFmApiKey.isNotBlank() && s.lastFmSecret.isNotBlank()) { "Preencha a API key e o segredo primeiro" }
        val r = call(mapOf("method" to "auth.getMobileSession", "username" to username, "password" to password), s.lastFmApiKey, s.lastFmSecret, null)
        val session = r.getJSONObject("session")
        val key = session.getString("key")
        val name = session.optString("name", username)
        app.prefs.setLastFmSession(key, name)
        name
    }

    suspend fun logout() = app.prefs.setLastFmSession("", "")

    suspend fun nowPlaying(artist: String, track: String, album: String, durationSec: Int) {
        val s = app.prefs.current()
        if (!s.lastFmConnected || !s.scrobbleEnabled) return
        runCatching {
            call(
                mapOf("method" to "track.updateNowPlaying", "artist" to artist, "track" to track, "album" to album, "duration" to durationSec.toString()),
                s.lastFmApiKey, s.lastFmSecret, s.lastFmSession,
            )
        }.onFailure { handle(it) }
    }

    suspend fun scrobble(artist: String, track: String, album: String, durationSec: Int, timestampSec: Long) {
        val s = app.prefs.current()
        if (!s.lastFmConnected || !s.scrobbleEnabled) return
        // vai pro banco primeiro: se o envio falhar, nada se perde
        app.db.dao().addPending(PendingScrobble(artist = artist, title = track, album = album, durationSec = durationSec, timestampSec = timestampSec))
        flushPending()
    }

    suspend fun flushPending() = flushLock.withLock {
        val s = app.prefs.current()
        if (!s.lastFmConnected) return@withLock
        val dao = app.db.dao()
        while (true) {
            val batch = dao.pending()
            if (batch.isEmpty()) break
            val params = HashMap<String, String>()
            params["method"] = "track.scrobble"
            batch.forEachIndexed { i, p ->
                params["artist[$i]"] = p.artist; params["track[$i]"] = p.title
                params["timestamp[$i]"] = p.timestampSec.toString()
                if (p.album.isNotBlank()) params["album[$i]"] = p.album
                if (p.durationSec > 0) params["duration[$i]"] = p.durationSec.toString()
            }
            try {
                call(params, s.lastFmApiKey, s.lastFmSecret, s.lastFmSession)
                dao.deletePending(batch.map { it.id })
            } catch (e: Exception) {
                handle(e)
                // erro definitivo num lote nao pode travar a fila para sempre
                if (e is LastFmException && !e.transient) dao.deletePending(batch.map { it.id })
                break
            }
        }
    }

    suspend fun love(artist: String, track: String, loved: Boolean) {
        val s = app.prefs.current()
        if (!s.lastFmConnected) return
        runCatching {
            call(mapOf("method" to if (loved) "track.love" else "track.unlove", "artist" to artist, "track" to track), s.lastFmApiKey, s.lastFmSecret, s.lastFmSession)
        }.onFailure { handle(it) }
    }

    private suspend fun handle(t: Throwable) {
        if (t is LastFmException && t.code == 9) {
            // sessao invalida (senha trocada / acesso revogado): pede login de novo
            Log.w(App.TAG, "Last.fm: sessao invalida")
            app.prefs.setLastFmSession("", "")
        } else Log.i(App.TAG, "Last.fm: ${t.message}")
    }

    private fun call(params: Map<String, String>, apiKey: String, secret: String, sk: String?): JSONObject {
        val all = HashMap(params)
        all["api_key"] = apiKey
        if (sk != null) all["sk"] = sk
        all["api_sig"] = LastFmSign.sign(all, secret)
        all["format"] = "json"
        val body = FormBody.Builder().apply { all.forEach { (k, v) -> add(k, v) } }.build()
        val req = Request.Builder().url(endpoint).post(body).build()
        val text = try {
            app.http.newCall(req).execute().use { it.body?.string().orEmpty() }
        } catch (e: IOException) {
            throw LastFmException(-1, "sem conexao com o Last.fm")
        }
        val json = runCatching { JSONObject(text) }.getOrElse { throw LastFmException(-1, "resposta invalida do Last.fm") }
        if (json.has("error")) throw LastFmException(json.optInt("error"), json.optString("message"))
        return json
    }
}
