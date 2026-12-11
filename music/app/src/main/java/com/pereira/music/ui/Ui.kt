package com.pereira.music.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.navigation.NavHostController
import com.pereira.music.App
import com.pereira.music.data.OnlineTrack
import com.pereira.music.data.Track
import com.pereira.music.ui.components.MenuAction
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val LIBRARY = "library"
    const val DOWNLOADS = "downloads"
    const val SETTINGS = "settings"
    const val APPEARANCE = "settings/appearance"
    const val DL_SETTINGS = "settings/downloads"
    const val LYRICS_SETTINGS = "settings/lyrics"
    const val LASTFM = "settings/lastfm"
    const val UPDATES = "settings/updates"
    const val ACCOUNTS = "settings/accounts"
    const val EDITOR = "editor"
    fun editTrack(id: Long) = "editor/$id"
    fun album(id: Long) = "album/$id"
    fun artist(name: String) = "artist/" + java.net.URLEncoder.encode(name, "UTF-8")
    fun playlist(id: Long) = "playlist/$id"
    fun syncLyrics(id: Long) = "lyricsync/$id"
}

/** Acoes que qualquer tela pode pedir: abrir player, baixar, menu de faixa. */
class UiController(val app: App, val nav: NavHostController) {
    var playerOpen by mutableStateOf(false)
    var lyricsMode by mutableStateOf(false)
    var downloadPrompt by mutableStateOf<List<OnlineTrack>?>(null)
    var playlistPicker by mutableStateOf<List<Track>?>(null)
    var toast by mutableStateOf<String?>(null)

    fun go(route: String) {
        playerOpen = false
        nav.navigate(route) { launchSingleTop = true }
    }

    fun download(tracks: List<OnlineTrack>) {
        app.scope.launch {
            val s = app.prefs.current()
            if (s.askEachDownload) downloadPrompt = tracks
            else {
                tracks.forEach { app.downloads.enqueue(it, s.download) }
                toast = if (tracks.size == 1) "Baixando \"${tracks[0].title}\"" else "${tracks.size} faixas na fila"
            }
        }
    }

    fun trackMenu(t: Track, queue: List<Track> = listOf(t)): List<MenuAction> = buildList {
        add(MenuAction("Tocar a seguir") { app.player.playNext(t); toast = "Toca a seguir" })
        add(MenuAction("Adicionar a fila") { app.player.enqueue(listOf(t)); toast = "Na fila" })
        add(MenuAction("Adicionar a playlist") { playlistPicker = listOf(t) })
        val fav = t.key in app.stats.favorites.value
        add(MenuAction(if (fav) "Remover dos favoritos" else "Favoritar") { toggleFavorite(t.key, t.artist, t.title) })
        add(MenuAction("Ir para o album") { go(Routes.album(t.albumId)) })
        add(MenuAction("Ir para o artista") { go(Routes.artist(t.artist)) })
        add(MenuAction("Editar metadados e letra") { go(Routes.editTrack(t.id)) })
    }

    fun toggleFavorite(key: String, artist: String, title: String) {
        val now = key !in app.stats.favorites.value
        app.scope.launch {
            app.stats.setFavorite(key, now)
            app.lastFm.love(artist, title, now)
        }
    }
}

val LocalUi = compositionLocalOf<UiController> { error("UiController ausente") }

@Composable
fun ui(): UiController = LocalUi.current
