package com.pereira.music.tags

import android.util.Log
import com.pereira.music.App
import com.pereira.music.core.TextNorm
import com.pereira.music.core.YtTitle
import com.pereira.music.data.getBytes
import com.pereira.music.lyrics.LyricsQuery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class EnrichOptions(
    val metadata: Boolean = true,
    val cover: Boolean = true,
    val lyrics: Boolean = true,
    val saveLrcFile: Boolean = false,
    /** Download do YouTube: as tags vindas de la sao lixo, pode sobrescrever. */
    val overwrite: Boolean = false,
)

data class EnrichReport(val changed: List<String>, val warnings: List<String>) {
    val summary: String get() = when {
        changed.isEmpty() && warnings.isEmpty() -> "Nada para mudar"
        changed.isEmpty() -> warnings.joinToString("; ")
        else -> "Atualizado: " + changed.joinToString(", ") + if (warnings.isNotEmpty()) " (" + warnings.joinToString("; ") + ")" else ""
    }
}

/**
 * "Deixa bonitinho": nome canonico, album, ano, genero, capa em alta e letra
 * sincronizada embutida. Usado pelo download e pelo editor.
 */
class Enricher(private val app: App) {

    suspend fun enrich(file: File, opts: EnrichOptions, channel: String = ""): EnrichReport = withContext(Dispatchers.IO) {
        val changed = ArrayList<String>()
        val warnings = ArrayList<String>()
        val before = runCatching { TagIO.read(file) }.getOrElse { TagData() }
        var d = before.copy(cover = null)

        // titulo sujo do YouTube ("Artista - Musica (Clipe Oficial)") vira artista + titulo
        if (channel.isNotBlank() || d.artist.isBlank()) {
            val p = YtTitle.parse(d.title.ifBlank { file.nameWithoutExtension }, channel.ifBlank { d.artist })
            d = d.copy(title = p.title, artist = if (d.artist.isBlank() || opts.overwrite) p.artist else d.artist)
        }

        val durationMs = durationOf(file)
        if (opts.metadata || opts.cover) {
            val m = runCatching { app.meta.best(d.title, d.artist, durationMs) }
                .onFailure { warnings += "metadado indisponivel" }.getOrNull()
            if (m == null) warnings += "nao achei no catalogo"
            if (m != null && opts.metadata) {
                fun pick(old: String, new: String) = if (new.isNotBlank() && (old.isBlank() || opts.overwrite)) new else old
                val next = d.copy(
                    title = pick(d.title, m.title), artist = pick(d.artist, m.artist), album = pick(d.album, m.album),
                    albumArtist = pick(d.albumArtist, m.albumArtist), year = pick(d.year, m.year), genre = pick(d.genre, m.genre),
                    trackNo = pick(d.trackNo, m.trackNo), discNo = pick(d.discNo, m.discNo),
                )
                if (next != d) changed += "metadados"
                d = next
            }
            if (m != null && opts.cover && m.coverUrl.isNotBlank()) {
                val hasCover = runCatching { TagIO.readCover(file) }.getOrNull()?.let { isSquare(it) } ?: false
                if (!hasCover || opts.overwrite) {
                    runCatching { app.http.getBytes(m.coverUrl) }.getOrNull()?.let { d = d.copy(cover = it); changed += "capa" }
                        ?: warnings.add("capa nao baixou")
                }
            }
        }

        if (opts.lyrics && (d.lyrics.isBlank() || opts.overwrite)) {
            val l = app.lyrics.fetch(LyricsQuery(d.title, d.artist, d.album, durationMs))
            if (l != null) {
                d = d.copy(lyrics = l.toLrc())
                changed += if (l.synced) "letra sincronizada (${l.source})" else "letra (${l.source})"
                if (opts.saveLrcFile) File(file.parentFile, file.nameWithoutExtension + ".lrc").writeText(l.toLrc())
            } else warnings += "letra nao encontrada"
        }

        if (d != before.copy(cover = null) || d.cover != null) {
            TagIO.write(file, d)
            val oldKey = TextNorm.trackKey(before.artist, before.title)
            app.stats.rekey(oldKey, TextNorm.trackKey(d.artist, d.title))
            app.lyrics.forget(oldKey)
            app.library.scanFile(file.absolutePath)
        }
        Log.i(App.TAG, "enriquecido ${file.name}: $changed $warnings")
        EnrichReport(changed, warnings)
    }

    private fun isSquare(bytes: ByteArray): Boolean {
        val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
        return o.outWidth > 0 && kotlin.math.abs(o.outWidth - o.outHeight) <= o.outWidth / 20
    }

    private fun durationOf(file: File): Long = runCatching {
        val r = android.media.MediaMetadataRetriever()
        try {
            r.setDataSource(file.absolutePath)
            r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLong() ?: 0L
        } finally { r.release() }
    }.getOrDefault(0L)
}
