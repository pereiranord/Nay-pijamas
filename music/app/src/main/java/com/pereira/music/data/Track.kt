package com.pereira.music.data

import android.net.Uri
import com.pereira.music.core.TextNorm

/** Faixa local, como o MediaStore descreve. */
data class Track(
    val id: Long,
    val uri: Uri,
    val path: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val albumArtist: String,
    val durationMs: Long,
    val year: Int,
    val trackNo: Int,
    val genre: String,
    val dateAdded: Long,
    val mime: String,
    val size: Long,
) {
    val key: String get() = TextNorm.trackKey(artist, title)
    val mediaId: String get() = "local:$id"
    val ext: String get() = path.substringAfterLast('.', "").lowercase()
}

/** Resultado de busca online (YouTube / YouTube Music). */
data class OnlineTrack(
    val videoId: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val thumbnail: String,
) {
    val url: String get() = "https://music.youtube.com/watch?v=$videoId"
    val mediaId: String get() = "yt:$videoId"
}

data class Album(val id: Long, val title: String, val artist: String, val year: Int, val tracks: List<Track>) {
    val cover: Track get() = tracks.first()
}

data class Artist(val name: String, val tracks: List<Track>) {
    val albums: Int get() = tracks.map { it.albumId }.distinct().size
}
