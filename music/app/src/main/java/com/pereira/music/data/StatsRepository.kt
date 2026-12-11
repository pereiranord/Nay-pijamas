package com.pereira.music.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class StatsRepository(private val db: AppDb, scope: CoroutineScope) {
    private val dao get() = db.dao()

    val counts: StateFlow<Map<String, PlayCount>> = dao.playCounts()
        .map { list -> list.associateBy { it.trackKey } }
        .stateIn(scope, SharingStarted.Eagerly, emptyMap())

    val favorites: StateFlow<Set<String>> = dao.favorites()
        .map { list -> list.map { it.trackKey }.toSet() }
        .stateIn(scope, SharingStarted.Eagerly, emptySet())

    val history = dao.history(200).stateIn(scope, SharingStarted.Eagerly, emptyList())

    val playlists = dao.playlists().stateIn(scope, SharingStarted.Eagerly, emptyList())
    val playlistItems = dao.allPlaylistItems().stateIn(scope, SharingStarted.Eagerly, emptyList())

    suspend fun recordPlay(key: String, mediaId: String, title: String, artist: String) =
        dao.insertPlay(PlayEvent(trackKey = key, mediaId = mediaId, title = title, artist = artist, playedAt = System.currentTimeMillis()))

    suspend fun setFavorite(key: String, fav: Boolean) =
        if (fav) dao.addFavorite(Favorite(key, System.currentTimeMillis())) else dao.removeFavorite(key)

    /** Editar titulo/artista muda a chave: leva o historico junto. */
    suspend fun rekey(old: String, new: String) {
        if (old == new) return
        dao.rekeyPlays(old, new)
        dao.rekeyFavorite(old, new)
    }

    suspend fun createPlaylist(name: String): Long = dao.insertPlaylist(Playlist(name = name, createdAt = System.currentTimeMillis()))
    suspend fun deletePlaylist(id: Long) { dao.clearPlaylist(id); dao.deletePlaylist(id) }

    suspend fun addToPlaylist(id: Long, tracks: List<Track>) {
        val start = dao.lastPosition(id) + 1
        dao.insertItems(tracks.mapIndexed { i, t -> PlaylistItem(id, start + i, t.key, t.title, t.artist) })
    }

    suspend fun reorderPlaylist(id: Long, items: List<PlaylistItem>) =
        dao.replacePlaylist(id, items.mapIndexed { i, it -> it.copy(playlistId = id, position = i) })
}
