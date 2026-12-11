package com.pereira.music.ui.editor

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pereira.music.core.Lrc
import com.pereira.music.core.LyricLine
import com.pereira.music.core.Lyrics
import com.pereira.music.core.TextNorm
import com.pereira.music.data.Track
import com.pereira.music.data.getBytes
import com.pereira.music.lyrics.LyricsQuery
import com.pereira.music.meta.MetaResult
import com.pereira.music.tags.EnrichOptions
import com.pereira.music.tags.TagData
import com.pereira.music.tags.TagIO
import com.pereira.music.ui.Routes
import com.pereira.music.ui.components.Artwork
import com.pereira.music.ui.components.ContentPadding
import com.pereira.music.ui.components.EmptyState
import com.pereira.music.ui.components.Pill
import com.pereira.music.ui.components.ScreenHeader
import com.pereira.music.ui.components.TrackRow
import com.pereira.music.ui.components.art
import com.pereira.music.ui.components.formatDuration
import com.pereira.music.ui.components.glass
import com.pereira.music.ui.components.squircle
import com.pereira.music.ui.player.rememberFramePosition
import com.pereira.music.ui.settings.hasAllFilesAccess
import com.pereira.music.ui.theme.Palette
import com.pereira.music.ui.ui
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private enum class Filter(val label: String) { ALL("Todas"), DOWNLOADED("Baixadas"), NO_ALBUM("Sem album/ano"), NO_GENRE("Sem genero") }

@Composable
fun EditorListScreen() {
    val ui = ui()
    val app = ui.app
    val tracks by app.library.tracks.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(Filter.ALL) }
    var batch by remember { mutableStateOf<BatchState?>(null) }
    var batchJob by remember { mutableStateOf<Job?>(null) }
    val q = TextNorm.basic(query)
    val list = remember(tracks, q, filter) {
        tracks.filter { t ->
            (q.isBlank() || TextNorm.basic(t.title + " " + t.artist + " " + t.album).contains(q)) && when (filter) {
                Filter.ALL -> true
                Filter.DOWNLOADED -> "Pereira Music" in t.path
                Filter.NO_ALBUM -> t.album.isBlank() || t.year <= 0 || t.album.equals(File(t.path).parentFile?.name, ignoreCase = true)
                Filter.NO_GENRE -> t.genre.isBlank()
            }
        }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = ContentPadding) {
        item { ScreenHeader("Editor", back = true) }
        if (!hasAllFilesAccess()) item { AccessCard() }
        item {
            OutlinedTextField(query, { query = it }, placeholder = { Text("Procurar faixa") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp))
        }
        item {
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Filter.entries.toList()) { f -> Pill(f.label, filter == f) { filter = f } }
            }
        }
        if (list.isNotEmpty() && filter != Filter.ALL) item {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                Pill("Corrigir todas (${list.size}): capa, metadados e letra", false) {
                    val targets = list.toList()
                    batch = BatchState(targets.size, 0, "")
                    batchJob = app.scope.launch {
                        targets.forEachIndexed { i, t ->
                            batch = BatchState(targets.size, i, t.title)
                            runCatching { app.enricher.enrich(File(t.path), EnrichOptions(overwrite = false)) }
                        }
                        batch = null
                        ui.toast = "Correcao em lote concluida"
                    }
                }
            }
        }
        items(list, key = { it.id }) { t ->
            TrackRow(t.art(), t.title, listOf(t.artist, t.album.ifBlank { "sem album" }, t.ext.uppercase()).joinToString(" · ")) { ui.go(Routes.editTrack(t.id)) }
        }
        if (list.isEmpty()) item { EmptyState("Nada aqui", "Nenhuma faixa nesse filtro.") }
    }
    batch?.let { b ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Corrigindo ${b.done + 1} de ${b.total}") },
            text = { Column { Text(b.current, maxLines = 1, overflow = TextOverflow.Ellipsis); Spacer(Modifier.height(10.dp)); LinearProgressIndicator(progress = { b.done.toFloat() / b.total }, Modifier.fillMaxWidth()) } },
            confirmButton = { TextButton({ batchJob?.cancel(); batch = null }) { Text("Parar") } },
        )
    }
}

private data class BatchState(val total: Int, val done: Int, val current: String)

@Composable
private fun AccessCard() {
    val ctx = LocalContext.current
    Column(Modifier.padding(20.dp).fillMaxWidth().glass(squircle(20.dp), Color(0x33F08080)).padding(16.dp)) {
        Text("Falta liberar o acesso aos arquivos", style = MaterialTheme.typography.titleSmall)
        Text("Sem ele o Android so deixa gravar nas musicas que o proprio app baixou.", style = MaterialTheme.typography.bodySmall, color = Palette.TextSecondary)
        Spacer(Modifier.height(8.dp))
        Button({
            if (Build.VERSION.SDK_INT >= 30) runCatching {
                ctx.startActivity(Intent(AndroidSettings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${ctx.packageName}")))
            }
        }) { Text("Liberar") }
    }
}

@Composable
fun EditorScreen(id: Long) {
    val ui = ui()
    val app = ui.app
    val tracks by app.library.tracks.collectAsState()
    val track = remember(tracks, id) { tracks.firstOrNull { it.id == id } }
    if (track == null) { Column { ScreenHeader("Editor", back = true); EmptyState("Faixa nao encontrada", "Ela pode ter sido movida ou apagada.") }; return }
    val file = remember(track.path) { File(track.path) }
    val scope = rememberCoroutineScope()

    var loaded by remember(id) { mutableStateOf(false) }
    var original by remember(id) { mutableStateOf(TagData()) }
    var d by remember(id) { mutableStateOf(TagData()) }
    var newCover by remember(id) { mutableStateOf<ByteArray?>(null) }
    var busy by remember { mutableStateOf<String?>(null) }
    var metaResults by remember { mutableStateOf<List<MetaResult>?>(null) }
    var lyricResults by remember { mutableStateOf<List<Lyrics>?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(id, reloadKey) {
        val t = withContext(Dispatchers.IO) { runCatching { TagIO.read(file) }.getOrElse { TagData(title = track.title, artist = track.artist, album = track.album) } }
        original = t; d = t; newCover = null; loaded = true
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch { newCover = withContext(Dispatchers.IO) { app.contentResolver.openInputStream(uri)?.use { it.readBytes() } } }
    }

    val canWrite = TagIO.canWrite(file) || hasAllFilesAccess()
    val lyr = remember(d.lyrics) { if (d.lyrics.isBlank()) null else Lrc.parse(d.lyrics) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 200.dp)) {
        item { ScreenHeader("Editar", back = true) }
        if (!canWrite) item { AccessCard() }
        item {
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(132.dp).clickable { pick.launch("image/*") }) {
                    val nc = newCover
                    if (nc != null) {
                        val bmp = remember(nc) { android.graphics.BitmapFactory.decodeByteArray(nc, 0, nc.size)?.asImageBitmap() }
                        if (bmp != null) Image(bmp, null, Modifier.fillMaxSize().background(Color.Black, squircle(28.dp)), contentScale = ContentScale.Crop)
                    } else Artwork(track.art(), Modifier.fillMaxSize(), shape = squircle(28.dp))
                }
                Spacer(Modifier.width(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${track.ext.uppercase()} · ${formatDuration(track.durationMs)} · ${track.size / 1_000_000} MB", style = MaterialTheme.typography.labelMedium, color = Palette.TextSecondary)
                    Pill("Trocar capa", false) { pick.launch("image/*") }
                    Pill("Corrigir tudo sozinho", true) {
                        busy = "Buscando nome, capa e letra..."
                        scope.launch {
                            val r = runCatching { app.enricher.enrich(file, EnrichOptions(overwrite = false)) }
                            ui.toast = r.fold({ it.summary }, { "Falhou: ${it.message}" })
                            busy = null; reloadKey++
                        }
                    }
                }
            }
        }
        item {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("Buscar metadados", false) {
                    busy = "Procurando no iTunes e Deezer..."
                    scope.launch {
                        metaResults = runCatching { app.meta.search("${d.artist} ${d.title}".trim()) }.getOrElse { emptyList() }
                        busy = null
                    }
                }
                Pill("Buscar letra", false) {
                    busy = "Procurando em LRCLIB, NetEase e Kugou..."
                    scope.launch {
                        lyricResults = app.lyrics.searchAll(LyricsQuery(d.title, d.artist, d.album, track.durationMs))
                        busy = null
                    }
                }
            }
        }
        busy?.let { b -> item { Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp); Spacer(Modifier.width(10.dp)); Text(b) } } }
        if (loaded) {
            item {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field("Titulo", d.title) { d = d.copy(title = it) }
                    Field("Artista", d.artist) { d = d.copy(artist = it) }
                    Field("Album", d.album) { d = d.copy(album = it) }
                    Field("Artista do album", d.albumArtist) { d = d.copy(albumArtist = it) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1f)) { Field("Ano", d.year) { d = d.copy(year = it.filter(Char::isDigit).take(4)) } }
                        Box(Modifier.weight(1f)) { Field("Faixa", d.trackNo) { d = d.copy(trackNo = it.filter(Char::isDigit).take(3)) } }
                        Box(Modifier.weight(1f)) { Field("Disco", d.discNo) { d = d.copy(discNo = it.filter(Char::isDigit).take(2)) } }
                    }
                    Field("Genero", d.genre) { d = d.copy(genre = it) }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        when {
                            lyr == null -> "Sem letra"
                            lyr.hasWordTiming -> "Letra sincronizada palavra por palavra · ${lyr.lines.size} linhas"
                            lyr.synced -> "Letra sincronizada por linha · ${lyr.lines.size} linhas"
                            else -> "Letra sem tempo (nao acompanha a musica)"
                        },
                        style = MaterialTheme.typography.titleSmall,
                    )
                    OutlinedTextField(
                        d.lyrics, { d = d.copy(lyrics = it) },
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 360.dp),
                        placeholder = { Text("Cole a letra aqui (LRC ou texto). Depois use \"Sincronizar na mao\".") },
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton({ ui.go(Routes.syncLyrics(track.id)) }, enabled = d.lyrics.isNotBlank()) { Text("Sincronizar na mao") }
                        OutlinedButton({ d = d.copy(lyrics = "") }) { Text("Apagar letra") }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        {
                            busy = "Gravando no arquivo..."
                            scope.launch {
                                val r = runCatching {
                                    withContext(Dispatchers.IO) { TagIO.write(file, d.copy(cover = newCover)) }
                                    val oldKey = TextNorm.trackKey(original.artist.ifBlank { track.artist }, original.title.ifBlank { track.title })
                                    app.stats.rekey(oldKey, TextNorm.trackKey(d.artist, d.title))
                                    app.lyrics.forget(oldKey); app.lyrics.forget(TextNorm.trackKey(d.artist, d.title))
                                    app.library.scanFile(file.absolutePath)
                                }
                                ui.toast = r.fold({ "Salvo no arquivo" }, { "Nao gravou: ${it.message}" })
                                busy = null; if (r.isSuccess) reloadKey++
                            }
                        },
                        enabled = canWrite && busy == null && (d != original || newCover != null),
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) { Text("Salvar no arquivo") }
                }
            }
        }
    }

    metaResults?.let { list ->
        ResultsDialog("Metadados", onDismiss = { metaResults = null }) {
            if (list.isEmpty()) Text("Nada encontrado")
            list.forEach { m ->
                Row(Modifier.fillMaxWidth().clickable {
                    d = d.copy(
                        title = m.title, artist = m.artist, album = m.album.ifBlank { d.album }, albumArtist = m.albumArtist.ifBlank { d.albumArtist },
                        year = m.year.ifBlank { d.year }, genre = m.genre.ifBlank { d.genre }, trackNo = m.trackNo.ifBlank { d.trackNo }, discNo = m.discNo.ifBlank { d.discNo },
                    )
                    metaResults = null
                    if (m.coverUrl.isNotBlank()) scope.launch { newCover = runCatching { app.http.getBytes(m.coverUrl) }.getOrNull() ?: newCover }
                }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Artwork(m.coverUrl, Modifier.size(52.dp), shape = squircle(12.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(m.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(listOf(m.artist, m.album, m.year, formatDuration(m.durationMs), m.source).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = Palette.TextSecondary, maxLines = 2)
                    }
                }
            }
        }
    }
    lyricResults?.let { list ->
        ResultsDialog("Letras encontradas", onDismiss = { lyricResults = null }) {
            if (list.isEmpty()) Text("Nenhum provedor achou. Cole a letra e sincronize na mao.")
            list.forEach { l ->
                Column(Modifier.fillMaxWidth().clickable { d = d.copy(lyrics = l.toLrc()); lyricResults = null }.padding(vertical = 10.dp)) {
                    Text(l.source + " · " + when { l.hasWordTiming -> "palavra por palavra"; l.synced -> "sincronizada"; else -> "sem tempo" }, style = MaterialTheme.typography.titleSmall)
                    Text(l.lines.take(3).joinToString(" / ") { it.text }, style = MaterialTheme.typography.bodySmall, color = Palette.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun Field(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(value, onChange, label = { Text(label) }, singleLine = true, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun ResultsDialog(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { LazyColumn(Modifier.heightIn(max = 480.dp)) { item { content() } } },
        confirmButton = { TextButton(onDismiss) { Text("Fechar") } },
    )
}

/**
 * Sincronizar na mao: a musica toca e cada toque em "Marcar" carimba o tempo
 * atual na proxima linha. Mais rapido que esperar o algoritmo acertar.
 */
@Composable
fun LyricsSyncScreen(id: Long) {
    val ui = ui()
    val app = ui.app
    val track = remember(id) { app.library.byId(id) }
    if (track == null) { EmptyState("Faixa nao encontrada", ""); return }
    val file = File(track.path)
    val scope = rememberCoroutineScope()
    val st by app.player.state.collectAsState()
    val lines = remember { mutableStateListOf<String>() }
    val times = remember { mutableStateListOf<Long>() }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(id) {
        val text = withContext(Dispatchers.IO) { runCatching { TagIO.read(file).lyrics }.getOrDefault("") }
        val l = Lrc.parse(text)
        lines.clear(); lines.addAll(l.lines.map { it.text }.filter { it.isNotBlank() })
        loaded = true
        // toca a faixa do comeco se nao for ela que esta tocando
        if (com.pereira.music.playback.MediaItems.localId(st.current) != id) app.player.play(listOf(track))
        else app.player.seekTo(0)
    }
    val pos = rememberFramePosition({ app.player.position }, st.isPlaying)
    val listState = rememberLazyListState()
    LaunchedEffect(times.size) { if (times.size > 1) listState.animateScrollToItem((times.size - 2).coerceAtLeast(0)) }
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Sincronizar", back = true)
        Text("${track.title} · ${formatDuration(pos)}", style = MaterialTheme.typography.titleSmall, color = Palette.TextSecondary, modifier = Modifier.padding(horizontal = 20.dp))
        if (loaded && lines.isEmpty()) EmptyState("Sem letra", "Cole a letra no editor primeiro.")
        LazyColumn(Modifier.weight(1f), state = listState, contentPadding = PaddingValues(20.dp)) {
            itemsIndexed(lines) { i, line ->
                val done = i < times.size
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text(if (done) Lrc.formatTime(times[i]) else "--:--.--", style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace), color = if (done) MaterialTheme.colorScheme.primary else Palette.TextTertiary, modifier = Modifier.width(76.dp))
                    Text(line, style = if (i == times.size) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge, color = if (i == times.size) Color.White else if (done) Palette.TextSecondary else Palette.TextTertiary)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = bottom + 110.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton({ if (times.isNotEmpty()) { times.removeAt(times.lastIndex); app.player.seekTo((times.lastOrNull() ?: 0L).coerceAtLeast(0)) } }) { Text("Voltar") }
            Button({ if (times.size < lines.size) times.add(app.player.position) }, Modifier.weight(1f).height(56.dp), enabled = times.size < lines.size) { Text("Marcar linha") }
            Button({
                scope.launch {
                    val lyrics = Lyrics(lines.mapIndexed { i, s -> LyricLine(times.getOrElse(i) { 0L }, s) }.take(times.size), synced = true, source = "manual")
                    val r = runCatching {
                        withContext(Dispatchers.IO) { TagIO.write(file, TagIO.read(file).copy(lyrics = lyrics.toLrc(), cover = null)) }
                        app.lyrics.save(track.key, lyrics)
                        app.library.scanFile(file.absolutePath)
                    }
                    ui.toast = r.fold({ "Letra sincronizada salva" }, { "Nao gravou: ${it.message}" })
                    if (r.isSuccess) ui.nav.popBackStack()
                }
            }, enabled = times.size == lines.size && lines.isNotEmpty()) { Text("Salvar") }
        }
    }
}

