package com.pereira.music.data

import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Log
import com.pereira.music.App
import com.pereira.music.core.TextNorm
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

/**
 * Biblioteca = o que o MediaStore conhece. Sem banco proprio de faixas: o
 * sistema ja indexa, e duplicar o indice e convidar os dois a discordarem.
 */
class LibraryRepository(private val context: Context, private val scope: CoroutineScope) {
    private val _tracks = MutableStateFlow<List<Track>>(emptyList())
    val tracks: StateFlow<List<Track>> = _tracks

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded

    private var pending: Job? = null
    private var observing = false

    fun start() {
        refresh()
        if (!observing) {
            observing = true
            context.contentResolver.registerContentObserver(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true,
                object : ContentObserver(Handler(Looper.getMainLooper())) {
                    override fun onChange(selfChange: Boolean) {
                        // o MediaStore dispara em rajada durante um scan; agrupa
                        pending?.cancel()
                        pending = scope.launch { delay(800); refresh() }
                    }
                },
            )
        }
    }

    fun refresh() {
        scope.launch(Dispatchers.IO) {
            runCatching { _tracks.value = query() }
                .onFailure { Log.e(App.TAG, "falha ao ler MediaStore", it) }
            _loaded.value = true
        }
    }

    fun byId(id: Long): Track? = _tracks.value.firstOrNull { it.id == id }
    fun byPath(path: String): Track? = _tracks.value.firstOrNull { it.path == path }
    fun byKey(key: String): Track? = _tracks.value.firstOrNull { it.key == key }

    fun albums(): List<Album> = _tracks.value.groupBy { it.albumId }
        .map { (id, list) ->
            val sorted = list.sortedWith(compareBy({ it.trackNo }, { it.title }))
            Album(id, sorted.first().album, sorted.first().albumArtist.ifBlank { sorted.first().artist }, sorted.maxOf { it.year }, sorted)
        }.sortedBy { it.title.lowercase() }

    fun artists(): List<Artist> = _tracks.value.groupBy { TextNorm.artist(it.artist) }
        .map { (_, list) -> Artist(list.groupingBy { it.artist }.eachCount().maxBy { it.value }.key, list) }
        .sortedBy { it.name.lowercase() }

    private fun query(): List<Track> {
        val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val cols = buildList {
            add(MediaStore.Audio.Media._ID); add(MediaStore.Audio.Media.DATA)
            add(MediaStore.Audio.Media.TITLE); add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM); add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION); add(MediaStore.Audio.Media.YEAR)
            add(MediaStore.Audio.Media.TRACK); add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.MIME_TYPE); add(MediaStore.Audio.Media.SIZE)
            // coluna pedida que nao existe derruba a consulta inteira: so onde e publica
            if (Build.VERSION.SDK_INT >= 30) { add(MediaStore.Audio.Media.ALBUM_ARTIST); add(MediaStore.Audio.Media.GENRE) }
        }.toTypedArray()
        val out = ArrayList<Track>()
        context.contentResolver.query(
            uri, cols,
            "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 20000",
            null, null,
        )?.use { c ->
            val iId = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val iData = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val iTitle = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val iArtist = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val iAlbum = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val iAlbumId = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val iDur = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val iYear = c.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val iTrack = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val iAdded = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val iMime = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val iSize = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val iAlbumArtist = if (Build.VERSION.SDK_INT >= 30) c.getColumnIndex(MediaStore.Audio.Media.ALBUM_ARTIST) else -1
            val iGenre = if (Build.VERSION.SDK_INT >= 30) c.getColumnIndex(MediaStore.Audio.Media.GENRE) else -1
            while (c.moveToNext()) {
                val id = c.getLong(iId)
                val path = c.getString(iData) ?: continue
                val artist = c.getString(iArtist).orEmpty().let { if (it == "<unknown>") "" else it }
                out += Track(
                    id = id,
                    uri = ContentUris.withAppendedId(uri, id),
                    path = path,
                    title = c.getString(iTitle).orEmpty().ifBlank { File(path).nameWithoutExtension },
                    artist = artist.ifBlank { "Artista desconhecido" },
                    album = c.getString(iAlbum).orEmpty(),
                    albumId = c.getLong(iAlbumId),
                    albumArtist = if (iAlbumArtist >= 0) c.getString(iAlbumArtist).orEmpty() else "",
                    durationMs = c.getLong(iDur),
                    year = c.getInt(iYear),
                    trackNo = c.getInt(iTrack) % 1000,
                    genre = if (iGenre >= 0) c.getString(iGenre).orEmpty() else "",
                    dateAdded = c.getLong(iAdded),
                    mime = c.getString(iMime).orEmpty(),
                    size = c.getLong(iSize),
                )
            }
        }
        return out.sortedBy { it.title.lowercase() }
    }

    /** Avisa o MediaStore que o arquivo mudou (tag editada, download novo). */
    suspend fun scanFile(path: String) = withContext(Dispatchers.IO) {
        suspendCancellableCoroutine { cont ->
            MediaScannerConnection.scanFile(context, arrayOf(path), null) { _, _ -> if (cont.isActive) cont.resume(Unit) }
        }
        refresh()
    }
}
