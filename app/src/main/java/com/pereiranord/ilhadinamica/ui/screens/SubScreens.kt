package com.pereiranord.ilhadinamica.ui.screens

import android.app.KeyguardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.SmartButton
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.SwipeLeft
import androidx.compose.material.icons.rounded.SwipeRight
import androidx.compose.material.icons.rounded.AdsClick
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pereiranord.ilhadinamica.BuildConfig
import com.pereiranord.ilhadinamica.R
import com.pereiranord.ilhadinamica.data.ButtonStyle
import com.pereiranord.ilhadinamica.data.CardDesign
import com.pereiranord.ilhadinamica.data.GestureAction
import com.pereiranord.ilhadinamica.data.HistoryDb
import com.pereiranord.ilhadinamica.data.HistoryEntry
import com.pereiranord.ilhadinamica.data.IconShape
import com.pereiranord.ilhadinamica.data.PlayerBackground
import com.pereiranord.ilhadinamica.data.SetPref
import com.pereiranord.ilhadinamica.data.Settings
import com.pereiranord.ilhadinamica.data.TextSize
import com.pereiranord.ilhadinamica.data.state
import com.pereiranord.ilhadinamica.island.IslandController
import com.pereiranord.ilhadinamica.island.ui.IslandMode
import com.pereiranord.ilhadinamica.ui.LocalNav
import com.pereiranord.ilhadinamica.ui.Route
import com.pereiranord.ilhadinamica.ui.components.ChoiceRow
import com.pereiranord.ilhadinamica.ui.components.Demo
import com.pereiranord.ilhadinamica.ui.components.GhostButton
import com.pereiranord.ilhadinamica.ui.components.GlassField
import com.pereiranord.ilhadinamica.ui.components.GlassPanel
import com.pereiranord.ilhadinamica.ui.components.GlassScaffold
import com.pereiranord.ilhadinamica.ui.components.GlassSwitch
import com.pereiranord.ilhadinamica.ui.components.IconBadge
import com.pereiranord.ilhadinamica.ui.components.IslandPreview
import com.pereiranord.ilhadinamica.ui.components.LocalSheet
import com.pereiranord.ilhadinamica.ui.components.NavRow
import com.pereiranord.ilhadinamica.ui.components.PrimaryButton
import com.pereiranord.ilhadinamica.ui.components.RowDivider
import com.pereiranord.ilhadinamica.ui.components.SectionTitle
import com.pereiranord.ilhadinamica.ui.components.SettingRow
import com.pereiranord.ilhadinamica.ui.components.SettingsGroup
import com.pereiranord.ilhadinamica.ui.components.SliderRow
import com.pereiranord.ilhadinamica.ui.components.StatusPill
import com.pereiranord.ilhadinamica.ui.components.SwitchRow
import com.pereiranord.ilhadinamica.ui.theme.LocalIlha
import com.pereiranord.ilhadinamica.update.UpdateInfo
import com.pereiranord.ilhadinamica.update.Updater
import com.pereiranord.ilhadinamica.util.AppInfo
import com.pereiranord.ilhadinamica.util.Apps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

// ------------------------------------------------------------------ notification style

@Composable
fun NotificationStyleScreen() {
    val ctx = LocalContext.current
    val title = stringResource(R.string.demo_notif_title)
    val text = stringResource(R.string.demo_notif_text)
    val mode = remember(title) { IslandMode.Alerting(Demo.notification(text, title, ctx.getString(R.string.app_name))) }
    GlassScaffold(stringResource(R.string.notif_style)) {
        item { IslandPreview(height = 230, fixed = mode, cycle = false) }
        item {
            var icon by Settings.showAppIcon.state()
            SectionTitle(stringResource(R.string.notif_style))
            SettingsGroup {
                ChoiceRow(stringResource(R.string.ns_design), Settings.cardDesign, CardDesign.entries, Icons.Rounded.Dashboard)
                RowDivider()
                ChoiceRow(stringResource(R.string.ns_icon_shape), Settings.iconShape, IconShape.entries, Icons.Rounded.Category)
                RowDivider()
                ChoiceRow(stringResource(R.string.ns_buttons), Settings.buttonStyle, ButtonStyle.entries, Icons.Rounded.SmartButton)
                RowDivider()
                ChoiceRow(stringResource(R.string.ns_text), Settings.textSize, TextSize.entries, Icons.Rounded.TextFields)
                RowDivider()
                SwitchRow(stringResource(R.string.ns_app_icon), icon, { icon = it }, null, Icons.Rounded.Apps)
            }
            Spacer(Modifier.height(14.dp))
            GhostButton(stringResource(R.string.home_test_notif), Modifier.fillMaxWidth()) { IslandController.alert(mode.alert) }
        }
    }
}

// ------------------------------------------------------------------ app pickers

enum class PickerKind { NOTIFICATIONS, HIDDEN, PROGRESS, GESTURE_APP, SHORTCUT }

@Composable
fun AppPickerScreen(kind: PickerKind) {
    val c = LocalIlha.current
    val ctx = LocalContext.current
    val nav = LocalNav.current
    val apps by produceState<List<AppInfo>?>(null) { value = Apps.launchable(ctx) }
    var query by remember { mutableStateOf("") }
    val setPref: SetPref? = when (kind) {
        PickerKind.NOTIFICATIONS -> Settings.notifApps
        PickerKind.HIDDEN -> Settings.hiddenInApps
        PickerKind.PROGRESS -> Settings.progressApps
        else -> null
    }
    var selected by remember { mutableStateOf(setPref?.get() ?: emptySet()) }
    val title = stringResource(
        when (kind) {
            PickerKind.NOTIFICATIONS -> if (Settings.notifFilterMode.get() == com.pereiranord.ilhadinamica.data.AppFilterMode.ALL_EXCEPT) R.string.notif_blocked_apps else R.string.notif_allowed_apps
            PickerKind.HIDDEN -> R.string.set_hidden_apps
            PickerKind.PROGRESS -> R.string.progress_apps
            PickerKind.GESTURE_APP, PickerKind.SHORTCUT -> R.string.pick_app
        }
    )
    val filtered = apps.orEmpty().filter { query.isBlank() || it.label.contains(query, true) || it.pkg.contains(query, true) }
        .sortedByDescending { it.pkg in selected }

    GlassScaffold(title) {
        item {
            GlassField(query, { query = it }, placeholder = stringResource(R.string.search))
            Spacer(Modifier.height(10.dp))
            if (apps == null) Text(stringResource(R.string.loading), color = c.fg3, modifier = Modifier.padding(8.dp))
        }
        items(filtered, key = { it.pkg }) { app ->
            GlassPanel(Modifier.fillMaxWidth().padding(vertical = 3.dp), radius = 18.dp) {
                Row(
                    Modifier.fillMaxWidth().clickable {
                        when (kind) {
                            PickerKind.GESTURE_APP -> { Settings.gestureLaunchApp.set(app.pkg); nav.pop() }
                            PickerKind.SHORTCUT -> {
                                val list = Settings.shortcuts.get().lines().filter { it.isNotBlank() } + "app:${app.pkg}"
                                Settings.shortcuts.set(list.distinct().joinToString("\n")); nav.pop()
                            }
                            else -> {
                                selected = if (app.pkg in selected) selected - app.pkg else selected + app.pkg
                                setPref?.set(selected)
                                IslandController.settingsChanged()
                            }
                        }
                    }.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (app.icon != null) Image(app.icon.asImageBitmap(), null, Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)))
                    else Box(Modifier.size(38.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(app.label, style = MaterialTheme.typography.titleSmall, color = c.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(app.pkg, style = MaterialTheme.typography.bodySmall, color = c.fg3, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (setPref != null) GlassSwitch(app.pkg in selected, {
                        selected = if (it) selected + app.pkg else selected - app.pkg
                        setPref.set(selected)
                        IslandController.settingsChanged()
                    })
                }
            }
        }
    }
}

// ------------------------------------------------------------------ history

@Composable
fun HistoryScreen() {
    val c = LocalIlha.current
    val ctx = LocalContext.current
    val enabled by Settings.historyEnabled.state()
    var unlocked by remember { mutableStateOf(!Settings.historyLock.get()) }
    var query by remember { mutableStateOf("") }
    var app by remember { mutableStateOf<String?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val keyguard = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == android.app.Activity.RESULT_OK) unlocked = true
    }
    LaunchedEffect(Unit) {
        if (!unlocked) authenticate(ctx, ctx.getString(R.string.history), { unlocked = true }) { i -> keyguard.launch(i) }
    }
    val entries by produceState(emptyList<HistoryEntry>(), query, app, tick, unlocked) {
        value = if (!unlocked) emptyList() else withContext(Dispatchers.IO) { HistoryDb.get(ctx).query(query, app) }
    }
    val apps by produceState(emptyList<Pair<String, String>>(), tick, unlocked) {
        value = if (!unlocked) emptyList() else withContext(Dispatchers.IO) { HistoryDb.get(ctx).apps() }
    }
    val fmt = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }

    GlassScaffold(stringResource(R.string.history), subtitle = stringResource(R.string.history_local)) {
        if (!enabled) {
            item {
                GlassPanel(Modifier.fillMaxWidth(), radius = 24.dp) {
                    Column(Modifier.padding(18.dp)) {
                        IconBadge(Icons.Rounded.History, Color(0xFFFFC46B), 46.dp)
                        Spacer(Modifier.height(12.dp))
                        Text(stringResource(R.string.history_disabled), style = MaterialTheme.typography.titleMedium, color = c.fg)
                        Text(stringResource(R.string.history_keep_d), style = MaterialTheme.typography.bodySmall, color = c.fg2, modifier = Modifier.padding(top = 6.dp))
                        Spacer(Modifier.height(12.dp))
                        PrimaryButton(stringResource(R.string.history_enable)) { Settings.historyEnabled.set(true) }
                    }
                }
            }
            return@GlassScaffold
        }
        if (!unlocked) {
            item {
                GlassPanel(Modifier.fillMaxWidth(), radius = 24.dp) {
                    Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Lock, null, tint = c.accent, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(12.dp))
                        PrimaryButton(stringResource(R.string.unlock)) {
                            authenticate(ctx, ctx.getString(R.string.history), { unlocked = true }) { i -> keyguard.launch(i) }
                        }
                    }
                }
            }
            return@GlassScaffold
        }
        item {
            GlassField(query, { query = it }, placeholder = stringResource(R.string.search))
            Spacer(Modifier.height(10.dp))
            if (apps.isNotEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(stringResource(R.string.all), app == null) { app = null }
                apps.take(3).forEach { (pkg, label) -> Chip(label, app == pkg) { app = if (app == pkg) null else pkg } }
            }
        }
        if (entries.isEmpty()) item {
            Text(stringResource(R.string.history_empty), color = c.fg3, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
        }
        items(entries, key = { it.id }) { e ->
            GlassPanel(Modifier.fillMaxWidth().padding(vertical = 4.dp), radius = 20.dp) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                    val icon = remember(e.pkg) { Apps.icon(ctx, e.pkg) }
                    if (icon != null) Image(icon.asImageBitmap(), null, Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(e.app, style = MaterialTheme.typography.labelMedium, color = c.accent, modifier = Modifier.weight(1f))
                            Text(fmt.format(Date(e.at)), style = MaterialTheme.typography.labelSmall, color = c.fg3)
                        }
                        if (e.title.isNotBlank()) Text(e.title, style = MaterialTheme.typography.titleSmall, color = c.fg)
                        if (e.text.isNotBlank()) Text(e.text, style = MaterialTheme.typography.bodySmall, color = c.fg2)
                    }
                    Icon(Icons.Rounded.Close, null, tint = c.fg3, modifier = Modifier.padding(start = 6.dp).size(20.dp).clickable {
                        scope.launch(Dispatchers.IO) { HistoryDb.get(ctx).delete(e.id); tick++ }
                    })
                }
            }
        }
        if (entries.isNotEmpty()) item {
            Spacer(Modifier.height(10.dp))
            GhostButton(stringResource(R.string.history_clear), Modifier.fillMaxWidth(), Icons.Rounded.DeleteOutline) {
                scope.launch(Dispatchers.IO) { HistoryDb.get(ctx).clear(); tick++ }
            }
        }
    }
}

@Composable
private fun Chip(text: String, on: Boolean, onClick: () -> Unit) {
    val c = LocalIlha.current
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(if (on) c.accent else c.fg.copy(alpha = 0.08f)).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
    ) { Text(text, style = MaterialTheme.typography.labelMedium, color = if (on) c.onAccent else c.fg2, maxLines = 1) }
}

/** Fingerprint/face or the phone's PIN, whatever the phone has. */
private fun authenticate(ctx: android.content.Context, title: String, onOk: () -> Unit, launchKeyguard: (Intent) -> Unit) {
    val km = ctx.getSystemService(KeyguardManager::class.java)
    if (!km.isDeviceSecure) { onOk(); return }
    if (Build.VERSION.SDK_INT >= 30) {
        val prompt = android.hardware.biometrics.BiometricPrompt.Builder(ctx)
            .setTitle(title)
            .setAllowedAuthenticators(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK or android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL)
            .build()
        prompt.authenticate(CancellationSignal(), ctx.mainExecutor, object : android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: android.hardware.biometrics.BiometricPrompt.AuthenticationResult?) = onOk()
        })
    } else {
        @Suppress("DEPRECATION")
        km.createConfirmDeviceCredentialIntent(title, null)?.let(launchKeyguard) ?: onOk()
    }
}

// ------------------------------------------------------------------ what's new + updates

@Composable
fun WhatsNewScreen() {
    val c = LocalIlha.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var releases by remember { mutableStateOf<List<UpdateInfo>?>(null) }
    var loading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(-1f) }
    LaunchedEffect(Unit) {
        if (Updater.supported) { loading = true; releases = Updater.releases(ctx, force = true); loading = false }
    }
    val latest = releases?.firstOrNull()?.takeIf { com.pereiranord.ilhadinamica.update.ReleaseNotes.newer(it.version, BuildConfig.VERSION_NAME) }

    GlassScaffold(stringResource(R.string.whats_new), subtitle = stringResource(R.string.version_x, BuildConfig.VERSION_NAME)) {
        if (Updater.supported) item {
            GlassPanel(Modifier.fillMaxWidth(), radius = 24.dp, tint = if (latest != null) c.accent.copy(alpha = 0.14f) else Color.Unspecified) {
                Column(Modifier.padding(18.dp)) {
                    when {
                        loading -> Text(stringResource(R.string.upd_checking), color = c.fg2)
                        latest != null -> {
                            Text(stringResource(R.string.update_available, latest.version), style = MaterialTheme.typography.titleMedium, color = c.fg)
                            Spacer(Modifier.height(10.dp))
                            if (progress >= 0f) {
                                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(c.fg.copy(alpha = 0.1f))) {
                                    Box(Modifier.fillMaxWidth(progress.coerceIn(0.02f, 1f)).height(8.dp).clip(RoundedCornerShape(4.dp)).background(c.accent))
                                }
                                Text("${(progress * 100).roundToInt()}%", color = c.fg2, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 6.dp))
                            } else PrimaryButton(stringResource(R.string.upd_install), Modifier.fillMaxWidth(), Icons.Rounded.Download, enabled = latest.apkUrl != null) {
                                scope.launch {
                                    progress = 0f
                                    val f = Updater.download(ctx, latest) { progress = it }
                                    progress = -1f
                                    if (f == null) Toast.makeText(ctx, R.string.upd_error, Toast.LENGTH_SHORT).show()
                                    else if (!Updater.install(ctx, f)) Toast.makeText(ctx, R.string.upd_allow, Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                        releases == null || releases!!.isEmpty() && !loading -> {
                            StatusPill(stringResource(R.string.upd_none_found), false)
                            Spacer(Modifier.height(10.dp))
                            GhostButton(stringResource(R.string.upd_check), Modifier.fillMaxWidth(), Icons.Rounded.Sync) {
                                scope.launch { loading = true; releases = Updater.releases(ctx, force = true); loading = false }
                            }
                        }
                        else -> {
                            StatusPill(stringResource(R.string.upd_latest), true)
                            Spacer(Modifier.height(10.dp))
                            GhostButton(stringResource(R.string.upd_check), Modifier.fillMaxWidth(), Icons.Rounded.Sync) {
                                scope.launch { loading = true; releases = Updater.releases(ctx, force = true); loading = false }
                            }
                        }
                    }
                }
            }
        }
        // notes bundled with the app (always there, even without internet)
        item {
            SectionTitle(stringResource(R.string.version_x, BuildConfig.VERSION_NAME))
            GlassPanel(Modifier.fillMaxWidth(), radius = 24.dp) {
                Text(stringResource(R.string.changelog_current), style = MaterialTheme.typography.bodyMedium, color = c.fg2, modifier = Modifier.padding(18.dp))
            }
        }
        val others = releases.orEmpty().filter { it.version != BuildConfig.VERSION_NAME }
        items(others, key = { it.version }) { r ->
            SectionTitle(stringResource(R.string.version_x, r.version) + if (r.publishedAt.isNotBlank()) " · ${r.publishedAt}" else "")
            GlassPanel(Modifier.fillMaxWidth(), radius = 24.dp) {
                Text(r.notes.ifBlank { "—" }, style = MaterialTheme.typography.bodyMedium, color = c.fg2, modifier = Modifier.padding(18.dp))
            }
        }
    }
}

// ------------------------------------------------------------------ gestures

@Composable
fun GesturesScreen() {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val launch by Settings.gestureLaunchApp.state()
    val actions = GestureAction.entries.filter { it != GestureAction.OPEN_ILHA }
    GlassScaffold(stringResource(R.string.gestures), subtitle = stringResource(R.string.gestures_d)) {
        item {
            SectionTitle(stringResource(R.string.gest_active))
            SettingsGroup {
                ChoiceRow(stringResource(R.string.gest_tap), Settings.gestureTap, actions, Icons.Rounded.TouchApp)
                RowDivider()
                ChoiceRow(stringResource(R.string.gest_double), Settings.gestureDoubleTap, actions, Icons.Rounded.AdsClick)
                RowDivider()
                ChoiceRow(stringResource(R.string.gest_long), Settings.gestureLongPress, actions, Icons.Rounded.PanTool)
                RowDivider()
                ChoiceRow(stringResource(R.string.gest_left), Settings.gestureSwipeLeft, actions, Icons.Rounded.SwipeLeft)
                RowDivider()
                ChoiceRow(stringResource(R.string.gest_right), Settings.gestureSwipeRight, actions, Icons.Rounded.SwipeRight)
            }
        }
        item {
            SectionTitle(stringResource(R.string.gest_idle))
            SettingsGroup {
                ChoiceRow(stringResource(R.string.gest_tap), Settings.gestureIdleTap, GestureAction.entries, Icons.Rounded.TouchApp)
                RowDivider()
                ChoiceRow(stringResource(R.string.gest_long), Settings.gestureIdleLongPress, GestureAction.entries, Icons.Rounded.PanTool)
            }
        }
        item {
            SectionTitle(stringResource(R.string.gest_app))
            SettingsGroup {
                NavRow(stringResource(R.string.gest_app), stringResource(R.string.gest_app_d), Icons.Rounded.Apps,
                    value = launch.takeIf { it.isNotBlank() }?.let { Apps.label(ctx, it) } ?: "—") { nav.push(Route.Picker(PickerKind.GESTURE_APP)) }
            }
        }
    }
}

// ------------------------------------------------------------------ player card

@Composable
fun PlayerScreen() {
    val ctx = LocalContext.current
    GlassScaffold(stringResource(R.string.player), subtitle = stringResource(R.string.player_d)) {
        item { IslandPreview(height = 260, fixed = IslandMode.Expanded(Demo.media()), cycle = false) }
        item {
            var colors by Settings.playerCoverColors.state()
            var rotating by Settings.playerCoverRotating.state()
            var eq by Settings.playerEqualizer.state()
            var slider by Settings.playerShowSlider.state()
            var close by Settings.playerCloseDelay.state()
            SectionTitle(stringResource(R.string.player))
            SettingsGroup {
                SwitchRow(stringResource(R.string.pl_colors), colors, { colors = it }, stringResource(R.string.pl_colors_d), Icons.Rounded.Palette, Color(0xFFFF8FB1))
                RowDivider()
                ChoiceRow(stringResource(R.string.pl_background), Settings.playerBackground, PlayerBackground.entries, Icons.Rounded.Wallpaper)
                RowDivider()
                SwitchRow(stringResource(R.string.pl_rotating), rotating, { rotating = it }, stringResource(R.string.pl_rotating_d), Icons.Rounded.Image)
                RowDivider()
                SwitchRow(stringResource(R.string.pl_eq), eq, { eq = it }, null, Icons.Rounded.Equalizer)
                RowDivider()
                SwitchRow(stringResource(R.string.pl_slider), slider, { slider = it }, null, Icons.Rounded.Tune)
                RowDivider()
                SliderRow(stringResource(R.string.pl_close), close.toFloat(), 0f..120f, { close = it.roundToInt() },
                    { if (it < 1f) ctx.getString(R.string.notif_delay_never) else "${it.roundToInt()} s" }, Icons.Rounded.Timer, steps = 5f)
            }
        }
    }
}

// ------------------------------------------------------------------ shortcuts card

@Composable
fun ShortcutsScreen() {
    val c = LocalIlha.current
    val ctx = LocalContext.current
    val nav = LocalNav.current
    val sheet = LocalSheet.current
    var raw by Settings.shortcuts.state()
    val list = raw.lines().filter { it.isNotBlank() }
    GlassScaffold(stringResource(R.string.shortcuts_card), subtitle = stringResource(R.string.shortcuts_card_d)) {
        item {
            SettingsGroup {
                if (list.isEmpty()) Text(stringResource(R.string.shortcuts_empty), color = c.fg3, modifier = Modifier.padding(16.dp))
                list.forEachIndexed { i, e ->
                    val isApp = e.startsWith("app:")
                    val title = if (isApp) Apps.label(ctx, e.removePrefix("app:")) else e.removePrefix("tel:").substringBefore('|')
                    val sub = if (isApp) e.removePrefix("app:") else e.substringAfter('|')
                    SettingRow(title, summary = sub, icon = if (isApp) Icons.Rounded.Apps else Icons.Rounded.Call, tint = if (isApp) c.accent else Color(0xFF5EE6A8)) {
                        Icon(Icons.Rounded.DeleteOutline, null, tint = c.fg3, modifier = Modifier.size(36.dp).clip(RoundedCornerShape(50)).clickable {
                            raw = list.filterIndexed { j, _ -> j != i }.joinToString("\n")
                        }.padding(6.dp))
                    }
                    if (i < list.lastIndex) RowDivider()
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton(stringResource(R.string.sc_add_app), Modifier.weight(1f), Icons.Rounded.Add) { nav.push(Route.Picker(PickerKind.SHORTCUT)) }
                GhostButton(stringResource(R.string.sc_add_contact), Modifier.weight(1f), Icons.Rounded.Call) { sheet.show { ContactSheet { n, p -> raw = (list + "tel:$n|$p").joinToString("\n") } } }
            }
            Text(stringResource(R.string.sc_hint), style = MaterialTheme.typography.bodySmall, color = c.fg3, modifier = Modifier.padding(top = 10.dp, start = 4.dp))
        }
    }
}

@Composable
private fun ContactSheet(onAdd: (String, String) -> Unit) {
    val c = LocalIlha.current
    val sheet = LocalSheet.current
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    Text(stringResource(R.string.sc_add_contact), style = MaterialTheme.typography.titleLarge, color = c.fg)
    Spacer(Modifier.height(12.dp))
    GlassField(name, { name = it.take(30) }, placeholder = stringResource(R.string.sc_name))
    Spacer(Modifier.height(8.dp))
    GlassField(phone, { phone = it.filter { ch -> ch.isDigit() || ch in "+ ()-" }.take(24) }, placeholder = stringResource(R.string.sc_phone),
        keyboard = KeyboardOptions(keyboardType = KeyboardType.Phone))
    Spacer(Modifier.height(16.dp))
    PrimaryButton(stringResource(R.string.add), Modifier.fillMaxWidth(), enabled = name.isNotBlank() && phone.isNotBlank()) {
        onAdd(name.replace('|', ' ').trim(), phone.trim()); sheet.hide()
    }
}

// ------------------------------------------------------------------ about + privacy

@Composable
fun AboutScreen() {
    val c = LocalIlha.current
    val ctx = LocalContext.current
    val sheet = LocalSheet.current
    fun open(url: String) = runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    GlassScaffold(stringResource(R.string.about), subtitle = "${stringResource(R.string.app_name)} ${BuildConfig.VERSION_NAME}") {
        item {
            GlassPanel(Modifier.fillMaxWidth(), radius = 26.dp) {
                Column(Modifier.padding(18.dp)) {
                    listOf(
                        Icons.Rounded.WifiOff to R.string.about_p1,
                        Icons.Rounded.Lock to R.string.about_p2,
                        Icons.Rounded.Favorite to R.string.about_p3,
                    ).forEach { (icon, text) ->
                        Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(icon, c.accent, 34.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(stringResource(text), style = MaterialTheme.typography.bodyMedium, color = c.fg2)
                        }
                    }
                }
            }
        }
        item {
            SectionTitle(stringResource(R.string.about))
            SettingsGroup {
                NavRow(stringResource(R.string.privacy), stringResource(R.string.privacy_short), Icons.Rounded.PrivacyTip, Color(0xFF5EE6A8)) {
                    sheet.show {
                        Text(stringResource(R.string.privacy), style = MaterialTheme.typography.titleLarge, color = c.fg)
                        Spacer(Modifier.height(10.dp))
                        Text(stringResource(R.string.privacy_full), style = MaterialTheme.typography.bodyMedium, color = c.fg2)
                        Spacer(Modifier.height(14.dp))
                        GhostButton(stringResource(R.string.privacy_online), Modifier.fillMaxWidth()) { open(PRIVACY_URL) }
                    }
                }
                RowDivider()
                NavRow(stringResource(R.string.source_code), BuildConfig.UPDATE_REPO, Icons.Rounded.Code) { open("https://github.com/${BuildConfig.UPDATE_REPO}") }
                RowDivider()
                NavRow(stringResource(R.string.licenses), null, Icons.Rounded.FontDownload) {
                    sheet.show {
                        Text(stringResource(R.string.licenses), style = MaterialTheme.typography.titleLarge, color = c.fg)
                        Spacer(Modifier.height(10.dp))
                        Text(LICENSES, style = MaterialTheme.typography.bodySmall, color = c.fg2)
                    }
                }
            }
        }
    }
}

const val PRIVACY_URL = "https://pereiranord.github.io/Nay-pijamas/ilha-dinamica/privacidade.html"

private const val LICENSES = """Inter — SIL Open Font License 1.1 (The Inter Project Authors)
Backdrop (Kyant) — Apache License 2.0
Jetpack Compose, AndroidX, CameraX — Apache License 2.0
ZXing — Apache License 2.0
Kotlin — Apache License 2.0
Material Symbols icons — Apache License 2.0"""

// ------------------------------------------------------------------ diagnostics

@Composable
fun DiagnosticsScreen() {
    val c = LocalIlha.current
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(1000); tick++ } }
    val report = remember(tick) { diagnosticsReport(ctx) }
    val crash = remember(tick) { com.pereiranord.ilhadinamica.util.Diag.lastCrash() }
    GlassScaffold(stringResource(R.string.diag), subtitle = stringResource(R.string.diag_d)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton(stringResource(R.string.diag_restart), Modifier.weight(1f), Icons.Rounded.Sync) {
                    com.pereiranord.ilhadinamica.island.IslandRuntime.restart(ctx)
                }
                PrimaryButton(stringResource(R.string.copy), Modifier.weight(1f)) {
                    val all = report + "\n\n--- log ---\n" + com.pereiranord.ilhadinamica.util.Diag.dump() + (crash?.let { "\n\n--- crash ---\n$it" } ?: "")
                    ctx.getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(android.content.ClipData.newPlainText("Ilha", all))
                    Toast.makeText(ctx, R.string.copied, Toast.LENGTH_SHORT).show()
                }
            }
            Spacer(Modifier.height(12.dp))
            GlassPanel(Modifier.fillMaxWidth(), radius = 22.dp) {
                Text(report, style = MaterialTheme.typography.bodySmall, color = c.fg2, modifier = Modifier.padding(16.dp))
            }
            if (crash != null) {
                SectionTitle(stringResource(R.string.diag_crash))
                GlassPanel(Modifier.fillMaxWidth(), radius = 22.dp, tint = c.danger.copy(alpha = 0.12f)) {
                    Text(crash.take(3000), style = MaterialTheme.typography.bodySmall, color = c.fg2, modifier = Modifier.padding(16.dp))
                }
            }
            SectionTitle(stringResource(R.string.diag_log))
            GlassPanel(Modifier.fillMaxWidth(), radius = 22.dp) {
                Text(com.pereiranord.ilhadinamica.util.Diag.dump().lines().takeLast(60).reversed().joinToString("\n").ifBlank { "—" },
                    style = MaterialTheme.typography.bodySmall, color = c.fg2, modifier = Modifier.padding(16.dp))
            }
        }
    }
}

fun diagnosticsReport(ctx: android.content.Context): String {
    val rt = com.pereiranord.ilhadinamica.island.IslandRuntime
    val env = IslandController.env.value
    val win = rt.mainWindow
    val pm = ctx.packageManager
    val installer = runCatching {
        if (Build.VERSION.SDK_INT >= 30) pm.getInstallSourceInfo(ctx.packageName).installingPackageName
        else @Suppress("DEPRECATION") pm.getInstallerPackageName(ctx.packageName)
    }.getOrNull()
    return buildString {
        appendLine("Versão ${BuildConfig.VERSION_NAME} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · ${Build.MANUFACTURER} ${Build.MODEL}")
        appendLine("Instalado por: ${installer ?: "desconhecido"}")
        appendLine("Ilha ligada: ${Settings.enabled.get()}")
        appendLine("Sobreposição: ${com.pereiranord.ilhadinamica.util.Perms.overlay(ctx)} · Notificações: ${com.pereiranord.ilhadinamica.util.Perms.notificationAccess(ctx)} · Acessibilidade: ${com.pereiranord.ilhadinamica.util.Perms.accessibility(ctx)}")
        appendLine("Configurações restritas liberadas: ${com.pereiranord.ilhadinamica.util.Restricted.allowed(ctx)?.toString() ?: "?"}")
        appendLine("Motor: " + when {
            !rt.running -> "PARADO"
            rt.viaAccessibility -> "rodando (acessibilidade)"
            else -> "rodando (sobreposição)"
        })
        appendLine("Janela: ${if (win?.isShown == true) "aberta " + win.bounds else "fechada"}")
        appendLine("Modo: ${rt.lastMode} · motivo se escondida: ${com.pereiranord.ilhadinamica.island.ui.hiddenReason(env, IslandController.hiddenUntil.value)}")
        appendLine("Ambiente: tela ligada=${env.screenOn} bloqueado=${env.locked} tela cheia=${env.fullscreen} horizontal=${env.landscape} app=${env.foregroundPkg ?: "-"}")
        appendLine("Desfoque entre janelas: ${win?.crossWindowBlur ?: false} · detector de tela cheia desativado: ${rt.probeUnreliable}")
        append("Posição salva: x=${Settings.offsetX.get()} y=${Settings.offsetY.get()} ${Settings.width.get()}x${Settings.height.get()}")
    }
}
