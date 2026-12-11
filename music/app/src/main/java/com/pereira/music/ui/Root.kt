package com.pereira.music.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pereira.music.App
import com.pereira.music.playback.MediaItems
import com.pereira.music.ui.components.Artwork
import com.pereira.music.ui.components.LocalArt
import com.pereira.music.ui.components.LocalHaze
import com.pereira.music.ui.components.glass
import com.pereira.music.ui.components.pressScale
import com.pereira.music.ui.components.progressiveBlur
import com.pereira.music.ui.components.squircle
import com.pereira.music.ui.dialogs.DownloadOptionsDialog
import com.pereira.music.ui.dialogs.PlaylistPickerDialog
import com.pereira.music.ui.downloads.DownloadsScreen
import com.pereira.music.ui.editor.EditorListScreen
import com.pereira.music.ui.editor.EditorScreen
import com.pereira.music.ui.editor.LyricsSyncScreen
import com.pereira.music.ui.home.HomeScreen
import com.pereira.music.ui.library.AlbumScreen
import com.pereira.music.ui.library.ArtistScreen
import com.pereira.music.ui.library.LibraryScreen
import com.pereira.music.ui.library.PlaylistScreen
import com.pereira.music.ui.player.PlayerScreen
import com.pereira.music.ui.search.SearchScreen
import com.pereira.music.ui.settings.AccountsScreen
import com.pereira.music.ui.settings.AppearanceScreen
import com.pereira.music.ui.settings.DownloadSettingsScreen
import com.pereira.music.ui.settings.LastFmScreen
import com.pereira.music.ui.settings.LyricsSettingsScreen
import com.pereira.music.ui.settings.SettingsScreen
import com.pereira.music.ui.settings.UpdatesScreen
import com.pereira.music.ui.theme.LocalSettings
import com.pereira.music.ui.theme.Palette
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

fun audioPermission() = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE

@Composable
fun Root(app: App, initialAction: String?, sharedText: String?) {
    val settings by app.prefs.settings.collectAsState(initial = com.pereira.music.data.Settings())
    val nav = rememberNavController()
    val controller = remember { UiController(app, nav) }
    val haze = rememberHazeState()
    val ctx = LocalContext.current

    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(ctx, audioPermission()) == PackageManager.PERMISSION_GRANTED) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        granted = res[audioPermission()] == true || ContextCompat.checkSelfPermission(ctx, audioPermission()) == PackageManager.PERMISSION_GRANTED
    }
    LaunchedEffect(Unit) {
        if (!granted) {
            val perms = buildList {
                add(audioPermission())
                if (Build.VERSION.SDK_INT >= 33) { add(Manifest.permission.POST_NOTIFICATIONS); add(Manifest.permission.READ_MEDIA_VIDEO) }
            }
            launcher.launch(perms.toTypedArray())
        }
    }
    LaunchedEffect(granted) { if (granted) { app.library.start(); app.player.connect() } }
    LaunchedEffect(initialAction) {
        when (initialAction) {
            "player" -> controller.playerOpen = true
            "downloads" -> controller.go(Routes.DOWNLOADS)
        }
    }
    LaunchedEffect(sharedText) {
        val link = sharedText?.let { Regex("""https?://\S+""").find(it)?.value }
        if (link != null) nav.navigate(Routes.DOWNLOADS + "?link=" + java.net.URLEncoder.encode(link, "UTF-8"))
    }

    CompositionLocalProvider(LocalSettings provides settings, LocalUi provides controller, LocalHaze provides haze) {
        Box(Modifier.fillMaxSize().background(Palette.Background)) {
            Box(Modifier.fillMaxSize().hazeSource(haze)) {
                // dentro da fonte do blur o vidro nao pode amostrar a si mesmo: vira tom translucido
                CompositionLocalProvider(LocalHaze provides null) {
                if (!granted) PermissionScreen { launcher.launch(arrayOf(audioPermission())) }
                else NavHost(
                    nav, startDestination = Routes.HOME,
                    enterTransition = { fadeIn(tween(220)) }, exitTransition = { fadeOut(tween(180)) },
                    popEnterTransition = { fadeIn(tween(220)) }, popExitTransition = { fadeOut(tween(180)) },
                ) {
                    composable(Routes.HOME) { HomeScreen() }
                    composable(Routes.SEARCH) { SearchScreen() }
                    composable(Routes.LIBRARY) { LibraryScreen() }
                    composable(
                        Routes.DOWNLOADS + "?link={link}",
                        arguments = listOf(navArgument("link") { type = NavType.StringType; nullable = true; defaultValue = null }),
                    ) { e -> DownloadsScreen(e.arguments?.getString("link")) }
                    composable(Routes.SETTINGS) { SettingsScreen() }
                    composable(Routes.APPEARANCE) { AppearanceScreen() }
                    composable(Routes.DL_SETTINGS) { DownloadSettingsScreen() }
                    composable(Routes.LYRICS_SETTINGS) { LyricsSettingsScreen() }
                    composable(Routes.LASTFM) { LastFmScreen() }
                    composable(Routes.UPDATES) { UpdatesScreen() }
                    composable(Routes.ACCOUNTS) { AccountsScreen() }
                    composable(Routes.EDITOR) { EditorListScreen() }
                    composable("editor/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                        EditorScreen(e.arguments?.getLong("id") ?: 0L)
                    }
                    composable("lyricsync/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                        LyricsSyncScreen(e.arguments?.getLong("id") ?: 0L)
                    }
                    composable("album/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                        AlbumScreen(e.arguments?.getLong("id") ?: 0L)
                    }
                    composable("artist/{name}") { e ->
                        ArtistScreen(java.net.URLDecoder.decode(e.arguments?.getString("name").orEmpty(), "UTF-8"))
                    }
                    composable("playlist/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                        PlaylistScreen(e.arguments?.getLong("id") ?: 0L)
                    }
                }
                }
            }

            // o "gradiente blur": conteudo some desfocando sob a status bar
            val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            Box(Modifier.fillMaxWidth().height(top + 28.dp).progressiveBlur(fromTop = true))

            // fundo escuro gradual atras da barra para o texto nunca brigar com capa clara
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(170.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000)))),
            )

            Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 10.dp)) {
                MiniPlayer(app)
                Spacer(Modifier.height(10.dp))
                BottomBar(nav)
            }

            CompositionLocalProvider(LocalHaze provides null) {
                PlayerScreen(visible = controller.playerOpen, onClose = { controller.playerOpen = false })
            }

            controller.downloadPrompt?.let { list ->
                DownloadOptionsDialog(list, settings.download, onDismiss = { controller.downloadPrompt = null }) { opts, remember ->
                    controller.downloadPrompt = null
                    list.forEach { app.downloads.enqueue(it, opts) }
                    if (remember) app.scope.launch { app.prefs.setDownload(opts); app.prefs.setAskEachDownload(false) }
                    controller.toast = "Baixando ${list.size} faixa(s)"
                }
            }
            controller.playlistPicker?.let { tracks ->
                PlaylistPickerDialog(tracks, onDismiss = { controller.playlistPicker = null })
            }

            Toast(controller)
        }
    }
}


@Composable
private fun Toast(c: UiController) {
    val app = c.app
    val st by app.player.state.collectAsState()
    LaunchedEffect(st.error) { st.error?.let { c.toast = it; app.player.clearError() } }
    val msg = c.toast
    LaunchedEffect(msg) { if (msg != null) { delay(2600); c.toast = null } }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(msg != null, enter = fadeIn() + slideInVertically { -it }, exit = fadeOut() + slideOutVertically { -it }) {
            Box(
                Modifier.padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp, start = 24.dp, end = 24.dp)
                    .glass(RoundedCornerShape(50), Color(0xCC1E1E24)).padding(horizontal = 18.dp, vertical = 12.dp),
            ) { Text(msg.orEmpty(), style = MaterialTheme.typography.labelLarge) }
        }
    }
}

@Composable
private fun PermissionScreen(onGrant: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center) {
        Text("Suas musicas", style = MaterialTheme.typography.displayMedium)
        Spacer(Modifier.height(12.dp))
        Text(
            "O app toca os arquivos de musica do celular. Para isso precisa da permissao de acesso ao audio.",
            style = MaterialTheme.typography.bodyLarge, color = Palette.TextSecondary,
        )
        Spacer(Modifier.height(24.dp))
        Button(onGrant) { Text("Permitir acesso") }
    }
}

@Composable
private fun MiniPlayer(app: App) {
    val ui = ui()
    val st by app.player.state.collectAsState()
    val favs by app.stats.favorites.collectAsState()
    val item = st.current
    AnimatedVisibility(item != null || st.loadingOnline != null, enter = fadeIn() + slideInVertically { it }, exit = fadeOut() + slideOutVertically { it }) {
        val md = item?.mediaMetadata
        val key = MediaItems.key(item).orEmpty()
        val art: Any? = MediaItems.path(item)?.let { LocalArt(it, null) } ?: md?.artworkUri?.toString()
        val progress by produceState(0f, item, st.isPlaying) {
            while (true) {
                val d = st.durationMs
                value = if (d > 0) (app.player.position.toFloat() / d).coerceIn(0f, 1f) else 0f
                if (!st.isPlaying) break
                withFrameMillis { }
                delay(250)
            }
        }
        val shape = squircle(26.dp)
        Box(
            Modifier.padding(horizontal = 14.dp).fillMaxWidth().height(68.dp)
                .glass(shape).pressScale({ ui.playerOpen = true }),
        ) {
            Row(Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Artwork(art, Modifier.size(48.dp), shape = squircle(13.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(st.loadingOnline?.let { "Carregando $it" } ?: md?.title?.toString().orEmpty(), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(md?.artist?.toString().orEmpty(), style = MaterialTheme.typography.bodySmall, color = Palette.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButtonPlain(if (key in favs) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder) {
                    ui.toggleFavorite(key, md?.artist?.toString().orEmpty(), md?.title?.toString().orEmpty())
                }
                if (st.loadingOnline != null || st.buffering) {
                    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Color.White) }
                } else IconButtonPlain(if (st.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, size = 30) { app.player.toggle() }
                IconButtonPlain(Icons.Rounded.FastForward, size = 28) { app.player.next() }
            }
            Box(Modifier.align(Alignment.BottomStart).padding(horizontal = 22.dp).fillMaxWidth().height(2.dp)) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(progress).clip(RoundedCornerShape(1.dp)).background(Color(0xAAFFFFFF)))
            }
        }
    }
}

@Composable
fun IconButtonPlain(icon: androidx.compose.ui.graphics.vector.ImageVector, size: Int = 24, tint: Color = Color.White, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size.dp))
    }
}

@Composable
private fun BottomBar(nav: androidx.navigation.NavHostController) {
    val ui = ui()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route.orEmpty()
    val tasks by ui.app.downloads.tasks.collectAsState()
    val active = tasks.count { it.status.name in setOf("QUEUED", "RUNNING", "ENRICHING") }
    val items = listOf(
        Triple(Routes.HOME, Icons.Rounded.Home, "Inicio"),
        Triple(Routes.SEARCH, Icons.Rounded.Search, "Buscar"),
        Triple(Routes.LIBRARY, Icons.Rounded.LibraryMusic, "Biblioteca"),
        Triple(Routes.DOWNLOADS, Icons.Rounded.Download, "Downloads"),
    )
    val shape = squircle(30.dp)
    Row(
        Modifier.padding(horizontal = 14.dp).fillMaxWidth().height(66.dp).glass(shape).padding(6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { (r, icon, label) ->
            val selected = route.substringBefore("?") == r || (r == Routes.LIBRARY && (route.startsWith("album") || route.startsWith("artist") || route.startsWith("playlist")))
            Box(
                Modifier.weight(1f).fillMaxHeight().clip(squircle(24.dp))
                    .background(if (selected) Color(0x26FFFFFF) else Color.Transparent)
                    .clickable {
                        ui.playerOpen = false
                        nav.navigate(r) { popUpTo(Routes.HOME) { saveState = true }; launchSingleTop = true; restoreState = true }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, label, tint = if (selected) Color.White else Palette.TextSecondary, modifier = Modifier.size(26.dp))
                if (r == Routes.DOWNLOADS && active > 0) {
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 18.dp).size(16.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) { Text("$active", style = MaterialTheme.typography.labelSmall, color = Color.Black) }
                }
            }
        }
    }
}
