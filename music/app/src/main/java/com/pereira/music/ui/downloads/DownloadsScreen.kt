package com.pereira.music.ui.downloads

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pereira.music.data.OnlineTrack
import com.pereira.music.download.DlStatus
import com.pereira.music.ui.IconButtonPlain
import com.pereira.music.ui.Routes
import com.pereira.music.ui.components.Artwork
import com.pereira.music.ui.components.ContentPadding
import com.pereira.music.ui.components.EmptyState
import com.pereira.music.ui.components.Pill
import com.pereira.music.ui.components.ScreenHeader
import com.pereira.music.ui.components.glass
import com.pereira.music.ui.components.squircle
import com.pereira.music.ui.theme.LocalSettings
import com.pereira.music.ui.theme.Palette
import com.pereira.music.ui.ui
import kotlinx.coroutines.launch

@Composable
fun DownloadsScreen(sharedLink: String?) {
    val ui = ui()
    val app = ui.app
    val s = LocalSettings.current
    val tasks by app.downloads.tasks.collectAsState()
    val library by app.library.tracks.collectAsState()
    var link by remember { mutableStateOf(sharedLink.orEmpty()) }
    var resolving by remember { mutableStateOf(false) }
    var found by remember { mutableStateOf<List<OnlineTrack>>(emptyList()) }
    var foundTitle by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun resolve() {
        val l = link.trim()
        if (!l.startsWith("http")) { error = "Cole um link do YouTube ou YouTube Music"; return }
        resolving = true; error = null; found = emptyList()
        scope.launch {
            try {
                val info = app.ytdl.resolve(l)
                found = info.tracks; foundTitle = info.title
                // link de uma musica so: baixa direto, sem passo extra
                if (!info.isPlaylist && info.tracks.size == 1) { ui.download(info.tracks); found = emptyList(); link = "" }
            } catch (e: Exception) {
                error = "Nao consegui ler o link: ${e.message?.take(140)}"
            } finally { resolving = false }
        }
    }
    LaunchedEffect(sharedLink) { if (!sharedLink.isNullOrBlank()) resolve() }

    val o = s.download
    LazyColumn(Modifier.fillMaxSize(), contentPadding = ContentPadding) {
        item { ScreenHeader("Downloads") { IconButtonPlain(Icons.Rounded.Settings, 24) { ui.go(Routes.DL_SETTINGS) } } }
        item {
            Text(
                listOfNotNull(o.format.name, o.quality.label.substringBefore(" ("), if (o.withVideo) "com clipe ${o.videoQuality.label}" else "sem clipe", if (o.embedLyrics) "letra embutida" else null)
                    .joinToString(" · ") + if (s.askEachDownload) " · pergunta toda vez" else "",
                style = MaterialTheme.typography.bodySmall, color = Palette.TextSecondary, modifier = Modifier.padding(horizontal = 20.dp),
            )
        }
        item {
            Row(
                Modifier.padding(20.dp).fillMaxWidth().height(52.dp).glass(squircle(18.dp), Color(0x33FFFFFF)).padding(start = 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Link, null, tint = Palette.TextSecondary)
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (link.isEmpty()) Text("Colar link de musica ou playlist", style = MaterialTheme.typography.bodyLarge, color = Palette.TextTertiary)
                    BasicTextField(link, { link = it }, singleLine = true, textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth())
                }
                if (resolving) CircularProgressIndicator(Modifier.size(22.dp).padding(end = 10.dp), strokeWidth = 2.dp, color = Color.White)
                else Pill("Baixar", link.isNotBlank()) { resolve() }
            }
        }
        error?.let { e -> item { Text(e, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 20.dp)) } }
        if (found.isNotEmpty()) {
            item {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(foundTitle.ifBlank { "Playlist" }, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${found.size} faixas", style = MaterialTheme.typography.bodySmall, color = Palette.TextSecondary)
                    }
                    Pill("Baixar todas", true) { ui.download(found); found = emptyList(); link = "" }
                }
            }
            items(found, key = { "f" + it.videoId }) { t ->
                com.pereira.music.ui.components.TrackRow(t.thumbnail, t.title, t.artist) { ui.download(listOf(t)) }
            }
        }
        if (tasks.isEmpty() && found.isEmpty()) item {
            EmptyState(
                "Nada baixando",
                "Busque uma musica e toque no icone de download, cole um link aqui, ou compartilhe um video do app do YouTube para o Pereira Music.",
            )
        }
        if (tasks.any { it.status == DlStatus.DONE || it.status == DlStatus.FAILED || it.status == DlStatus.CANCELED }) item {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) { Pill("Limpar concluidos", false) { app.downloads.clearFinished() } }
        }
        items(tasks.reversed(), key = { it.id }) { t ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Artwork(t.track.thumbnail, Modifier.size(56.dp), shape = squircle(14.dp))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(t.track.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (t.status == DlStatus.FAILED) t.error ?: "Falhou" else "${t.track.artist} · ${t.stage}",
                        style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        color = if (t.status == DlStatus.FAILED) MaterialTheme.colorScheme.error else Palette.TextSecondary,
                    )
                    if (t.status == DlStatus.RUNNING || t.status == DlStatus.ENRICHING || t.status == DlStatus.QUEUED) {
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { t.progress }, modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)),
                            color = Color.White, trackColor = Color.White.copy(alpha = 0.15f), drawStopIndicator = {},
                        )
                    }
                }
                when (t.status) {
                    DlStatus.QUEUED, DlStatus.RUNNING, DlStatus.ENRICHING -> IconButtonPlain(Icons.Rounded.Close, 20, Palette.TextSecondary) { app.downloads.cancel(t.id) }
                    DlStatus.FAILED, DlStatus.CANCELED -> IconButtonPlain(Icons.Rounded.Refresh, 22) { app.downloads.retry(t.id) }
                    DlStatus.DONE -> IconButtonPlain(Icons.Rounded.PlayArrow, 24) {
                        library.firstOrNull { it.path == t.path }?.let { app.player.play(listOf(it)) }
                    }
                }
            }
        }
    }
}

