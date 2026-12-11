package com.pereira.music.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.pereira.music.BuildConfig
import com.pereira.music.ui.Routes
import com.pereira.music.ui.components.ContentPadding
import com.pereira.music.ui.components.ScreenHeader
import com.pereira.music.ui.components.SquircleShape
import com.pereira.music.ui.components.glass
import com.pereira.music.ui.components.squircle
import com.pereira.music.ui.dialogs.DownloadOptionsForm
import com.pereira.music.ui.dialogs.Toggle
import com.pereira.music.ui.theme.LocalSettings
import com.pereira.music.ui.theme.Palette
import com.pereira.music.ui.ui
import com.pereira.music.update.UpdateState
import kotlinx.coroutines.launch

@Composable
private fun Group(content: @Composable () -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().glass(squircle(24.dp), Color(0x22FFFFFF), border = false).padding(vertical = 6.dp)) { content() }
}

@Composable
private fun NavRow(icon: ImageVector, title: String, subtitle: String? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Palette.TextSecondary)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Palette.TextTertiary)
    }
}

@Composable
private fun Note(text: String) = Text(text, style = MaterialTheme.typography.bodySmall, color = Palette.TextSecondary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))

fun hasAllFilesAccess(): Boolean = Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageManager()

@Composable
fun SettingsScreen() {
    val ui = ui()
    val s = LocalSettings.current
    val ctx = LocalContext.current
    val update by ui.app.updater.state.collectAsState()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = ContentPadding) {
        item { ScreenHeader("Ajustes", back = true) }
        item {
            Group {
                NavRow(Icons.Rounded.Palette, "Aparencia", "Vidro, desfoque, cantos, karaoke") { ui.go(Routes.APPEARANCE) }
                NavRow(Icons.Rounded.Download, "Downloads", "${s.download.format.name} · " + if (s.askEachDownload) "pergunta toda vez" else "sem perguntar") { ui.go(Routes.DL_SETTINGS) }
                NavRow(Icons.Rounded.Lyrics, "Letras", "LRCLIB, NetEase e Kugou, nessa ordem") { ui.go(Routes.LYRICS_SETTINGS) }
                NavRow(Icons.Rounded.EditNote, "Editor de metadados", "Nome, artista, capa, letra embutida") { ui.go(Routes.EDITOR) }
            }
        }
        item {
            Group {
                NavRow(Icons.Rounded.Radio, "Last.fm", if (s.lastFmConnected) "Conectado como ${s.lastFmUser}" else "Scrobble das suas reproducoes") { ui.go(Routes.LASTFM) }
                NavRow(Icons.Rounded.AccountCircle, "Spotify e YouTube Music", "Importar playlists") { ui.go(Routes.ACCOUNTS) }
            }
        }
        item {
            Group {
                NavRow(
                    Icons.Rounded.SystemUpdate, "Atualizacoes",
                    when (val u = update) { is UpdateState.Available -> "Nova versao: ${u.release.tag.removePrefix("music-v")}"; else -> "Versao ${BuildConfig.VERSION_NAME}" },
                ) { ui.go(Routes.UPDATES) }
                NavRow(Icons.Rounded.Folder, "Acesso aos arquivos", if (hasAllFilesAccess()) "Liberado: o editor pode gravar nas musicas" else "Necessario para editar tags das musicas") {
                    if (Build.VERSION.SDK_INT >= 30) {
                        runCatching { ctx.startActivity(Intent(AndroidSettings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${ctx.packageName}"))) }
                            .onFailure { ctx.startActivity(Intent(AndroidSettings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)) }
                    }
                }
                NavRow(Icons.Rounded.Info, "Sobre", "Pereira Music ${BuildConfig.VERSION_NAME} · GPL-3.0") {}
            }
        }
    }
}

@Composable
fun AppearanceScreen() {
    val ui = ui()
    val s = LocalSettings.current
    val p = ui.app.prefs
    val scope = rememberCoroutineScope()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = ContentPadding) {
        item { ScreenHeader("Aparencia", back = true) }
        item {
            Group {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Toggle("Vidro desfocado (barras e mini-player)", s.blurEnabled) { scope.launch { p.setBlur(it) } }
                    if (Build.VERSION.SDK_INT < 31) Text("Seu Android desenha o vidro sem desfoque (o desfoque em tempo real precisa do Android 12).", style = MaterialTheme.typography.bodySmall, color = Palette.TextSecondary)
                    Text("Intensidade do desfoque", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 10.dp))
                    Slider(s.blurStrength, { scope.launch { p.setBlurStrength(it) } }, valueRange = 0.4f..1.8f)
                    Toggle("Letra palavra por palavra (karaoke)", s.karaoke) { scope.launch { p.setKaraoke(it) } }
                }
            }
        }
        item {
            Group {
                Column(Modifier.padding(16.dp)) {
                    Text("Suavidade dos cantos", style = MaterialTheme.typography.bodyMedium)
                    Slider(s.cornerSmoothing, { scope.launch { p.setCorner(it) } })
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(90.dp).background(Brush(), SquircleShape(22.dp, s.cornerSmoothing)))
                        Text(
                            if (s.cornerSmoothing < 0.15f) "Canto comum (arco de circulo)" else if (s.cornerSmoothing > 0.8f) "Squircle cheio" else "Canto continuo",
                            style = MaterialTheme.typography.bodySmall, color = Palette.TextSecondary,
                        )
                    }
                }
            }
        }
    }
}

private fun Brush() = androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFFF08080), Color(0xFF7A5CFF)))

@Composable
fun DownloadSettingsScreen() {
    val ui = ui()
    val app = ui.app
    val s = LocalSettings.current
    val scope = rememberCoroutineScope()
    var ytdlpVersion by remember { mutableStateOf(app.ytdl.version()) }
    var updating by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = ContentPadding) {
        item { ScreenHeader("Downloads", back = true) }
        item { Note("Escolha uma vez e o app nao pergunta mais. O formato fica salvo aqui.") }
        item {
            Group {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Toggle("Perguntar formato a cada download", s.askEachDownload) { scope.launch { app.prefs.setAskEachDownload(it) } }
                    DownloadOptionsForm(s.download) { o -> scope.launch { app.prefs.setDownload(o) } }
                }
            }
        }
        item {
            Group {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Toggle("Buscar so musicas (YouTube Music)", s.searchMusicOnly) { scope.launch { app.prefs.setSearchMusicOnly(it) } }
                    Text("Desligado, a busca mostra qualquer video do YouTube (ao vivo, covers, versoes de fa).", style = MaterialTheme.typography.bodySmall, color = Palette.TextSecondary)
                    Spacer(Modifier.height(10.dp))
                    Text("Pasta: Music/Pereira Music · clipes em Movies/Pereira Music", style = MaterialTheme.typography.bodySmall, color = Palette.TextSecondary)
                }
            }
        }
        item {
            Group {
                Column(Modifier.padding(16.dp)) {
                    Text("yt-dlp", style = MaterialTheme.typography.titleSmall)
                    Text("Versao $ytdlpVersion", style = MaterialTheme.typography.bodySmall, color = Palette.TextSecondary)
                    Text("O YouTube muda o site com frequencia. Quando busca ou download falhar, atualize aqui; nao precisa de APK novo.", style = MaterialTheme.typography.bodySmall, color = Palette.TextSecondary, modifier = Modifier.padding(vertical = 8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button({
                            updating = true; msg = null
                            scope.launch {
                                msg = runCatching { if (app.ytdl.update()) "Atualizado" else "Ja esta na versao mais nova" }.getOrElse { "Falhou: ${it.message}" }
                                app.prefs.setYtDlpUpdated(System.currentTimeMillis())
                                ytdlpVersion = app.ytdl.version(); updating = false
                            }
                        }, enabled = !updating) { Text("Atualizar agora") }
                        if (updating) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    }
                    msg?.let { Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp)) }
                    Toggle("Atualizar sozinho uma vez por semana", s.autoUpdateYtDlp) { scope.launch { app.prefs.setAutoYtDlp(it) } }
                }
            }
        }
    }
}

@Composable
fun LyricsSettingsScreen() {
    val ui = ui()
    val s = LocalSettings.current
    val scope = rememberCoroutineScope()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = ContentPadding) {
        item { ScreenHeader("Letras", back = true) }
        item {
            Group {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Toggle("Buscar letra na internet", s.lyricsOnline) { scope.launch { ui.app.prefs.setLyricsOnline(it) } }
                    Toggle("Karaoke palavra por palavra", s.karaoke) { scope.launch { ui.app.prefs.setKaraoke(it) } }
                }
            }
        }
        item {
            Note(
                "Ordem de busca: letra embutida no arquivo > arquivo .lrc ao lado > cache > LRCLIB > NetEase > Kugou. " +
                    "Se um falha ou nao tem, passa pro proximo. Letra sincronizada de qualquer um ganha de texto sem tempo. " +
                    "NetEase costuma ter palavra por palavra.",
            )
        }
        item { Note("Letra errada? Abra o editor de metadados da faixa, escolha outra versao ou sincronize na mao.") }
    }
}

@Composable
fun LastFmScreen() {
    val ui = ui()
    val app = ui.app
    val s = LocalSettings.current
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    var key by remember(s.lastFmApiKey) { mutableStateOf(s.lastFmApiKey) }
    var secret by remember(s.lastFmSecret) { mutableStateOf(s.lastFmSecret) }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = ContentPadding) {
        item { ScreenHeader("Last.fm", back = true) }
        if (s.lastFmConnected) {
            item {
                Group {
                    Column(Modifier.padding(16.dp)) {
                        Text("Conectado como ${s.lastFmUser}", style = MaterialTheme.typography.titleMedium)
                        Toggle("Fazer scrobble", s.scrobbleEnabled) { scope.launch { app.prefs.setScrobble(it) } }
                        Text("Conta quando voce ouve metade da musica ou 4 minutos. Sem internet, guarda e envia depois. Favoritar aqui da \"love\" la.", style = MaterialTheme.typography.bodySmall, color = Palette.TextSecondary)
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton({ scope.launch { app.lastFm.logout() } }) { Text("Desconectar") }
                    }
                }
            }
        } else {
            item { Note("1. Crie uma chave de API (uso pessoal, gratis). O app fica com ela so neste celular.") }
            item {
                Box(Modifier.padding(horizontal = 20.dp)) {
                    OutlinedButton({ ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.last.fm/api/account/create"))) }) { Text("Abrir last.fm/api/account/create") }
                }
            }
            item {
                Group {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(key, { key = it }, label = { Text("API key") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(secret, { secret = it }, label = { Text("Shared secret") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            item { Note("2. Entre com sua conta do Last.fm.") }
            item {
                Group {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(user, { user = it }, label = { Text("Usuario") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(
                            pass, { pass = it }, label = { Text("Senha") }, singleLine = true, visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth(),
                        )
                        Text("A senha vai uma vez para o Last.fm em troca de uma sessao; ela nao fica salva.", style = MaterialTheme.typography.bodySmall, color = Palette.TextSecondary)
                        Button({
                            busy = true; msg = null
                            scope.launch {
                                app.prefs.setLastFmApp(key, secret)
                                msg = runCatching { "Conectado como " + app.lastFm.login(user.trim(), pass) }.getOrElse { "Nao conectou: ${it.message}" }
                                pass = ""; busy = false
                            }
                        }, enabled = !busy && key.isNotBlank() && secret.isNotBlank() && user.isNotBlank() && pass.isNotBlank()) { Text(if (busy) "Conectando..." else "Conectar") }
                        msg?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    }
                }
            }
        }
    }
}

@Composable
fun UpdatesScreen() {
    val ui = ui()
    val app = ui.app
    val s = LocalSettings.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val st by app.updater.state.collectAsState()
    LaunchedEffect(Unit) { if (st is UpdateState.Idle) app.updater.check() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = ContentPadding) {
        item { ScreenHeader("Atualizacoes", back = true) }
        item {
            Group {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Versao instalada: ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleSmall)
                    when (val u = st) {
                        UpdateState.Idle, UpdateState.Checking -> Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp); Spacer(Modifier.width(10.dp)); Text("Procurando no GitHub...")
                        }
                        UpdateState.UpToDate -> Text("Voce esta na versao mais nova.", color = Palette.TextSecondary)
                        is UpdateState.Failed -> Text(u.message, color = MaterialTheme.colorScheme.error)
                        is UpdateState.Available -> {
                            Text("Nova versao ${u.release.tag.removePrefix("music-v")}", style = MaterialTheme.typography.titleMedium)
                            if (u.release.notes.isNotBlank()) Text(u.release.notes.take(1500), style = MaterialTheme.typography.bodySmall, color = Palette.TextSecondary)
                            Button({ scope.launch { app.updater.download(u.release) } }) { Text("Baixar (${u.release.apkSize / 1_000_000} MB)") }
                        }
                        is UpdateState.Downloading -> {
                            Text("Baixando ${(u.progress * 100).toInt()}%")
                            LinearProgressIndicator(progress = { u.progress }, modifier = Modifier.fillMaxWidth())
                        }
                        is UpdateState.ReadyToInstall -> {
                            Text("Pronto para instalar ${u.release.tag.removePrefix("music-v")}")
                            Button({
                                if (app.updater.canInstall()) ctx.startActivity(app.updater.installIntent(u.file))
                                else ctx.startActivity(app.updater.installPermissionIntent())
                            }) { Text(if (app.updater.canInstall()) "Instalar" else "Permitir instalar atualizacoes") }
                        }
                    }
                    OutlinedButton({ scope.launch { app.updater.check() } }) { Text("Procurar de novo") }
                    Toggle("Procurar sozinho ao abrir o app", s.autoUpdateCheck) { scope.launch { app.prefs.setAutoUpdate(it) } }
                }
            }
        }
        item { Note("As versoes saem como Releases \"music-v...\" no GitHub (pereiranord/Nay-pijamas). Seus dados ficam: a atualizacao instala por cima.") }
    }
}

@Composable
fun AccountsScreen() {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = ContentPadding) {
        item { ScreenHeader("Contas", back = true) }
        item {
            Group {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Spotify e YouTube Music", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Ainda nao conectado nesta versao. O login exige registrar o app no painel de desenvolvedor do Spotify e no Google Cloud " +
                            "(gera um client ID seu). Com eles, a proxima versao importa suas playlists casando com as musicas do celular e baixa o que faltar.",
                        style = MaterialTheme.typography.bodyMedium, color = Palette.TextSecondary,
                    )
                    Text(
                        "Enquanto isso: cole o link de uma playlist do YouTube Music na aba Downloads e ela e baixada inteira.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}
