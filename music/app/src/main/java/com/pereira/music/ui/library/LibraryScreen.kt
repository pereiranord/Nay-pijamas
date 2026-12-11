package com.pereira.music.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pereira.music.core.TextNorm
import com.pereira.music.data.Track
import com.pereira.music.ui.IconButtonPlain
import com.pereira.music.ui.Routes
import com.pereira.music.ui.components.AlbumCard
import com.pereira.music.ui.components.Artwork
import com.pereira.music.ui.components.BlurredBackdrop
import com.pereira.music.ui.components.ContentPadding
import com.pereira.music.ui.components.EmptyState
import com.pereira.music.ui.components.Pill
import com.pereira.music.ui.components.ScreenHeader
import com.pereira.music.ui.components.TrackRow
import com.pereira.music.ui.components.art
import com.pereira.music.ui.components.formatDuration
import com.pereira.music.ui.components.glass
import com.pereira.music.ui.components.pressScale
import com.pereira.music.ui.components.rememberArtColors
import com.pereira.music.ui.components.squircle
import com.pereira.music.ui.home.Mosaic
import com.pereira.music.ui.theme.Palette
import com.pereira.music.ui.ui
import kotlinx.coroutines.launch

private enum class Tab(val label: String) { SONGS("Musicas"), ALBUMS("Albuns"), ARTISTS("Artistas"), PLAYLISTS("Playlists"), FAVORITES("Favoritas"), DOWNLOADED("Baixadas") }
private enum class Sort(val label: String) { TITLE("A-Z"), ADDED("Recentes"), ARTIST("Artista"), PLAYS("Mais tocadas") }

@Composable
fun LibraryScreen() {
    val ui = ui()
    val app = ui.app
    val tracks by app.library.tracks.collectAsState()
    val favs by app.stats.favorites.collectAsState()
    val counts by app.stats.counts.collectAsState()
    val playlists by app.stats.playlists.collectAsState()
    val plItems by app.stats.playlistItems.collectAsState()
    var tab by rememberSaveable { mutableStateOf(Tab.SONGS) }
    var sort by rememberSaveable { mutableStateOf(Sort.TITLE) }
    var newPlaylist by remember { mutableStateOf(false) }

    val sorted = remember(tracks, sort, counts) {
        when (sort) {
            Sort.TITLE -> tracks
            Sort.ADDED -> tracks.sortedByDescending { it.dateAdded }
            Sort.ARTIST -> tracks.sortedWith(compareBy({ it.artist.lowercase() }, { it.album.lowercase() }, { it.trackNo }))
            Sort.PLAYS -> tracks.sortedByDescending { counts[it.key]?.plays ?: 0 }
        }
    }
    val list: List<Track> = when (tab) {
        Tab.FAVORITES -> sorted.filter { it.key in favs }
        Tab.DOWNLOADED -> sorted.filter { "Pereira Music" in it.path }
        else -> sorted
    }

    val header: @Composable () -> Unit = {
        Column {
            ScreenHeader("Biblioteca")
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Tab.entries.toList()) { t -> Pill(t.label, tab == t) { tab = t } }
            }
            Spacer(Modifier.height(10.dp))
        }
    }

    when (tab) {
        Tab.ALBUMS -> {
            val albums = remember(tracks) { app.library.albums() }
            LazyVerticalGrid(GridCells.Adaptive(150.dp), Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 180.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                item(span = { GridItemSpan(maxLineSpan) }) { header() }
                items(albums, key = { it.id }) { a ->
                    AlbumCard(a.cover.art(), a.title.ifBlank { "Sem album" }, a.artist, 160.dp, onClick = { ui.go(Routes.album(a.id)) })
                }
            }
        }
        Tab.ARTISTS -> {
            val artists = remember(tracks) { app.library.artists() }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = ContentPadding) {
                item { header() }
                items(artists, key = { it.name }) { a ->
                    Row(Modifier.fillMaxWidth().pressScale({ ui.go(Routes.artist(a.name)) }).padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Artwork(a.tracks.first().art(), Modifier.size(56.dp), shape = CircleShape)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(a.name, style = MaterialTheme.typography.titleSmall)
                            Text("${a.tracks.size} musicas · ${a.albums} albuns", style = MaterialTheme.typography.bodySmall, color = Palette.TextSecondary)
                        }
                    }
                }
            }
        }
        Tab.PLAYLISTS -> {
            val byKey = remember(tracks) { tracks.groupBy { it.key }.mapValues { it.value.first() } }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = ContentPadding) {
                item { header() }
                item {
                    Row(Modifier.fillMaxWidth().pressScale({ newPlaylist = true }).padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(64.dp).glass(squircle(16.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, null) }
                        Spacer(Modifier.width(14.dp))
                        Text("Nova playlist", style = MaterialTheme.typography.titleSmall)
                    }
                }
                items(playlists, key = { it.id }) { p ->
                    val items = plItems.filter { it.playlistId == p.id }
                    Row(Modifier.fillMaxWidth().pressScale({ ui.go(Routes.playlist(p.id)) }).padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Mosaic(items.mapNotNull { byKey[it.trackKey] }.distinctBy { it.albumId }.take(4), 64)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(p.name, style = MaterialTheme.typography.titleSmall)
                            Text("${items.size} musicas", style = MaterialTheme.typography.bodySmall, color = Palette.TextSecondary)
                        }
                    }
                }
            }
        }
        else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = ContentPadding) {
            item { header() }
            item {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${list.size} musicas", style = MaterialTheme.typography.labelLarge, color = Palette.TextSecondary, modifier = Modifier.weight(1f))
                    IconButtonPlain(Icons.Rounded.Shuffle, 22) { app.player.play(list, shuffle = true) }
                    IconButtonPlain(Icons.Rounded.PlayArrow, 26) { app.player.play(list) }
                }
            }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(Sort.entries.toList()) { s -> Pill(s.label, sort == s) { sort = s } }
                }
            }
            if (list.isEmpty()) item { EmptyState("Nada aqui", if (tab == Tab.FAVORITES) "Toque no coracao no player para favoritar." else "Nenhuma musica encontrada.") }
            itemsIndexed(list, key = { _, t -> t.id }) { i, t ->
                TrackRow(t.art(), t.title, t.artist + " · " + formatDuration(t.durationMs), menu = ui.trackMenu(t)) { app.player.play(list, i) }
            }
        }
    }

    if (newPlaylist) NewPlaylistDialog(onDismiss = { newPlaylist = false }) { name ->
        newPlaylist = false
        app.scope.launch { app.stats.createPlaylist(name) }
    }
}

@Composable
fun NewPlaylistDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nova playlist") },
        text = { OutlinedTextField(name, { name = it }, singleLine = true, placeholder = { Text("Nome") }) },
        confirmButton = { TextButton({ if (name.isNotBlank()) onCreate(name.trim()) }) { Text("Criar") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancelar") } },
    )
}

/** Cabecalho de colecao (album, artista, playlist): capa grande sobre o fundo desfocado dela. */
@Composable
fun CollectionHeader(art: Any?, title: String, subtitle: String, onPlay: () -> Unit, onShuffle: () -> Unit, extra: (@Composable () -> Unit)? = null) {
    val ui = ui()
    val colors = rememberArtColors(art)
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(Modifier.fillMaxWidth()) {
        BlurredBackdrop(colors, Modifier.matchParentSize(), dim = 0.3f)
        Column(Modifier.fillMaxWidth().padding(top = top + 8.dp, bottom = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
                IconButtonPlain(Icons.AutoMirrored.Rounded.ArrowBack, 26) { ui.nav.popBackStack() }
                Spacer(Modifier.weight(1f))
                extra?.invoke()
            }
            Artwork(art, Modifier.size(230.dp), shape = squircle(44.dp))
            Spacer(Modifier.height(18.dp))
            Text(title, style = MaterialTheme.typography.headlineMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 24.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.65f), modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionPill(Icons.Rounded.PlayArrow, "Tocar", onPlay)
                ActionPill(Icons.Rounded.Shuffle, "Aleatorio", onShuffle)
            }
        }
    }
}

@Composable
private fun ActionPill(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Row(Modifier.glass(squircle(20.dp), Color(0x40FFFFFF)).pressScale(onClick).padding(horizontal = 22.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun AlbumScreen(id: Long) {
    val ui = ui()
    val app = ui.app
    val tracks by app.library.tracks.collectAsState()
    val album = remember(tracks, id) { app.library.albums().firstOrNull { it.id == id } }
    if (album == null) { EmptyState("Album nao encontrado", ""); return }
    val list = album.tracks
    LazyColumn(Modifier.fillMaxSize(), contentPadding = ContentPadding) {
        item {
            CollectionHeader(
                album.cover.art(), album.title.ifBlank { "Sem album" },
                listOfNotNull(album.artist, album.year.takeIf { it > 0 }?.toString(), "${list.size} faixas").joinToString(" · "),
                onPlay = { app.player.play(list) }, onShuffle = { app.player.play(list, shuffle = true) },
            )
        }
        itemsIndexed(list, key = { _, t -> t.id }) { i, t ->
            TrackRow(t.art(), t.title, formatDuration(t.durationMs), rank = t.trackNo.takeIf { it > 0 } ?: (i + 1), menu = ui.trackMenu(t)) { app.player.play(list, i) }
        }
    }
}

@Composable
fun ArtistScreen(name: String) {
    val ui = ui()
    val app = ui.app
    val tracks by app.library.tracks.collectAsState()
    val counts by app.stats.counts.collectAsState()
    val mine = remember(tracks, name) { tracks.filter { TextNorm.artist(it.artist) == TextNorm.artist(name) } }
    val top = remember(mine, counts) { mine.sortedByDescending { counts[it.key]?.plays ?: 0 }.take(5) }
    val albums = remember(mine) { mine.groupBy { it.albumId }.values.map { it.first() } }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = ContentPadding) {
        item {
            CollectionHeader(mine.firstOrNull()?.art(), name, "${mine.size} musicas · ${albums.size} albuns", onPlay = { app.player.play(mine) }, onShuffle = { app.player.play(mine, shuffle = true) })
        }
        if (top.isNotEmpty()) {
            item { com.pereira.music.ui.components.SectionHeader("Mais tocadas") }
            itemsIndexed(top, key = { _, t -> "top" + t.id }) { i, t -> TrackRow(t.art(), t.title, t.album, rank = i + 1, menu = ui.trackMenu(t)) { app.player.play(top, i) } }
        }
        if (albums.size > 1) {
            item { com.pereira.music.ui.components.SectionHeader("Albuns") }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(albums, key = { it.albumId }) { t -> AlbumCard(t.art(), t.album, t.year.takeIf { it > 0 }?.toString() ?: "", 150.dp, onClick = { ui.go(Routes.album(t.albumId)) }) }
                }
            }
        }
        item { com.pereira.music.ui.components.SectionHeader("Todas") }
        itemsIndexed(mine, key = { _, t -> t.id }) { i, t -> TrackRow(t.art(), t.title, t.album, menu = ui.trackMenu(t)) { app.player.play(mine, i) } }
    }
}

@Composable
fun PlaylistScreen(id: Long) {
    val ui = ui()
    val app = ui.app
    val tracks by app.library.tracks.collectAsState()
    val playlists by app.stats.playlists.collectAsState()
    val all by app.stats.playlistItems.collectAsState()
    val p = playlists.firstOrNull { it.id == id }
    val items = all.filter { it.playlistId == id }
    val byKey = remember(tracks) { tracks.groupBy { it.key }.mapValues { it.value.first() } }
    val resolved = items.mapNotNull { byKey[it.trackKey] }
    var confirmDelete by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = ContentPadding) {
        item {
            CollectionHeader(
                resolved.firstOrNull()?.art(), p?.name ?: "Playlist",
                "${resolved.size} de ${items.size} no celular",
                onPlay = { app.player.play(resolved) }, onShuffle = { app.player.play(resolved, shuffle = true) },
                extra = { IconButtonPlain(Icons.Rounded.Delete, 22) { confirmDelete = true } },
            )
        }
        if (items.isEmpty()) item { EmptyState("Playlist vazia", "Use o menu de uma musica para adicionar aqui.") }
        itemsIndexed(items, key = { _, it -> "${it.position}" }) { i, it ->
            val t = byKey[it.trackKey]
            TrackRow(
                t?.art(), it.title, if (t == null) "${it.artist} · nao esta no celular" else it.artist,
                menu = listOf(
                    com.pereira.music.ui.components.MenuAction("Remover da playlist") {
                        app.scope.launch { app.stats.reorderPlaylist(id, items.filterIndexed { j, _ -> j != i }) }
                    },
                    com.pereira.music.ui.components.MenuAction("Mover para cima") {
                        if (i > 0) app.scope.launch { app.stats.reorderPlaylist(id, items.toMutableList().apply { add(i - 1, removeAt(i)) }) }
                    },
                ),
            ) { if (t != null) app.player.play(resolved, resolved.indexOf(t).coerceAtLeast(0)) }
        }
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Apagar \"${p?.name}\"?") },
        text = { Text("As musicas continuam no celular; so a playlist some.") },
        confirmButton = { TextButton({ confirmDelete = false; app.scope.launch { app.stats.deletePlaylist(id) }; ui.nav.popBackStack() }) { Text("Apagar") } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Cancelar") } },
    )
}
