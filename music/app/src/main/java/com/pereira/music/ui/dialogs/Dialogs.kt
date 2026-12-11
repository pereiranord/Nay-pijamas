package com.pereira.music.ui.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pereira.music.core.AudioFormat
import com.pereira.music.core.AudioQuality
import com.pereira.music.core.DownloadOptions
import com.pereira.music.core.VideoQuality
import com.pereira.music.data.OnlineTrack
import com.pereira.music.data.Track
import com.pereira.music.ui.theme.Palette
import com.pereira.music.ui.ui
import kotlinx.coroutines.launch

/** Escolha de formato quando o usuario pediu para perguntar (ou pelo menu "escolhendo formato"). */
@Composable
fun DownloadOptionsDialog(tracks: List<OnlineTrack>, initial: DownloadOptions, onDismiss: () -> Unit, onConfirm: (DownloadOptions, Boolean) -> Unit) {
    var o by remember { mutableStateOf(initial) }
    var remember by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (tracks.size == 1) tracks[0].title else "${tracks.size} faixas") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                DownloadOptionsForm(o) { o = it }
                Row(Modifier.fillMaxWidth().clickable { remember = !remember }, verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(remember, { remember = it })
                    Text("Salvar como padrao e nao perguntar mais", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = { TextButton({ onConfirm(o, remember) }) { Text("Baixar") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancelar") } },
    )
}

@Composable
fun DownloadOptionsForm(o: DownloadOptions, onChange: (DownloadOptions) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Label("Formato do audio")
        AudioFormat.entries.forEach { f -> Radio(f.label, o.format == f) { onChange(o.copy(format = f)) } }
        Label("Qualidade")
        AudioQuality.entries.forEach { q -> Radio(q.label, o.quality == q) { onChange(o.copy(quality = q)) } }
        Toggle("Baixar o videoclipe junto", o.withVideo) { onChange(o.copy(withVideo = it)) }
        if (o.withVideo) VideoQuality.entries.forEach { v -> Radio("Clipe em ${v.label}", o.videoQuality == v) { onChange(o.copy(videoQuality = v)) } }
        Toggle("Embutir letra sincronizada", o.embedLyrics) { onChange(o.copy(embedLyrics = it)) }
        Toggle("Corrigir nome, album, ano e capa", o.enrichMetadata) { onChange(o.copy(enrichMetadata = it)) }
        Toggle("Salvar tambem arquivo .lrc", o.saveLrcFile) { onChange(o.copy(saveLrcFile = it)) }
    }
}

@Composable private fun Label(s: String) = Text(s, style = MaterialTheme.typography.labelLarge, color = Palette.TextSecondary, modifier = Modifier.padding(top = 12.dp, bottom = 2.dp))

@Composable
fun Radio(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected, onClick); Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun Toggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked, onChange)
    }
}

@Composable
fun PlaylistPickerDialog(tracks: List<Track>, onDismiss: () -> Unit) {
    val ui = ui()
    val app = ui.app
    val playlists by app.stats.playlists.collectAsState()
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adicionar a playlist") },
        text = {
            Column {
                LazyColumn(Modifier.heightIn(max = 300.dp)) {
                    items(playlists, key = { it.id }) { p ->
                        Text(
                            p.name, style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.fillMaxWidth().clickable {
                                app.scope.launch { app.stats.addToPlaylist(p.id, tracks) }
                                ui.toast = "Adicionado a ${p.name}"; onDismiss()
                            }.padding(vertical = 12.dp),
                        )
                    }
                }
                OutlinedTextField(name, { name = it }, singleLine = true, placeholder = { Text("Nova playlist") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton({
                if (name.isNotBlank()) {
                    app.scope.launch { val id = app.stats.createPlaylist(name.trim()); app.stats.addToPlaylist(id, tracks) }
                    ui.toast = "Playlist criada"; onDismiss()
                }
            }) { Text("Criar") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Fechar") } },
    )
}
