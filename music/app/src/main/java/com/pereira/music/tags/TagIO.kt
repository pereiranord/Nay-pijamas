package com.pereira.music.tags

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.pereira.music.core.OggOpusTags
import com.pereira.music.core.VorbisComments
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import org.jaudiotagger.tag.Tag
import org.jaudiotagger.tag.TagOptionSingleton
import org.jaudiotagger.tag.images.ArtworkFactory
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.logging.Level
import java.util.logging.Logger

data class TagData(
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val albumArtist: String = "",
    val year: String = "",
    val genre: String = "",
    val trackNo: String = "",
    val discNo: String = "",
    val lyrics: String = "",
    val comment: String = "",
    /** null = nao mexer na capa existente. */
    val cover: ByteArray? = null,
)

/**
 * Leitura e escrita de tag num lugar so. Opus pelo gravador proprio (o
 * jaudiotagger nao escreve Opus); MP3, M4A, FLAC e Ogg Vorbis pelo jaudiotagger.
 */
object TagIO {
    init {
        TagOptionSingleton.getInstance().isAndroid = true
        Logger.getLogger("org.jaudiotagger").level = Level.OFF
    }

    val writable = setOf("mp3", "m4a", "mp4", "aac", "flac", "ogg", "opus", "wav", "aif", "aiff", "wma", "dsf")

    fun canWrite(file: File) = file.extension.lowercase() in writable && file.canWrite()

    fun read(file: File): TagData = if (isOpus(file)) readOpus(file) else readJat(file)

    fun readLyrics(file: File): String? = read(file).lyrics.ifBlank { null }

    fun readCover(file: File): ByteArray? = if (isOpus(file)) {
        file.inputStream().buffered().use { OggOpusTags.read(it) }.get("METADATA_BLOCK_PICTURE")?.let { OggOpusTags.decodePicture(it) }
    } else runCatching { AudioFileIO.read(file).tag?.firstArtwork?.binaryData }.getOrNull()

    fun write(file: File, data: TagData) = if (isOpus(file)) writeOpus(file, data) else writeJat(file, data)

    private fun isOpus(file: File): Boolean {
        val ext = file.extension.lowercase()
        if (ext == "opus") return true
        if (ext != "ogg") return false
        // .ogg pode ser Vorbis ou Opus: olha o primeiro pacote
        return runCatching {
            file.inputStream().use { s ->
                val b = ByteArray(36); s.read(b)
                String(b, 28, 8, Charsets.US_ASCII) == "OpusHead"
            }
        }.getOrDefault(false)
    }

    // --- Opus -----------------------------------------------------------------

    private fun readOpus(file: File): TagData {
        val c = file.inputStream().buffered().use { OggOpusTags.read(it) }
        return TagData(
            title = c.get("TITLE").orEmpty(),
            artist = c.all("ARTIST").joinToString(", "),
            album = c.get("ALBUM").orEmpty(),
            albumArtist = c.get("ALBUMARTIST") ?: c.get("ALBUM ARTIST").orEmpty(),
            year = (c.get("DATE") ?: c.get("YEAR")).orEmpty().take(4),
            genre = c.get("GENRE").orEmpty(),
            trackNo = c.get("TRACKNUMBER").orEmpty().substringBefore('/'),
            discNo = c.get("DISCNUMBER").orEmpty().substringBefore('/'),
            lyrics = (c.get("LYRICS") ?: c.get("UNSYNCEDLYRICS")).orEmpty(),
            comment = c.get("COMMENT").orEmpty(),
        )
    }

    private fun writeOpus(file: File, d: TagData) {
        val old = file.inputStream().buffered().use { OggOpusTags.read(it) }
        var c: VorbisComments = old
            .with("TITLE", d.title).with("ARTIST", d.artist).with("ALBUM", d.album)
            .with("ALBUMARTIST", d.albumArtist).with("ALBUM ARTIST", null)
            .with("DATE", d.year).with("YEAR", null).with("GENRE", d.genre)
            .with("TRACKNUMBER", d.trackNo).with("DISCNUMBER", d.discNo)
            .with("LYRICS", d.lyrics).with("UNSYNCEDLYRICS", null)
            .with("COMMENT", d.comment.ifBlank { old.get("COMMENT") })
        if (d.cover != null) {
            val (jpeg, w, h) = normalizeCover(d.cover)
            c = c.with("METADATA_BLOCK_PICTURE", OggOpusTags.pictureBlock(jpeg, "image/jpeg", w, h))
        }
        // grava ao lado e troca no fim: app morto no meio nao destroi a musica
        val tmp = File(file.parentFile, ".${file.name}.tagtmp")
        try {
            file.inputStream().buffered().use { input ->
                tmp.outputStream().buffered().use { out -> OggOpusTags.write(input, out, c) }
            }
            if (!tmp.renameTo(file)) {
                tmp.copyTo(file, overwrite = true)
                tmp.delete()
            }
        } finally {
            if (tmp.exists()) tmp.delete()
        }
    }

    // --- jaudiotagger -----------------------------------------------------------

    private fun readJat(file: File): TagData {
        val tag = AudioFileIO.read(file).tag ?: return TagData()
        fun f(k: FieldKey) = runCatching { tag.getFirst(k) }.getOrNull().orEmpty()
        return TagData(
            title = f(FieldKey.TITLE), artist = runCatching { tag.getAll(FieldKey.ARTIST).joinToString(", ") }.getOrDefault(f(FieldKey.ARTIST)),
            album = f(FieldKey.ALBUM), albumArtist = f(FieldKey.ALBUM_ARTIST),
            year = f(FieldKey.YEAR).take(4), genre = f(FieldKey.GENRE),
            trackNo = f(FieldKey.TRACK), discNo = f(FieldKey.DISC_NO),
            lyrics = f(FieldKey.LYRICS), comment = f(FieldKey.COMMENT),
        )
    }

    private fun writeJat(file: File, d: TagData) {
        val af = AudioFileIO.read(file)
        val tag: Tag = af.tagOrCreateAndSetDefault
        fun set(k: FieldKey, v: String) {
            runCatching { if (v.isBlank()) tag.deleteField(k) else tag.setField(k, v) }
        }
        set(FieldKey.TITLE, d.title); set(FieldKey.ARTIST, d.artist); set(FieldKey.ALBUM, d.album)
        set(FieldKey.ALBUM_ARTIST, d.albumArtist); set(FieldKey.YEAR, d.year); set(FieldKey.GENRE, d.genre)
        set(FieldKey.TRACK, d.trackNo); set(FieldKey.DISC_NO, d.discNo); set(FieldKey.LYRICS, d.lyrics)
        if (d.cover != null) {
            val (jpeg, w, h) = normalizeCover(d.cover)
            tag.deleteArtworkField()
            val art = ArtworkFactory.getNew().apply {
                binaryData = jpeg; mimeType = "image/jpeg"; pictureType = 3; width = w; height = h
            }
            tag.setField(art)
        }
        af.commit()
    }

    /** Capa quadrada em JPEG, ate 1200 px: capa de 4 MB em cada faixa so pesa. */
    fun normalizeCover(bytes: ByteArray): Triple<ByteArray, Int, Int> {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        var sample = 1
        while (maxOf(opts.outWidth, opts.outHeight) / (sample * 2) >= 1200) sample *= 2
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return Triple(bytes, opts.outWidth, opts.outHeight)
        val side = minOf(bmp.width, bmp.height)
        var sq = Bitmap.createBitmap(bmp, (bmp.width - side) / 2, (bmp.height - side) / 2, side, side)
        if (side > 1200) sq = Bitmap.createScaledBitmap(sq, 1200, 1200, true)
        val out = ByteArrayOutputStream()
        sq.compress(Bitmap.CompressFormat.JPEG, 92, out)
        return Triple(out.toByteArray(), sq.width, sq.height)
    }
}
