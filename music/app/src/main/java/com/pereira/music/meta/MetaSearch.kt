package com.pereira.music.meta

import com.pereira.music.core.Candidate
import com.pereira.music.core.CandidateScore
import com.pereira.music.data.enc
import com.pereira.music.data.getText
import okhttp3.OkHttpClient
import org.json.JSONObject

data class MetaResult(
    val title: String,
    val artist: String,
    val album: String,
    val albumArtist: String,
    val year: String,
    val genre: String,
    val trackNo: String,
    val discNo: String,
    val coverUrl: String,
    val durationMs: Long,
    val source: String,
)

/** Metadado canonico: iTunes (ano, genero, numero da faixa, capa 1200px) e Deezer de reserva. */
class MetaSearch(private val http: OkHttpClient) {

    suspend fun search(query: String, limit: Int = 15): List<MetaResult> {
        val it = runCatching { itunes(query, limit) }.getOrDefault(emptyList())
        val dz = runCatching { deezer(query, limit) }.getOrDefault(emptyList())
        return it + dz
    }

    suspend fun best(title: String, artist: String, durationMs: Long): MetaResult? {
        val q = "$artist $title".trim()
        val list = search(q)
        val cands = list.map { Candidate(it.title, it.artist, it.durationMs, it, it.album) }
        return CandidateScore.best(title, artist, durationMs, cands)?.payload
    }

    private suspend fun itunes(query: String, limit: Int): List<MetaResult> {
        val body = http.getText("https://itunes.apple.com/search?term=${enc(query)}&entity=song&limit=$limit&country=BR") ?: return emptyList()
        val arr = JSONObject(body).optJSONArray("results") ?: return emptyList()
        return (0 until arr.length()).map { arr.getJSONObject(it) }.map { o ->
            MetaResult(
                title = o.optString("trackName"),
                artist = o.optString("artistName"),
                album = o.optString("collectionName").removeSuffix(" - Single").removeSuffix(" - EP"),
                albumArtist = o.optString("collectionArtistName").ifBlank { o.optString("artistName") },
                year = o.optString("releaseDate").take(4),
                genre = o.optString("primaryGenreName"),
                trackNo = o.optInt("trackNumber").takeIf { it > 0 }?.toString().orEmpty(),
                discNo = o.optInt("discNumber").takeIf { it > 0 }?.toString().orEmpty(),
                coverUrl = o.optString("artworkUrl100").replace("100x100bb", "1200x1200bb"),
                durationMs = o.optLong("trackTimeMillis"),
                source = "iTunes",
            )
        }
    }

    private suspend fun deezer(query: String, limit: Int): List<MetaResult> {
        val body = http.getText("https://api.deezer.com/search?q=${enc(query)}&limit=$limit") ?: return emptyList()
        val arr = JSONObject(body).optJSONArray("data") ?: return emptyList()
        return (0 until arr.length()).map { arr.getJSONObject(it) }.map { o ->
            val album = o.optJSONObject("album")
            MetaResult(
                title = o.optString("title"),
                artist = o.optJSONObject("artist")?.optString("name").orEmpty(),
                album = album?.optString("title").orEmpty(),
                albumArtist = o.optJSONObject("artist")?.optString("name").orEmpty(),
                year = "", genre = "", trackNo = "", discNo = "",
                coverUrl = album?.optString("cover_xl").orEmpty(),
                durationMs = o.optLong("duration") * 1000,
                source = "Deezer",
            )
        }
    }
}
