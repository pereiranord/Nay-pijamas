package com.pereira.music.ui.home

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pereira.music.core.Recommender
import com.pereira.music.core.TextNorm
import com.pereira.music.core.TrackStat
import com.pereira.music.data.Track
import com.pereira.music.ui.IconButtonPlain
import com.pereira.music.ui.Routes
import com.pereira.music.ui.components.AlbumCard
import com.pereira.music.ui.components.ArtistCircle
import com.pereira.music.ui.components.Artwork
import com.pereira.music.ui.components.BlurredBackdrop
import com.pereira.music.ui.components.ContentPadding
import com.pereira.music.ui.components.EmptyState
import com.pereira.music.ui.components.SectionHeader
import com.pereira.music.ui.components.TrackRow
import com.pereira.music.ui.components.art
import com.pereira.music.ui.components.glass
import com.pereira.music.ui.components.pressScale
import com.pereira.music.ui.components.rememberArtColors
import com.pereira.music.ui.components.squircle
import com.pereira.music.ui.theme.Palette
import com.pereira.music.ui.ui

@Composable
fun HomeScreen() {
    val ui = ui()
    val app = ui.app
    val tracks by app.library.tracks.collectAsState()
    val loaded by app.library.loaded.collectAsState()
    val counts by app.stats.counts.collectAsState()
    val history by app.stats.history.collectAsState()
    val playlists by app.stats.playlists.collectAsState()
    val plItems by app.stats.playlistItems.collectAsState()
    var seed by remember { mutableLongStateOf(System.currentTimeMillis() / 3_600_000) }

    val byKey = remember(tracks) { tracks.groupBy { it.key }.mapValues { it.value.first() } }
    val byId = remember(tracks) { tracks.associateBy { it.id } }
    val stats = remember(tracks, counts) {
        tracks.map { t ->
            val c = counts[t.key]
            TrackStat(t.id, t.artist, t.album, t.genre, c?.plays ?: 0, c?.lastPlayed ?: 0, t.dateAdded)
        }
    }
    fun List<TrackStat>.toTracks() = mapNotNull { byId[it.id] }

    val recent = remember(stats) { Recommender.recent(stats, 14).toTracks() }
    val most = remember(stats) { Recommender.mostPlayed(stats, 12).toTracks() }
    val added = remember(stats) { Recommender.recentlyAdded(stats, 14).toTracks() }
    val seeds = remember(stats) { Recommender.seedArtists(stats, 3) }
    val historyTracks = remember(history, byKey) { history.mapNotNull { byKey[it.trackKey] }.distinctBy { it.id }.take(12) }
    val heroTracks = remember(stats, seed) { Recommender.shuffleAll(stats, seed).take(3).toTracks() }
    val albums = remember(tracks) { app.library.albums().shuffled(java.util.Random(seed)).take(12) }
    val artists = remember(tracks) { app.library.artists().sortedByDescending { it.tracks.size }.take(14) }

    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = ContentPadding) {
        item {
            Hero(heroTracks, top, onShuffle = {
                seed = System.nanoTime()
                app.player.play(tracks, shuffle = true)
            }, onSettings = { ui.go(Routes.SETTINGS) }, onPlay = { t -> app.player.play(listOf(t) + tracks.shuffled().take(50)) })
        }
        if (loaded && tracks.isEmpty()) {
            item {
                EmptyState(
                    "Nenhuma musica ainda",
                    "Coloque arquivos de musica no celular ou busque e baixe na aba Buscar.",
                )
            }
        }
        if (recent.isNotEmpty()) {
            item { SectionHeader("Reproduzidas recentemente", onMore = { ui.go(Routes.LIBRARY) }) }
            item { CardRow(recent) { i -> app.player.play(recent, i) } }
        }
        if (most.isNotEmpty()) {
            item { SectionHeader("Mais reproduzidas") }
            item { RankedPager(most, counts.mapValues { it.value.plays }) { i -> app.player.play(most, i) } }
        }
        seeds.forEachIndexed { idx, artist ->
            val similar = Recommender.similarTo(artist, stats, 10, seed + idx).toTracks()
            if (similar.size >= 3) {
                val face = tracks.firstOrNull { TextNorm.artist(it.artist) == TextNorm.artist(artist) }
                item(key = "similar-$artist") {
                    SectionHeader(artist, subtitle = "Mais como", leading = { Artwork(face?.art(), Modifier.size(34.dp), shape = CircleShape) }, onMore = { ui.go(Routes.artist(artist)) })
                }
                item(key = "similar-row-$artist") { CardRow(similar) { i -> app.player.play(similar, i) } }
            }
        }
        if (historyTracks.isNotEmpty()) {
            item { SectionHeader("Historico") }
            item { RankedPager(historyTracks, null) { i -> app.player.play(historyTracks, i) } }
        }
        if (playlists.isNotEmpty()) {
            item { SectionHeader("Suas playlists", onMore = { ui.go(Routes.LIBRARY) }) }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(playlists, key = { it.id }) { p ->
                        val items = plItems.filter { it.playlistId == p.id }
                        val covers = items.mapNotNull { byKey[it.trackKey] }.distinctBy { it.albumId }.take(4)
                        Column(Modifier.width(150.dp).pressScale({ ui.go(Routes.playlist(p.id)) })) {
                            Mosaic(covers, 150)
                            Spacer(Modifier.height(10.dp))
                            Text(p.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${items.size} musicas", style = MaterialTheme.typography.bodySmall, color = Palette.TextSecondary)
                        }
                    }
                }
            }
        }
        if (added.isNotEmpty()) {
            item { SectionHeader("Adicionadas recentemente") }
            item { CardRow(added) { i -> app.player.play(added, i) } }
        }
        if (artists.isNotEmpty()) {
            item { SectionHeader("Seus artistas") }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    items(artists, key = { it.name }) { a -> ArtistCircle(a.tracks.first().art(), a.name) { ui.go(Routes.artist(a.name)) } }
                }
            }
        }
        if (albums.isNotEmpty()) {
            item { SectionHeader("Albuns pra ouvir") }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(albums, key = { it.id }) { a ->
                        AlbumCard(a.cover.art(), a.title.ifBlank { "Sem album" }, a.artist, onClick = { ui.go(Routes.album(a.id)) })
                    }
                }
            }
        }
    }
}

@Composable
private fun Hero(tracks: List<Track>, top: androidx.compose.ui.unit.Dp, onShuffle: () -> Unit, onSettings: () -> Unit, onPlay: (Track) -> Unit) {
    val colors = rememberArtColors(tracks.firstOrNull()?.art())
    Box(Modifier.fillMaxWidth().height(top + 360.dp)) {
        BlurredBackdrop(colors, Modifier.matchParentSizeCompat(), dim = 0.25f)
        Box(Modifier.matchParentSizeCompat().background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Palette.Background)))
        // capas empilhadas e inclinadas, como no "Gacha aqui!" do Mochy
        tracks.getOrNull(1)?.let { t ->
            Artwork(t.art(), Modifier.align(Alignment.TopEnd).padding(top = top + 40.dp).offset(x = 40.dp).size(200.dp).rotate(6f).pressScale({ onPlay(t) }), shape = squircle(36.dp))
        }
        tracks.getOrNull(2)?.let { t ->
            Artwork(t.art(), Modifier.align(Alignment.TopEnd).padding(top = top + 210.dp, end = 30.dp).size(130.dp).rotate(-8f).pressScale({ onPlay(t) }), shape = squircle(28.dp))
        }
        Row(Modifier.padding(top = top + 8.dp, start = 20.dp, end = 12.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Inicio", style = MaterialTheme.typography.displayMedium, modifier = Modifier.weight(1f))
            Box(Modifier.size(44.dp).glass(CircleShape)) { IconButtonPlain(Icons.Rounded.Person, 22) { onSettings() } }
        }
        Column(Modifier.align(Alignment.BottomStart).padding(start = 20.dp, bottom = 26.dp)) {
            Text("Gacha aqui!", style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.75f))
            Text("Reproducoes\naleatorias", style = MaterialTheme.typography.headlineLarge, lineHeight = MaterialTheme.typography.headlineLarge.lineHeight)
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.glass(RoundedCornerShape(50), Color(0x66FFFFFF)).pressScale(onShuffle).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Casino, null, Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("sortear!!", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun Modifier.matchParentSizeCompat() = this.fillMaxSize()

@Composable
private fun CardRow(list: List<Track>, onPlay: (Int) -> Unit) {
    val ui = ui()
    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        itemsIndexed(list, key = { _, t -> t.id }) { i, t ->
            AlbumCard(t.art(), t.title, t.artist, onClick = { onPlay(i) }, onLongClick = { ui.go(Routes.editTrack(t.id)) })
        }
    }
}

/** Grade de 3 linhas que pagina na horizontal, com numero de ranking. */
@Composable
private fun RankedPager(list: List<Track>, plays: Map<String, Int>?, onPlay: (Int) -> Unit) {
    val ui = ui()
    val pages = list.chunked(3)
    val state = rememberPagerState { pages.size }
    HorizontalPager(state, pageSize = PageSize.Fixed(330.dp), contentPadding = PaddingValues(end = 40.dp), pageSpacing = 0.dp) { page ->
        Column {
            pages[page].forEachIndexed { i, t ->
                val idx = page * 3 + i
                TrackRow(
                    t.art(), t.title, t.artist,
                    rank = if (plays != null) idx + 1 else null,
                    menu = ui.trackMenu(t),
                    onClick = { onPlay(idx) },
                )
            }
        }
    }
}

@Composable
fun Mosaic(covers: List<Track>, size: Int) {
    val shape = squircle((size * 0.2f).dp)
    Box(Modifier.size(size.dp).clip(shape).background(Palette.SurfaceHigh)) {
        when {
            covers.isEmpty() -> Icon(Icons.Rounded.PlayArrow, null, Modifier.align(Alignment.Center).size(40.dp), tint = Palette.TextTertiary)
            covers.size < 4 -> Artwork(covers.first().art(), Modifier.fillMaxSize(), shape = RoundedCornerShape(0.dp))
            else -> Column {
                Row(Modifier.weight(1f)) {
                    Artwork(covers[0].art(), Modifier.weight(1f).fillMaxSize(), shape = RoundedCornerShape(0.dp))
                    Artwork(covers[1].art(), Modifier.weight(1f).fillMaxSize(), shape = RoundedCornerShape(0.dp))
                }
                Row(Modifier.weight(1f)) {
                    Artwork(covers[2].art(), Modifier.weight(1f).fillMaxSize(), shape = RoundedCornerShape(0.dp))
                    Artwork(covers[3].art(), Modifier.weight(1f).fillMaxSize(), shape = RoundedCornerShape(0.dp))
                }
            }
        }
    }
}
