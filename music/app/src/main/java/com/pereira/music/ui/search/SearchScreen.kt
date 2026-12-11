package com.pereira.music.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.pereira.music.core.TextNorm
import com.pereira.music.data.OnlineTrack
import com.pereira.music.ui.IconButtonPlain
import com.pereira.music.ui.Routes
import com.pereira.music.ui.components.AlbumCard
import com.pereira.music.ui.components.ArtistCircle
import com.pereira.music.ui.components.ContentPadding
import com.pereira.music.ui.components.EmptyState
import com.pereira.music.ui.components.MenuAction
import com.pereira.music.ui.components.Pill
import com.pereira.music.ui.components.ScreenHeader
import com.pereira.music.ui.components.SectionHeader
import com.pereira.music.ui.components.TrackRow
import com.pereira.music.ui.components.art
import com.pereira.music.ui.components.formatDuration
import com.pereira.music.ui.components.glass
import com.pereira.music.ui.components.squircle
import com.pereira.music.ui.theme.LocalSettings
import com.pereira.music.ui.theme.Palette
import com.pereira.music.ui.ui
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SearchScreen() {
    val ui = ui()
    val app = ui.app
    val settings = LocalSettings.current
    var query by rememberSaveable { mutableStateOf("") }
    var online by rememberSaveable { mutableStateOf(false) }
    val tracks by app.library.tracks.collectAsState()
    var results by remember { mutableStateOf<List<OnlineTrack>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var lastOnline by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val focus = remember { FocusRequester() }

    fun searchOnline() {
        val q = query.trim()
        if (q.isEmpty() || q == lastOnline) return
        lastOnline = q
        loading = true; error = null
        scope.launch {
            try {
                results = if (q.startsWith("http")) app.ytdl.resolve(q).tracks else app.ytdl.search(q, settings.searchMusicOnly)
                if (results.isEmpty()) error = "Nada encontrado"
            } catch (e: Exception) {
                error = "Busca falhou: ${e.message?.take(140)}. Se continuar, atualize o yt-dlp em Configuracoes > Downloads."
                lastOnline = ""
            } finally { loading = false }
        }
    }

    // link colado vai direto pro YouTube
    LaunchedEffect(query) { if (query.startsWith("http")) online = true }
    LaunchedEffect(online, query) { if (online) { delay(600); searchOnline() } }

    val q = TextNorm.basic(query)
    val localTracks = remember(q, tracks) {
        if (q.isBlank()) emptyList()
        else tracks.filter { TextNorm.basic(it.title + " " + it.artist + " " + it.album).contains(q) }.take(60)
    }
    val localAlbums = remember(localTracks) { localTracks.distinctBy { it.albumId }.take(10) }
    val localArtists = remember(localTracks) { localTracks.distinctBy { TextNorm.artist(it.artist) }.take(10) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = ContentPadding) {
        item { ScreenHeader("Buscar") }
        item {
            Row(
                Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(52.dp).glass(squircle(18.dp), Color(0x33FFFFFF)).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Search, null, tint = Palette.TextSecondary)
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("Musica, artista, album ou link do YouTube", style = MaterialTheme.typography.bodyLarge, color = Palette.TextTertiary)
                    BasicTextField(
                        query, { query = it },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
                        cursorBrush = SolidColor(Color.White), singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { online = true; searchOnline() }),
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    )
                }
                if (query.isNotEmpty()) IconButtonPlain(Icons.Rounded.Close, 20, Palette.TextSecondary) { query = ""; results = emptyList(); lastOnline = "" }
            }
        }
        item {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("No celular", !online) { online = false }
                Pill(if (settings.searchMusicOnly) "YouTube Music" else "YouTube", online) { online = true }
            }
        }

        if (!online) {
            if (q.isBlank()) item { EmptyState("Procure nas suas musicas", "Ou troque para YouTube Music para tocar e baixar o que nao esta no celular.") }
            else if (localTracks.isEmpty()) item {
                EmptyState("Nao esta no celular", "Quer procurar no YouTube Music?") { Pill("Procurar online", true) { online = true } }
            }
            if (localArtists.size > 1) {
                item { SectionHeader("Artistas") }
                item {
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(localArtists, key = { it.id }) { t -> ArtistCircle(t.art(), t.artist, 84.dp) { ui.go(Routes.artist(t.artist)) } }
                    }
                }
            }
            if (localAlbums.size > 1) {
                item { SectionHeader("Albuns") }
                item {
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(localAlbums, key = { it.albumId }) { t -> AlbumCard(t.art(), t.album, t.artist, 140.dp, onClick = { ui.go(Routes.album(t.albumId)) }) }
                    }
                }
            }
            if (localTracks.isNotEmpty()) item { SectionHeader("Musicas") }
            itemsIndexed(localTracks, key = { _, t -> t.id }) { i, t ->
                TrackRow(t.art(), t.title, t.artist + " · " + formatDuration(t.durationMs), menu = ui.trackMenu(t)) { app.player.play(localTracks, i) }
            }
        } else {
            if (loading) item {
                Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Color.White) }
            }
            error?.let { e -> item { EmptyState("Ops", e) } }
            if (results.size > 1 && !loading) item {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("Baixar todas (${results.size})", false) { ui.download(results) }
                }
            }
            items(results, key = { it.videoId }) { r ->
                val have = tracks.firstOrNull { it.key == TextNorm.trackKey(r.artist, r.title) }
                TrackRow(
                    r.thumbnail, r.title,
                    r.artist + " · " + formatDuration(r.durationMs) + if (have != null) " · no celular" else "",
                    menu = listOf(
                        MenuAction("Tocar agora") { app.player.playOnline(r) },
                        MenuAction("Tocar a seguir") { app.player.playOnline(r, queueNext = true) },
                        MenuAction("Baixar") { ui.download(listOf(r)) },
                        MenuAction("Baixar escolhendo formato") { ui.downloadPrompt = listOf(r) },
                    ),
                    trailing = {
                        IconButtonPlain(Icons.Rounded.Download, 22, Palette.TextSecondary) { ui.download(listOf(r)) }
                    },
                ) { if (have != null) app.player.play(listOf(have)) else app.player.playOnline(r) }
            }
        }
    }
}

