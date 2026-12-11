package com.pereira.music.ui.player

import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicVideo
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.pereira.music.core.Lyrics
import com.pereira.music.data.OnlineTrack
import com.pereira.music.lyrics.LyricsQuery
import com.pereira.music.playback.AudioInfo
import com.pereira.music.playback.MediaItems
import com.pereira.music.ui.IconButtonPlain
import com.pereira.music.ui.Routes
import com.pereira.music.ui.components.Artwork
import com.pereira.music.ui.components.BlurredBackdrop
import com.pereira.music.ui.components.LocalArt
import com.pereira.music.ui.components.formatDuration
import com.pereira.music.ui.components.glass
import com.pereira.music.ui.components.pressScale
import com.pereira.music.ui.components.rememberArtColors
import com.pereira.music.ui.components.squircle
import com.pereira.music.ui.theme.LocalSettings
import com.pereira.music.ui.theme.Palette
import com.pereira.music.ui.ui
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(visible: Boolean, onClose: () -> Unit) {
    val ui = ui()
    val app = ui.app
    val settings = LocalSettings.current
    val st by app.player.state.collectAsState()
    val favs by app.stats.favorites.collectAsState()
    val item = st.current

    BackHandler(visible) { if (ui.lyricsMode) ui.lyricsMode = false else onClose() }

    AnimatedVisibility(
        visible && item != null,
        enter = slideInVertically(spring(dampingRatio = 0.86f, stiffness = 380f)) { it } + fadeIn(),
        exit = slideOutVertically(tween(260)) { it } + fadeOut(tween(260)),
    ) {
        if (item == null) return@AnimatedVisibility
        val md = item.mediaMetadata
        val path = MediaItems.path(item)
        val key = MediaItems.key(item).orEmpty()
        val title = md.title?.toString().orEmpty()
        val artist = md.artist?.toString().orEmpty()
        val art: Any? = path?.let { LocalArt(it, null) } ?: md.artworkUri?.toString()
        val colors = rememberArtColors(art)
        val scope = rememberCoroutineScope()

        var lyrics by remember(item.mediaId) { mutableStateOf<Lyrics?>(null) }
        var lyricsLoading by remember(item.mediaId) { mutableStateOf(true) }
        LaunchedEffect(item.mediaId) {
            lyricsLoading = true
            lyrics = runCatching {
                app.lyrics.get(path, LyricsQuery(title, artist, md.albumTitle?.toString().orEmpty(), md.durationMs ?: st.durationMs), settings.lyricsOnline)
            }.getOrNull()
            lyricsLoading = false
        }
        var info by remember(item.mediaId) { mutableStateOf<AudioInfo?>(null) }
        LaunchedEffect(item.mediaId) {
            info = if (path != null) withContext(Dispatchers.IO) { AudioInfo.read(path, md.durationMs ?: 0) } else null
        }
        val clip = remember(item.mediaId) { path?.let { app.downloads.clipFor(it) } }
        var showQueue by remember { mutableStateOf(false) }
        var showClip by remember { mutableStateOf(false) }

        // arrastar pra baixo fecha. O gesto vem ANTES do graphicsLayer que desloca:
        // depois, o no de ponteiro andaria junto e o arrasto morreria no primeiro pixel
        val drag = remember { Animatable(0f) }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val h = constraints.maxHeight.toFloat()
            Box(
                Modifier.fillMaxSize()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                scope.launch {
                                    if (drag.value > h * 0.22f) { onClose(); drag.snapTo(0f) }
                                    else drag.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 500f))
                                }
                            },
                            onDragCancel = { scope.launch { drag.animateTo(0f) } },
                        ) { change, dy ->
                            change.consume()
                            // durante o arrasto e snapTo: suavizar vira borracha e borracha le como lag
                            scope.launch { drag.snapTo((drag.value + dy).coerceAtLeast(0f)) }
                        }
                    }
                    .graphicsLayer {
                        translationY = drag.value
                        val f = 1f - (drag.value / h).coerceIn(0f, 1f) * 0.08f
                        scaleX = f; scaleY = f
                    }
                    .clip(RoundedCornerShape(if (drag.value > 1f) 32.dp else 0.dp)),
            ) {
                BlurredBackdrop(colors, Modifier.fillMaxSize(), dim = 0.35f)
                AnimatedContent(ui.lyricsMode && lyrics != null, transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) }, label = "mode") { lyricMode ->
                    if (lyricMode) {
                        LyricsMode(
                            art, title, artist, lyrics, st.isPlaying, settings.karaoke,
                            positionOf = { app.player.position },
                            onSeek = { app.player.seekTo(it) },
                            onClose = { ui.lyricsMode = false },
                            onToggle = { app.player.toggle() },
                        )
                    } else {
                        MainMode(
                            art = art, title = title, artist = artist, info = info, fav = key in favs,
                            st = st, lyrics = lyrics, lyricsLoading = lyricsLoading, karaoke = settings.karaoke,
                            hasClip = clip != null, isOnline = MediaItems.isOnline(item), isLocal = path != null,
                            onFav = { ui.toggleFavorite(key, artist, title) },
                            onClose = onClose,
                            onLyrics = { if (lyrics != null) ui.lyricsMode = true else MediaItems.localId(item)?.let { ui.go(Routes.editTrack(it)) } },
                            onQueue = { showQueue = true },
                            onClip = { showClip = true },
                            onDownload = {
                                val id = item.mediaId.removePrefix("yt:")
                                ui.download(listOf(OnlineTrack(id, title, artist, md.durationMs ?: 0, md.artworkUri?.toString().orEmpty())))
                            },
                            onEdit = { MediaItems.localId(item)?.let { ui.go(Routes.editTrack(it)) } },
                            onSync = { MediaItems.localId(item)?.let { ui.go(Routes.syncLyrics(it)) } },
                            onAddPlaylist = { MediaItems.localId(item)?.let { id -> app.library.byId(id)?.let { ui.playlistPicker = listOf(it) } } },
                            onAlbum = { MediaItems.localId(item)?.let { id -> app.library.byId(id)?.let { ui.go(Routes.album(it.albumId)) } } },
                            onArtist = { ui.go(Routes.artist(artist)) },
                        )
                    }
                }
            }
        }

        if (showQueue) {
            ModalBottomSheet(onDismissRequest = { showQueue = false }, containerColor = Color(0xF0141418)) {
                QueueList(st.queue, st.index, onSkip = { app.player.skipTo(it) }, onRemove = { app.player.removeAt(it) })
            }
        }
        if (showClip && clip != null) {
            app.player.pause()
            ClipDialog(clip) { showClip = false }
        }
    }
}

@Composable
private fun MainMode(
    art: Any?, title: String, artist: String, info: AudioInfo?, fav: Boolean,
    st: com.pereira.music.playback.PlayerState, lyrics: Lyrics?, lyricsLoading: Boolean, karaoke: Boolean,
    hasClip: Boolean, isOnline: Boolean, isLocal: Boolean,
    onFav: () -> Unit, onClose: () -> Unit, onLyrics: () -> Unit, onQueue: () -> Unit, onClip: () -> Unit,
    onDownload: () -> Unit, onEdit: () -> Unit, onSync: () -> Unit, onAddPlaylist: () -> Unit, onAlbum: () -> Unit, onArtist: () -> Unit,
) {
    val ui = ui()
    val app = ui.app
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Column(Modifier.fillMaxSize()) {
        // capa em tela cheia que se dissolve no fundo
        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
            var dx by remember { mutableFloatStateOf(0f) }
            Artwork(
                art,
                Modifier.fillMaxSize()
                    .pointerInput(Unit) {
                        // deslizar na capa troca de faixa
                        detectHorizontalDragGestures(
                            onDragEnd = { if (dx < -120) app.player.next() else if (dx > 120) app.player.previous(); dx = 0f },
                        ) { _, d -> dx += d }
                    }
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        drawRect(Brush.verticalGradient(0.55f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
                    },
                shape = RoundedCornerShape(0.dp),
                contentScale = ContentScale.Crop,
            )
            Box(
                Modifier.align(Alignment.TopCenter).padding(top = top + 6.dp).width(44.dp).height(5.dp)
                    .clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.6f)).clickable(onClick = onClose),
            )
            Box(Modifier.align(Alignment.TopStart).padding(top = top + 2.dp, start = 6.dp)) { IconButtonPlain(Icons.Rounded.KeyboardArrowDown, 30) { onClose() } }
            if (hasClip) {
                Row(
                    Modifier.align(Alignment.TopEnd).padding(top = top + 6.dp, end = 14.dp).glass(RoundedCornerShape(50)).pressScale(onClip)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.MusicVideo, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                    Text("Clipe", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        Column(Modifier.weight(1f).padding(horizontal = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(title, style = MaterialTheme.typography.headlineMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        val badge = info?.badge ?: if (isOnline) "STREAM" else null
                        if (badge != null) {
                            Spacer(Modifier.width(10.dp))
                            Text(
                                badge, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.border(1.2.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(7.dp)).padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Text(artist, style = MaterialTheme.typography.titleLarge, color = Color.White.copy(alpha = 0.6f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.clickable(onClick = onArtist))
                }
                CircleBtn(if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, onFav)
                Spacer(Modifier.width(10.dp))
                CircleBtn(Icons.Rounded.KeyboardArrowUp, onLyrics)
            }
            Spacer(Modifier.height(18.dp))
            SeekBar(st.durationMs, st.isPlaying, st.buffering || st.loadingOnline != null, info?.detail)
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconButtonPlain(Icons.Rounded.Shuffle, 22, if (st.shuffle) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.6f)) { app.player.setShuffle(!st.shuffle) }
                BigBtn(Icons.Rounded.FastRewind, 54) { app.player.previous() }
                BigBtn(if (st.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, 72) { app.player.toggle() }
                BigBtn(Icons.Rounded.FastForward, 54) { app.player.next() }
                IconButtonPlain(
                    if (st.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, 22,
                    if (st.repeatMode != Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.6f),
                ) { app.player.cycleRepeat() }
            }
            Spacer(Modifier.weight(1f))
        }

        Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().glass(squircle(26.dp), Color(0x55141418))) {
            LyricsPreview(lyrics, lyricsLoading, { app.player.position }, st.isPlaying, karaoke, onLyrics)
        }
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = nav + 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            IconButtonPlain(Icons.AutoMirrored.Rounded.QueueMusic, 24, Color.White.copy(alpha = 0.8f)) { onQueue() }
            IconButtonPlain(Icons.Rounded.Lyrics, 24, Color.White.copy(alpha = 0.8f)) { onLyrics() }
            if (isOnline) IconButtonPlain(Icons.Rounded.Download, 24, Color.White.copy(alpha = 0.8f)) { onDownload() }
            Box {
                var open by remember { mutableStateOf(false) }
                IconButtonPlain(Icons.Rounded.MoreHoriz, 24, Color.White.copy(alpha = 0.8f)) { open = true }
                DropdownMenu(open, { open = false }, shape = RoundedCornerShape(18.dp)) {
                    if (isLocal) {
                        DropdownMenuItem({ Text("Editar metadados e letra") }, { open = false; onEdit() })
                        DropdownMenuItem({ Text("Sincronizar letra na mao") }, { open = false; onSync() })
                        DropdownMenuItem({ Text("Adicionar a playlist") }, { open = false; onAddPlaylist() })
                        DropdownMenuItem({ Text("Ir para o album") }, { open = false; onAlbum() })
                    }
                    DropdownMenuItem({ Text("Ir para o artista") }, { open = false; onArtist() })
                    if (isOnline) DropdownMenuItem({ Text("Baixar") }, { open = false; onDownload() })
                }
            }
        }
    }
}

@Composable
private fun SeekBar(duration: Long, playing: Boolean, loading: Boolean, detail: String?) {
    val app = ui().app
    val pos = rememberFramePosition({ app.player.position }, playing)
    var dragging by remember { mutableStateOf<Float?>(null) }
    val frac = dragging ?: if (duration > 0) (pos.toFloat() / duration).coerceIn(0f, 1f) else 0f
    Column {
        Box(
            Modifier.fillMaxWidth().height(28.dp)
                .pointerInput(duration) {
                    detectHorizontalDragGestures(
                        onDragStart = { o -> dragging = (o.x / size.width).coerceIn(0f, 1f) },
                        onDragEnd = { dragging?.let { app.player.seekTo((it * duration).toLong()) }; dragging = null },
                        onDragCancel = { dragging = null },
                    ) { change, _ -> dragging = (change.position.x / size.width).coerceIn(0f, 1f) }
                }
                .pointerInput(duration) {
                    detectTapGestures(onTap = { o: Offset -> app.player.seekTo(((o.x / size.width).coerceIn(0f, 1f) * duration).toLong()) })
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            val barH = if (dragging != null) 10.dp else 6.dp
            Box(Modifier.fillMaxWidth().height(barH).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.22f)))
            Box(Modifier.fillMaxWidth(frac).height(barH).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.92f)))
        }
        Row(Modifier.fillMaxWidth()) {
            val shown = dragging?.let { (it * duration).toLong() } ?: pos
            Text(if (loading) "Carregando..." else formatDuration(shown), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
            Spacer(Modifier.weight(1f))
            if (detail != null) Text(detail, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.45f))
            Spacer(Modifier.weight(1f))
            Text("-" + formatDuration((duration - shown).coerceAtLeast(0)), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
        }
    }
}

@Composable
private fun LyricsMode(
    art: Any?, title: String, artist: String, lyrics: Lyrics?, playing: Boolean, karaoke: Boolean,
    positionOf: () -> Long, onSeek: (Long) -> Unit, onClose: () -> Unit, onToggle: () -> Unit,
) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Column(Modifier.fillMaxSize().padding(top = top)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Artwork(art, Modifier.size(56.dp), shape = squircle(14.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(artist, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.6f), maxLines = 1)
            }
            CircleBtn(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, onToggle)
            Spacer(Modifier.width(8.dp))
            CircleBtn(Icons.Rounded.KeyboardArrowDown, onClose)
        }
        if (lyrics != null) {
            Box(
                Modifier.weight(1f).graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen).drawWithContent {
                    drawContent()
                    // letra some suavemente nas bordas em vez de cortar seco
                    drawRect(Brush.verticalGradient(0f to Color.Transparent, 0.08f to Color.Black, 0.85f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
                },
            ) { LyricsFull(lyrics, positionOf, playing, karaoke, onSeek) }
        }
    }
}

@Composable
private fun QueueList(queue: List<MediaItem>, index: Int, onSkip: (Int) -> Unit, onRemove: (Int) -> Unit) {
    Column(Modifier.fillMaxHeight(0.75f)) {
        Text("Fila", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        LazyColumn {
            itemsIndexed(queue, key = { i, it -> "$i-${it.mediaId}" }) { i, it ->
                val md = it.mediaMetadata
                val art: Any? = MediaItems.path(it)?.let { p -> LocalArt(p, null) } ?: md.artworkUri?.toString()
                Row(Modifier.fillMaxWidth().clickable { onSkip(i) }.padding(horizontal = 20.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Artwork(art, Modifier.size(46.dp), shape = squircle(12.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(md.title?.toString().orEmpty(), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (i == index) MaterialTheme.colorScheme.primary else Color.White)
                        Text(md.artist?.toString().orEmpty(), style = MaterialTheme.typography.bodySmall, color = Palette.TextSecondary, maxLines = 1)
                    }
                    if (i != index) IconButtonPlain(Icons.Rounded.Close, 18, Palette.TextSecondary) { onRemove(i) }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun ClipDialog(file: File, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val player = remember { ExoPlayer.Builder(ctx).build().apply { setMediaItem(MediaItem.fromUri(android.net.Uri.fromFile(file))); prepare(); play() } }
    DisposableEffect(Unit) { onDispose { player.release() } }
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView({ PlayerView(it).apply { this.player = player; setShowNextButton(false); setShowPreviousButton(false) } }, Modifier.fillMaxSize())
            Box(Modifier.align(Alignment.TopEnd).padding(top = 36.dp, end = 12.dp)) { IconButtonPlain(Icons.Rounded.Close, 26) { onDismiss() } }
        }
    }
}

@Composable
private fun CircleBtn(icon: ImageVector, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(24.dp))
    }
}

@Composable
private fun BigBtn(icon: ImageVector, size: Int, onClick: () -> Unit) {
    Box(Modifier.size((size + 22).dp).clip(CircleShape).pressScale(onClick), contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(size.dp))
    }
}

private fun Offset.isZero() = x == 0f && y == 0f
