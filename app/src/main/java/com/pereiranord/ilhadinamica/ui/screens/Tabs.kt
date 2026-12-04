package com.pereiranord.ilhadinamica.ui.screens

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhonelinkLock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.Shortcut
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Tonality
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pereiranord.ilhadinamica.BuildConfig
import com.pereiranord.ilhadinamica.R
import com.pereiranord.ilhadinamica.data.Accent
import com.pereiranord.ilhadinamica.data.AppFilterMode
import com.pereiranord.ilhadinamica.data.AppLanguage
import com.pereiranord.ilhadinamica.data.AppTheme
import com.pereiranord.ilhadinamica.data.Backup
import com.pereiranord.ilhadinamica.data.CardType
import com.pereiranord.ilhadinamica.data.EventCategory
import com.pereiranord.ilhadinamica.data.Settings
import com.pereiranord.ilhadinamica.data.SliderKind
import com.pereiranord.ilhadinamica.data.SystemEvent
import com.pereiranord.ilhadinamica.data.state
import com.pereiranord.ilhadinamica.island.EventAlert
import com.pereiranord.ilhadinamica.island.IslandController
import com.pereiranord.ilhadinamica.ui.LocalNav
import com.pereiranord.ilhadinamica.ui.Route
import com.pereiranord.ilhadinamica.ui.components.ChoiceRow
import com.pereiranord.ilhadinamica.ui.components.GhostButton
import com.pereiranord.ilhadinamica.ui.components.GlassField
import com.pereiranord.ilhadinamica.ui.components.GlassPanel
import com.pereiranord.ilhadinamica.ui.components.GlassSwitch
import com.pereiranord.ilhadinamica.ui.components.IconBadge
import com.pereiranord.ilhadinamica.ui.components.LocalSheet
import com.pereiranord.ilhadinamica.ui.components.NavRow
import com.pereiranord.ilhadinamica.ui.components.PrimaryButton
import com.pereiranord.ilhadinamica.ui.components.RowDivider
import com.pereiranord.ilhadinamica.ui.components.SectionTitle
import com.pereiranord.ilhadinamica.ui.components.Segmented
import com.pereiranord.ilhadinamica.ui.components.SettingRow
import com.pereiranord.ilhadinamica.ui.components.SettingsGroup
import com.pereiranord.ilhadinamica.ui.components.SliderRow
import com.pereiranord.ilhadinamica.ui.components.SwitchRow
import com.pereiranord.ilhadinamica.ui.label
import com.pereiranord.ilhadinamica.ui.options
import com.pereiranord.ilhadinamica.ui.theme.LocalIlha
import com.pereiranord.ilhadinamica.update.Updater
import com.pereiranord.ilhadinamica.util.AppLocale
import com.pereiranord.ilhadinamica.util.HeadsUp
import com.pereiranord.ilhadinamica.util.Perms
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private fun cardIcon(t: CardType): Pair<ImageVector, Color> = when (t) {
    CardType.CALL -> Icons.Rounded.Call to Color(0xFF5EE6A8)
    CardType.TIMER -> Icons.Rounded.Timer to Color(0xFFFFC46B)
    CardType.MEDIA -> Icons.Rounded.MusicNote to Color(0xFFFF8FB1)
    CardType.NAVIGATION -> Icons.Rounded.Navigation to Color(0xFF6FD3FF)
    CardType.PROGRESS -> Icons.Rounded.Downloading to Color(0xFF8FC3FF)
    CardType.CHARGING -> Icons.Rounded.BatteryChargingFull to Color(0xFF5EE6A8)
    CardType.FLASHLIGHT -> Icons.Rounded.FlashlightOn to Color(0xFFFFE082)
    CardType.VOLUME -> Icons.Rounded.VolumeUp to Color(0xFFB79CFF)
}

// ------------------------------------------------------------------ cards and notifications

fun LazyListScope.cardsTab() {
    item(key = "cards") {
        val c = LocalIlha.current
        val enabled by Settings.cardsEnabled.state()
        var order by Settings.cardsOrder.state()
        val list = remember(order) { Settings.cardOrder() }
        SectionTitle(stringResource(R.string.cards_dynamic))
        Text(stringResource(R.string.cards_dynamic_d), style = MaterialTheme.typography.bodySmall, color = c.fg3, modifier = Modifier.padding(start = 6.dp, bottom = 8.dp))
        SettingsGroup {
            list.forEachIndexed { i, t ->
                val (icon, tint) = cardIcon(t)
                SettingRow(label(t), icon = icon, tint = tint, onClick = { toggleCard(t) }) {
                    Icon(Icons.Rounded.KeyboardArrowUp, null, tint = if (i > 0) c.fg2 else c.fg3.copy(alpha = 0.3f),
                        modifier = Modifier.size(30.dp).clip(CircleShape).clickable(enabled = i > 0) { order = move(list, i, -1) }.padding(3.dp))
                    Icon(Icons.Rounded.KeyboardArrowDown, null, tint = if (i < list.lastIndex) c.fg2 else c.fg3.copy(alpha = 0.3f),
                        modifier = Modifier.size(30.dp).clip(CircleShape).clickable(enabled = i < list.lastIndex) { order = move(list, i, 1) }.padding(3.dp))
                    Spacer(Modifier.width(6.dp))
                    GlassSwitch(t.name in enabled, { toggleCard(t) })
                }
                if (i < list.lastIndex) RowDivider()
            }
        }
    }
    item(key = "cardopts") {
        val nav = LocalNav.current
        SectionTitle(stringResource(R.string.cards_options))
        SettingsGroup {
            NavRow(stringResource(R.string.player), stringResource(R.string.player_d), Icons.Rounded.MusicNote, Color(0xFFFF8FB1)) { nav.push(Route.Player) }
            RowDivider()
            NavRow(stringResource(R.string.progress_apps), stringResource(R.string.progress_apps_d), Icons.Rounded.Downloading) { nav.push(Route.Picker(PickerKind.PROGRESS)) }
            RowDivider()
            ChoiceRow(stringResource(R.string.slider_card), Settings.sliderKind, SliderKind.entries, Icons.Rounded.Tune, Color(0xFF6FD3FF), stringResource(R.string.slider_card_d))
            RowDivider()
            NavRow(stringResource(R.string.shortcuts_card), stringResource(R.string.shortcuts_card_d), Icons.Rounded.Shortcut, Color(0xFFB79CFF)) { nav.push(Route.Shortcuts) }
            RowDivider()
            NavRow(stringResource(R.string.gestures), stringResource(R.string.gestures_d), Icons.Rounded.Gesture, Color(0xFFFFC46B)) { nav.push(Route.Gestures) }
        }
    }
    item(key = "notif") {
        val nav = LocalNav.current
        val ctx = LocalContext.current
        val sheet = LocalSheet.current
        var on by Settings.notificationsEnabled.state()
        var mode by Settings.notifFilterMode.state()
        var delay by Settings.notifCollapseDelay.state()
        var reply by Settings.quickReply.state()
        var smart by Settings.smartReplies.state()
        var sensitive by Settings.hideSensitiveOnLock.state()
        var headsUp by Settings.hideSystemHeadsUp.state()
        val apps by Settings.notifApps.state()
        SectionTitle(stringResource(R.string.notifications))
        SettingsGroup {
            SwitchRow(stringResource(R.string.notif_show), on, { on = it }, stringResource(R.string.notif_show_d), Icons.Rounded.NotificationsActive, Color(0xFFFFC46B))
            RowDivider()
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Segmented(options(AppFilterMode.entries), mode, { mode = it })
            }
            NavRow(
                stringResource(if (mode == AppFilterMode.ALL_EXCEPT) R.string.notif_blocked_apps else R.string.notif_allowed_apps),
                null, Icons.Rounded.Apps, value = apps.size.toString(),
            ) { nav.push(Route.Picker(PickerKind.NOTIFICATIONS)) }
            RowDivider()
            SliderRow(stringResource(R.string.notif_delay), delay.toFloat(), 0f..30f, { delay = it.roundToInt() },
                { if (it < 1f) ctx.getString(R.string.notif_delay_never) else "${it.roundToInt()} s" }, Icons.Rounded.Timer, steps = 1f)
            RowDivider()
            NavRow(stringResource(R.string.notif_style), stringResource(R.string.notif_style_d), Icons.Rounded.Style, Color(0xFFB79CFF)) { nav.push(Route.NotificationStyle) }
            RowDivider()
            SwitchRow(stringResource(R.string.notif_reply), reply, { reply = it }, stringResource(R.string.notif_reply_d), Icons.Rounded.Reply, Color(0xFF5EE6A8))
            RowDivider()
            SwitchRow(stringResource(R.string.set_smart_replies), smart, { smart = it }, stringResource(R.string.set_smart_replies_d), Icons.Rounded.AutoAwesome, Color(0xFF5EE6A8))
            RowDivider()
            SwitchRow(stringResource(R.string.notif_sensitive), sensitive, { sensitive = it }, stringResource(R.string.notif_sensitive_d), Icons.Rounded.VisibilityOff)
            RowDivider()
            SwitchRow(stringResource(R.string.notif_headsup), headsUp, { v ->
                if (v && !HeadsUp.canChange(ctx)) {
                    sheet.show { AdbSheet() }
                } else {
                    headsUp = v
                    HeadsUp.apply(ctx)
                }
            }, stringResource(R.string.notif_headsup_d), Icons.Rounded.NotificationsOff, Color(0xFFFF8FB1))
        }
    }
    item(key = "history") {
        val nav = LocalNav.current
        val ctx = LocalContext.current
        var on by Settings.historyEnabled.state()
        var days by Settings.historyDays.state()
        var lock by Settings.historyLock.state()
        SectionTitle(stringResource(R.string.history))
        SettingsGroup {
            SwitchRow(stringResource(R.string.history_keep), on, { v ->
                on = v
                if (!v) com.pereiranord.ilhadinamica.data.HistoryDb.get(ctx).clear()
            }, stringResource(R.string.history_keep_d), Icons.Rounded.History, Color(0xFFFFC46B))
            if (on) {
                RowDivider()
                SliderRow(stringResource(R.string.history_days), days.toFloat(), 1f..30f, { days = it.roundToInt() },
                    { ctx.resources.getQuantityString(R.plurals.days, it.roundToInt(), it.roundToInt()) }, steps = 1f)
                RowDivider()
                SwitchRow(stringResource(R.string.history_lock), lock, { lock = it }, stringResource(R.string.history_lock_d), Icons.Rounded.Lock)
                RowDivider()
                NavRow(stringResource(R.string.history_open), null, Icons.Rounded.History) { nav.push(Route.History) }
            }
        }
    }
}

private fun toggleCard(t: CardType) {
    val s = Settings.cardsEnabled.get().toMutableSet()
    if (!s.add(t.name)) s.remove(t.name)
    Settings.cardsEnabled.set(s)
    IslandController.settingsChanged()
}

private fun move(list: List<CardType>, i: Int, d: Int): String {
    val m = list.toMutableList()
    val j = (i + d).coerceIn(0, m.lastIndex)
    m.add(j, m.removeAt(i))
    return m.joinToString(",") { it.name }
}

@Composable
private fun AdbSheet() {
    val c = LocalIlha.current
    val ctx = LocalContext.current
    val cmd = "adb shell pm grant ${ctx.packageName} android.permission.WRITE_SECURE_SETTINGS"
    Text(stringResource(R.string.adb_title), style = MaterialTheme.typography.titleLarge, color = c.fg)
    Spacer(Modifier.height(10.dp))
    Text(stringResource(R.string.adb_text), style = MaterialTheme.typography.bodyMedium, color = c.fg2)
    Spacer(Modifier.height(12.dp))
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.Black.copy(alpha = 0.35f)).padding(12.dp)) {
        Text(cmd, style = MaterialTheme.typography.bodySmall, color = c.accent)
    }
    Spacer(Modifier.height(12.dp))
    GhostButton(stringResource(R.string.copy), Modifier.fillMaxWidth()) {
        val cm = ctx.getSystemService(android.content.ClipboardManager::class.java)
        cm.setPrimaryClip(android.content.ClipData.newPlainText("adb", cmd))
        Toast.makeText(ctx, R.string.copied, Toast.LENGTH_SHORT).show()
    }
}

// ------------------------------------------------------------------ system events

fun LazyListScope.eventsTab() {
    item(key = "evall") {
        val c = LocalIlha.current
        var tick by remember { mutableIntStateOf(0) }
        Text(stringResource(R.string.events_d), style = MaterialTheme.typography.bodySmall, color = c.fg3, modifier = Modifier.padding(start = 6.dp, bottom = 10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton(stringResource(R.string.enable_all), Modifier.weight(1f), Icons.Rounded.Check) { SystemEvent.entries.forEach { it.enabledPref.set(true) }; tick++ }
            GhostButton(stringResource(R.string.disable_all), Modifier.weight(1f)) { SystemEvent.entries.forEach { it.enabledPref.set(false) }; tick++ }
        }
    }
    EventCategory.entries.forEach { cat ->
        val events = SystemEvent.entries.filter { it.category == cat }
        if (events.isEmpty()) return@forEach
        item(key = "cat-${cat.name}") {
            SectionTitle(stringResource(cat.title))
            SettingsGroup {
                events.forEachIndexed { i, e ->
                    EventRow(e)
                    if (i < events.lastIndex) RowDivider()
                }
            }
        }
    }
}

@Composable
private fun EventRow(e: SystemEvent) {
    var on by e.enabledPref.state()
    val sheet = LocalSheet.current
    SettingRow(stringResource(e.title), summary = stringResource(e.summary), icon = e.icon, tint = e.tint, onClick = { sheet.show { EventSheet(e) } }) {
        GlassSwitch(on, { on = it })
    }
}

@Composable
private fun EventSheet(e: SystemEvent) {
    val c = LocalIlha.current
    val ctx = LocalContext.current
    var text by e.customTextPref.state()
    var on by e.enabledPref.state()
    val sheet = LocalSheet.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconBadge(e.icon, e.tint, 46.dp)
        Spacer(Modifier.width(12.dp))
        Text(stringResource(e.title), style = MaterialTheme.typography.titleLarge, color = c.fg, modifier = Modifier.weight(1f))
        GlassSwitch(on, { on = it })
    }
    Spacer(Modifier.height(10.dp))
    Text(stringResource(e.summary), style = MaterialTheme.typography.bodyMedium, color = c.fg2)
    Spacer(Modifier.height(16.dp))
    Text(stringResource(R.string.event_custom_text), style = MaterialTheme.typography.labelLarge, color = c.fg2)
    Spacer(Modifier.height(6.dp))
    GlassField(text, { text = it.take(40) }, placeholder = stringResource(e.shortText))
    Spacer(Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        GhostButton(stringResource(R.string.test), Modifier.weight(1f)) {
            IslandController.alert(EventAlert(e, text.ifBlank { ctx.getString(e.shortText) }, e.icon, e.tint))
        }
        PrimaryButton(stringResource(R.string.done), Modifier.weight(1f)) { sheet.hide() }
    }
}

// ------------------------------------------------------------------ app settings

fun LazyListScope.settingsTab() {
    item(key = "appearance") {
        val c = LocalIlha.current
        var theme by Settings.appTheme.state()
        var accent by Settings.accent.state()
        var corner by Settings.cornerScale.state()
        var reduce by Settings.appReduceMotion.state()
        SectionTitle(stringResource(R.string.set_appearance))
        SettingsGroup {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Text(stringResource(R.string.set_theme), style = MaterialTheme.typography.titleSmall, color = c.fg)
                Spacer(Modifier.height(8.dp))
                Segmented(options(AppTheme.entries), theme, { theme = it })
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.set_accent), style = MaterialTheme.typography.titleSmall, color = c.fg)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Accent.entries.filter { it != Accent.MONET || Build.VERSION.SDK_INT >= 31 }.forEach { a ->
                        val (x, y) = accentSwatch(a)
                        Box(
                            Modifier.size(36.dp).clip(CircleShape)
                                .background(Brush.linearGradient(listOf(x, y)))
                                .border(if (a == accent) 2.5.dp else 0.dp, c.fg, CircleShape)
                                .clickable { accent = a },
                            contentAlignment = Alignment.Center,
                        ) { if (a == accent) Icon(Icons.Rounded.Check, null, tint = Color(0xFF14161B), modifier = Modifier.size(18.dp)) }
                    }
                }
            }
            RowDivider()
            SliderRow(stringResource(R.string.set_corners), corner, 0.4f..1.6f, { corner = it }, { "${(it * 100).roundToInt()}%" }, Icons.Rounded.RoundedCorner, steps = 0.05f)
            RowDivider()
            SwitchRow(stringResource(R.string.set_reduce), reduce, { reduce = it }, null, Icons.Rounded.Animation)
        }
    }
    item(key = "lang") {
        val ctx = LocalContext.current
        SectionTitle(stringResource(R.string.set_language))
        SettingsGroup {
            ChoiceRow(stringResource(R.string.set_language), Settings.language, AppLanguage.entries, Icons.Rounded.Language, Color(0xFF6FD3FF)) {
                AppLocale.apply(ctx, it)
            }
        }
    }
    item(key = "behavior") {
        val nav = LocalNav.current
        val ctx = LocalContext.current
        var full by Settings.hideFullscreen.state()
        var peek by Settings.peekOnStart.state()
        var rotate by Settings.rotateWithDevice.state()
        var lock by Settings.showOnLockscreen.state()
        var vib by Settings.vibration.state()
        var vibS by Settings.vibrationStrength.state()
        var sound by Settings.sound.state()
        var quiet by Settings.quietHours.state()
        var qs by Settings.quietStart.state()
        var qe by Settings.quietEnd.state()
        val hidden by Settings.hiddenInApps.state()
        SectionTitle(stringResource(R.string.set_behavior))
        SettingsGroup {
            SwitchRow(stringResource(R.string.set_peek), peek, { peek = it }, stringResource(R.string.set_peek_d), Icons.Rounded.OpenInFull, Color(0xFF6FD3FF))
            RowDivider()
            SwitchRow(stringResource(R.string.set_fullscreen), full, { full = it }, stringResource(R.string.set_fullscreen_d), Icons.Rounded.Fullscreen)
            RowDivider()
            NavRow(stringResource(R.string.set_hidden_apps), stringResource(R.string.set_hidden_apps_d), Icons.Rounded.VisibilityOff, value = hidden.size.toString()) {
                nav.push(Route.Picker(PickerKind.HIDDEN))
            }
            RowDivider()
            SwitchRow(stringResource(R.string.set_rotate), rotate, { rotate = it }, stringResource(R.string.set_rotate_d), Icons.Rounded.ScreenRotation)
            RowDivider()
            SwitchRow(stringResource(R.string.set_lockscreen), lock, { lock = it },
                stringResource(if (Perms.accessibility(ctx)) R.string.set_lockscreen_d else R.string.needs_accessibility), Icons.Rounded.PhonelinkLock)
            RowDivider()
            SwitchRow(stringResource(R.string.set_vibration), vib, { vib = it }, null, Icons.Rounded.Vibration, Color(0xFFFFC46B))
            if (vib) SliderRow(stringResource(R.string.set_vibration_strength), vibS.toFloat(), 1f..3f, { vibS = it.roundToInt() },
                { ctx.getString(listOf(R.string.weak, R.string.medium, R.string.strong)[it.roundToInt() - 1]) }, steps = 1f)
            RowDivider()
            SwitchRow(stringResource(R.string.set_sound), sound, { sound = it }, null, Icons.Rounded.VolumeUp, Color(0xFFFFC46B))
            RowDivider()
            SwitchRow(stringResource(R.string.set_quiet), quiet, { quiet = it }, stringResource(R.string.set_quiet_d), Icons.Rounded.Bedtime, Color(0xFFB79CFF))
            if (quiet) {
                SliderRow(stringResource(R.string.set_quiet_start), qs.toFloat(), 0f..1425f, { qs = it.roundToInt() }, ::hhmm, steps = 15f)
                SliderRow(stringResource(R.string.set_quiet_end), qe.toFloat(), 0f..1425f, { qe = it.roundToInt() }, ::hhmm, steps = 15f)
            }
        }
    }
    item(key = "automation") {
        val c = LocalIlha.current
        var on by Settings.allowAutomation.state()
        SectionTitle(stringResource(R.string.set_automation))
        SettingsGroup {
            SwitchRow(stringResource(R.string.set_automation), on, { on = it }, stringResource(R.string.set_automation_d), Icons.Rounded.SettingsRemote, Color(0xFF5EE6A8))
            if (on) Text(
                "com.pereiranord.ilhadinamica.SHOW\n  text, trailing, color (#RRGGBB), duration (ms)\ncom.pereiranord.ilhadinamica.HIDE",
                style = MaterialTheme.typography.bodySmall, color = c.accent, modifier = Modifier.padding(start = 66.dp, end = 14.dp, bottom = 12.dp),
            )
        }
    }
    item(key = "system") {
        val nav = LocalNav.current
        val ctx = LocalContext.current
        SectionTitle(stringResource(R.string.set_system))
        SettingsGroup {
            NavRow(stringResource(R.string.perm_title), stringResource(R.string.perm_short), Icons.Rounded.Security) { nav.push(Route.Permissions(false)) }
            RowDivider()
            NavRow(stringResource(R.string.diag), stringResource(R.string.diag_d), Icons.Rounded.Info, Color(0xFFFFC46B)) { nav.push(Route.Diagnostics) }
            RowDivider()
            NavRow(stringResource(R.string.perm_battery), stringResource(R.string.perm_battery_d), Icons.Rounded.BatteryChargingFull, Color(0xFF5EE6A8)) {
                Perms.start(ctx, Perms.batteryIntent())
            }
        }
    }
    item(key = "backup") {
        val ctx = LocalContext.current
        val scope = rememberCoroutineScope()
        val sheet = LocalSheet.current
        val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) scope.launch {
                val ok = Backup.export(ctx, uri)
                Toast.makeText(ctx, if (ok) R.string.backup_saved else R.string.backup_error, Toast.LENGTH_SHORT).show()
            }
        }
        val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) scope.launch {
                val ok = Backup.import(ctx, uri)
                IslandController.settingsChanged()
                Toast.makeText(ctx, if (ok) R.string.backup_restored else R.string.backup_error, Toast.LENGTH_SHORT).show()
            }
        }
        SectionTitle(stringResource(R.string.set_backup))
        SettingsGroup {
            NavRow(stringResource(R.string.backup_export), stringResource(R.string.backup_export_d), Icons.Rounded.Backup) { export.launch("ilha-dinamica-backup.json") }
            RowDivider()
            NavRow(stringResource(R.string.backup_import), null, Icons.Rounded.Restore) { import.launch(arrayOf("application/json", "text/plain", "*/*")) }
            RowDivider()
            NavRow(stringResource(R.string.presets), stringResource(R.string.presets_d), Icons.Rounded.Palette, Color(0xFFB79CFF)) { sheet.show { PresetsSheet() } }
        }
    }
    if (Updater.supported) item(key = "updates") {
        val nav = LocalNav.current
        var auto by Settings.autoCheckUpdates.state()
        SectionTitle(stringResource(R.string.set_updates))
        SettingsGroup {
            SwitchRow(stringResource(R.string.upd_auto), auto, { auto = it }, stringResource(R.string.upd_auto_d), Icons.Rounded.Update)
            RowDivider()
            NavRow(stringResource(R.string.upd_check), null, Icons.Rounded.Download) { nav.push(Route.WhatsNew) }
        }
    }
    item(key = "about") {
        val nav = LocalNav.current
        SectionTitle(stringResource(R.string.about))
        SettingsGroup {
            NavRow(stringResource(R.string.whats_new), null, Icons.Rounded.Tonality, Color(0xFFB79CFF)) { nav.push(Route.WhatsNew) }
            RowDivider()
            NavRow(stringResource(R.string.about), "${stringResource(R.string.app_name)} ${BuildConfig.VERSION_NAME}", Icons.Rounded.Info) { nav.push(Route.About) }
        }
    }
}

private fun hhmm(v: Float): String { val m = v.roundToInt(); return "%02d:%02d".format(m / 60, m % 60) }

private fun accentSwatch(a: Accent): Pair<Color, Color> = when (a) {
    Accent.AURORA -> Color(0xFF8FC3FF) to Color(0xFFB79CFF)
    Accent.SKY -> Color(0xFF6CB8FF) to Color(0xFF6FE3FF)
    Accent.VIOLET -> Color(0xFFB79CFF) to Color(0xFFF0A6FF)
    Accent.MINT -> Color(0xFF5EE6A8) to Color(0xFF6FD3FF)
    Accent.AMBER -> Color(0xFFFFC857) to Color(0xFFFF9F6B)
    Accent.ROSE -> Color(0xFFFF8FB1) to Color(0xFFFFB38A)
    Accent.MONET -> Color(0xFFE0E0E0) to Color(0xFF9E9E9E)
}

@Composable
private fun PresetsSheet() {
    val c = LocalIlha.current
    val sheet = LocalSheet.current
    val ctx = LocalContext.current
    Text(stringResource(R.string.presets), style = MaterialTheme.typography.titleLarge, color = c.fg)
    Spacer(Modifier.height(6.dp))
    Text(stringResource(R.string.presets_d), style = MaterialTheme.typography.bodySmall, color = c.fg2)
    Spacer(Modifier.height(12.dp))
    Backup.presets.forEach { p ->
        SettingRow(stringResource(p.title), summary = stringResource(p.summary), icon = Icons.Rounded.Palette, onClick = {
            p.apply()
            IslandController.settingsChanged()
            Toast.makeText(ctx, R.string.preset_applied, Toast.LENGTH_SHORT).show()
            sheet.hide()
        })
    }
}

