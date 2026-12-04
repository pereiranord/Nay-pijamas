package com.pereiranord.ilhadinamica.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BorderOuter
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DataSaverOn
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lens
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.ViewDay
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.pereiranord.ilhadinamica.R
import com.pereiranord.ilhadinamica.data.CollapsedMode
import com.pereiranord.ilhadinamica.data.IslandEffect
import com.pereiranord.ilhadinamica.data.IslandStyle
import com.pereiranord.ilhadinamica.data.MotionPreset
import com.pereiranord.ilhadinamica.data.Settings
import com.pereiranord.ilhadinamica.data.SystemEvent
import com.pereiranord.ilhadinamica.data.state
import com.pereiranord.ilhadinamica.island.EventAlert
import com.pereiranord.ilhadinamica.island.IslandController
import com.pereiranord.ilhadinamica.service.IslandOverlayService
import com.pereiranord.ilhadinamica.ui.LocalNav
import com.pereiranord.ilhadinamica.ui.Route
import com.pereiranord.ilhadinamica.ui.components.ChoiceRow
import com.pereiranord.ilhadinamica.ui.components.Demo
import com.pereiranord.ilhadinamica.ui.components.GhostButton
import com.pereiranord.ilhadinamica.ui.components.GlassPanel
import com.pereiranord.ilhadinamica.ui.components.GlassScaffold
import com.pereiranord.ilhadinamica.ui.components.GlassSwitch
import com.pereiranord.ilhadinamica.ui.components.IslandPreview
import com.pereiranord.ilhadinamica.ui.components.JellyTabBar
import com.pereiranord.ilhadinamica.ui.components.NavRow
import com.pereiranord.ilhadinamica.ui.components.RowDivider
import com.pereiranord.ilhadinamica.ui.components.SectionTitle
import com.pereiranord.ilhadinamica.ui.components.Segmented
import com.pereiranord.ilhadinamica.ui.components.SettingsGroup
import com.pereiranord.ilhadinamica.ui.components.SliderRow
import com.pereiranord.ilhadinamica.ui.components.StatusPill
import com.pereiranord.ilhadinamica.ui.components.SwitchRow
import com.pereiranord.ilhadinamica.ui.components.TabItem
import com.pereiranord.ilhadinamica.ui.options
import com.pereiranord.ilhadinamica.ui.theme.LocalIlha
import com.pereiranord.ilhadinamica.update.Updater
import com.pereiranord.ilhadinamica.util.Perms
import kotlin.math.roundToInt

/** The five tabs under the floating jelly glass bar. */
@Composable
fun MainScreen() {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val lists = List(5) { rememberLazyListState() }
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val tabs = listOf(
        TabItem(stringResource(R.string.tab_home), Icons.Rounded.Home),
        TabItem(stringResource(R.string.tab_island), Icons.Rounded.Lens),
        TabItem(stringResource(R.string.tab_cards), Icons.Rounded.Widgets),
        TabItem(stringResource(R.string.tab_events), Icons.Rounded.NotificationsActive),
        TabItem(stringResource(R.string.tab_settings), Icons.Rounded.Settings),
    )
    val titles = listOf(R.string.app_name, R.string.tab_island_title, R.string.tab_cards_title, R.string.tab_events_title, R.string.tab_settings)
    val ctx = LocalContext.current
    val updates = remember { mutableStateOf<com.pereiranord.ilhadinamica.update.UpdateInfo?>(null) }
    LaunchedEffect(Unit) { updates.value = Updater.checkIfDue(ctx) }

    GlassScaffold(
        title = stringResource(titles[tab]),
        showBack = false,
        listState = lists[tab],
        bottomPadding = 110.dp,
        overlay = {
            Box(Modifier.fillMaxSize().padding(start = 18.dp, end = 18.dp, bottom = bottom + 14.dp), contentAlignment = Alignment.BottomCenter) {
                JellyTabBar(tabs, tab, { tab = it })
            }
        },
    ) {
        when (tab) {
            0 -> homeTab(updates.value)
            1 -> islandTab()
            2 -> cardsTab()
            3 -> eventsTab()
            else -> settingsTab()
        }
    }
}

// ------------------------------------------------------------------ home

private fun LazyListScope.homeTab(update: com.pereiranord.ilhadinamica.update.UpdateInfo?) {
    item(key = "status") {
        val c = LocalIlha.current
        val ctx = LocalContext.current
        val nav = LocalNav.current
        var enabled by Settings.enabled.state()
        var tick by remember { mutableIntStateOf(0) }
        LifecycleResumeEffect(Unit) { tick++; onPauseOrDispose { } }
        val ready = remember(tick) { Perms.overlay(ctx) && Perms.notificationAccess(ctx) }
        val access = remember(tick) { Perms.accessibility(ctx) }
        GlassPanel(Modifier.fillMaxWidth().padding(top = 6.dp), radius = 28.dp) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(if (enabled) R.string.home_on else R.string.home_off), style = MaterialTheme.typography.titleLarge, color = c.fg)
                        Spacer(Modifier.height(6.dp))
                        if (!enabled) StatusPill(stringResource(R.string.home_paused), false)
                        else if (ready) StatusPill(stringResource(R.string.home_ready), true)
                        else StatusPill(stringResource(R.string.home_missing), false)
                    }
                    GlassSwitch(enabled, {
                        enabled = it
                        if (it) IslandOverlayService.startIfAllowed(ctx) else IslandOverlayService.stop(ctx)
                        IslandController.settingsChanged()
                    })
                }
                if (!ready) {
                    Spacer(Modifier.height(12.dp))
                    GhostButton(stringResource(R.string.home_fix), Modifier.fillMaxWidth()) { nav.push(Route.Permissions(false)) }
                }
                if (enabled && ready && !com.pereiranord.ilhadinamica.island.IslandRuntime.running) {
                    Spacer(Modifier.height(12.dp))
                    GhostButton(stringResource(R.string.home_diag), Modifier.fillMaxWidth()) { nav.push(Route.Diagnostics) }
                }
                if (enabled && ready && !access) {
                    // without the accessibility service the island is an ordinary overlay, drawn under the status bar
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.home_under_bar), style = MaterialTheme.typography.bodyMedium, color = c.fg2)
                    Spacer(Modifier.height(8.dp))
                    GhostButton(stringResource(R.string.home_under_bar_go), Modifier.fillMaxWidth()) { nav.push(Route.Permissions(false)) }
                }
            }
        }
    }
    if (update != null) item(key = "update") {
        val c = LocalIlha.current
        val nav = LocalNav.current
        GlassPanel(Modifier.fillMaxWidth().padding(top = 12.dp), radius = 24.dp, tint = c.accent.copy(alpha = 0.14f)) {
            Row(Modifier.clickable { nav.push(Route.WhatsNew) }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Download, null, tint = c.accent)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.update_available, update.version), style = MaterialTheme.typography.titleSmall, color = c.fg)
                    Text(stringResource(R.string.update_tap), style = MaterialTheme.typography.bodySmall, color = c.fg2)
                }
            }
        }
    }
    item(key = "preview") {
        Spacer(Modifier.height(14.dp))
        IslandPreview(height = 230)
    }
    item(key = "test") {
        val c = LocalIlha.current
        val ctx = LocalContext.current
        SectionTitle(stringResource(R.string.home_try))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton(stringResource(R.string.home_test_event), Modifier.weight(1f), Icons.Rounded.Bolt) {
                IslandController.alert(EventAlert(SystemEvent.CHARGING_ON, ctx.getString(R.string.cap_charging), Icons.Rounded.Bolt, Color(0xFF5EE6A8), 0.68f, "68%"))
            }
            GhostButton(stringResource(R.string.home_test_notif), Modifier.weight(1f), Icons.Rounded.NotificationsActive) {
                IslandController.alert(Demo.notification(ctx.getString(R.string.demo_notif_text), ctx.getString(R.string.demo_notif_title), ctx.getString(R.string.app_name)))
            }
        }
        Text(stringResource(R.string.home_try_hint), style = MaterialTheme.typography.bodySmall, color = c.fg3, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
    }
    item(key = "links") {
        val nav = LocalNav.current
        SectionTitle(stringResource(R.string.home_more))
        SettingsGroup {
            NavRow(stringResource(R.string.calib_title), stringResource(R.string.calib_short), Icons.Rounded.CenterFocusStrong) { nav.push(Route.Calibration(false)) }
            RowDivider()
            NavRow(stringResource(R.string.history), stringResource(if (Settings.historyEnabled.state().value) R.string.history_on_short else R.string.history_off_short), Icons.Rounded.History, Color(0xFFFFC46B)) { nav.push(Route.History) }
            RowDivider()
            NavRow(stringResource(R.string.whats_new), null, Icons.Rounded.NewReleases, Color(0xFFB79CFF)) { nav.push(Route.WhatsNew) }
            RowDivider()
            NavRow(stringResource(R.string.privacy), stringResource(R.string.privacy_short), Icons.Rounded.PrivacyTip, Color(0xFF5EE6A8)) { nav.push(Route.About) }
        }
    }
}

// ------------------------------------------------------------------ island

private fun LazyListScope.islandTab() {
    item(key = "ipreview") { IslandPreview(height = 240, effects = true) }
    item(key = "style") {
        val c = LocalIlha.current
        var style by Settings.style.state()
        SectionTitle(stringResource(R.string.island_style))
        Segmented(options(IslandStyle.entries), style, { style = it; IslandController.settingsChanged() })
        Text(
            stringResource(when (style) { IslandStyle.GLASS -> R.string.style_glass_d; IslandStyle.MATERIAL -> R.string.style_material_d; IslandStyle.AMOLED -> R.string.style_amoled_d }),
            style = MaterialTheme.typography.bodySmall, color = c.fg3, modifier = Modifier.padding(top = 8.dp, start = 4.dp),
        )
    }
    item(key = "shape") {
        var compact by Settings.compactWidth.state()
        var expanded by Settings.expandedWidth.state()
        var corner by Settings.expandedCorner.state()
        val nav = LocalNav.current
        SectionTitle(stringResource(R.string.island_size))
        SettingsGroup {
            ChoiceRow(stringResource(R.string.island_collapsed), Settings.collapsedMode, CollapsedMode.entries, Icons.Rounded.ViewDay)
            RowDivider()
            NavRow(stringResource(R.string.calib_title), stringResource(R.string.calib_short), Icons.Rounded.CenterFocusStrong) { nav.push(Route.Calibration(false)) }
            RowDivider()
            SliderRow(stringResource(R.string.island_compact_w), compact, 140f..320f, { compact = it }, { "${it.roundToInt()} dp" }, Icons.Rounded.Straighten)
            RowDivider()
            SliderRow(stringResource(R.string.island_expanded_w), expanded, 260f..420f, { expanded = it }, { "${it.roundToInt()} dp" }, Icons.Rounded.Straighten)
            RowDivider()
            SliderRow(stringResource(R.string.island_corner), corner, 8f..48f, { corner = it }, { "${it.roundToInt()} dp" }, Icons.Rounded.RoundedCorner)
        }
    }
    item(key = "look") {
        var tint by Settings.glassTint.state()
        var border by Settings.borderWidth.state()
        var alpha by Settings.collapsedAlpha.state()
        val style by Settings.style.state()
        SectionTitle(stringResource(R.string.island_look))
        SettingsGroup {
            if (style == IslandStyle.GLASS) {
                SliderRow(stringResource(R.string.island_tint), tint, 0f..1f, { tint = it }, { "${(86 + it * 14).roundToInt()}%" }, Icons.Rounded.Contrast)
                RowDivider()
            }
            SliderRow(stringResource(R.string.island_border), border, 0f..3f, { border = it }, { "%.1f dp".format(it) }, Icons.Rounded.BorderOuter, steps = 0.5f)
            RowDivider()
            SliderRow(stringResource(R.string.island_alpha), alpha, 0.2f..1f, { alpha = it }, { "${(it * 100).roundToInt()}%" }, Icons.Rounded.Opacity)
        }
    }
    item(key = "fx") {
        var flash by Settings.entryColorFlash.state()
        SectionTitle(stringResource(R.string.island_effects))
        SettingsGroup {
            ChoiceRow(stringResource(R.string.island_effect), Settings.effect, IslandEffect.entries, Icons.Rounded.Flare, Color(0xFFB79CFF))
            RowDivider()
            SwitchRow(stringResource(R.string.island_flash), flash, { flash = it }, stringResource(R.string.island_flash_d), Icons.Rounded.AutoAwesome, Color(0xFFFFC46B))
        }
    }
    item(key = "motion") {
        var speed by Settings.animSpeed.state()
        var reduce by Settings.reduceAnimations.state()
        SectionTitle(stringResource(R.string.island_motion))
        SettingsGroup {
            ChoiceRow(stringResource(R.string.island_motion_preset), Settings.motion, MotionPreset.entries, Icons.Rounded.Animation, Color(0xFF6FD3FF))
            RowDivider()
            SliderRow(stringResource(R.string.island_speed), speed, 0.5f..2f, { speed = it }, { "%.1f×".format(it) }, Icons.Rounded.Speed, steps = 0.1f)
            RowDivider()
            SwitchRow(stringResource(R.string.island_reduce), reduce, { reduce = it }, stringResource(R.string.island_reduce_d), Icons.Rounded.Animation)
        }
    }
    item(key = "extras") {
        var ring by Settings.batteryRing.state()
        var ringW by Settings.batteryRingWidth.state()
        var privacy by Settings.privacyIndicator.state()
        var bubbles by Settings.sideBubbles.state()
        SectionTitle(stringResource(R.string.island_extras))
        SettingsGroup {
            SwitchRow(stringResource(R.string.island_ring), ring, { ring = it }, stringResource(R.string.island_ring_d), Icons.Rounded.BatteryChargingFull, Color(0xFF5EE6A8))
            if (ring) {
                SliderRow(stringResource(R.string.island_ring_w), ringW, 1f..5f, { ringW = it }, { "%.1f dp".format(it) }, steps = 0.5f)
            }
            RowDivider()
            SwitchRow(stringResource(R.string.island_privacy), privacy, { privacy = it }, stringResource(R.string.island_privacy_d), Icons.Rounded.PrivacyTip, Color(0xFFFFC46B))
            RowDivider()
            SwitchRow(stringResource(R.string.island_bubbles), bubbles, { bubbles = it }, stringResource(R.string.island_bubbles_d), Icons.Rounded.BubbleChart, Color(0xFFFF8FB1))
        }
    }
    item(key = "eco") {
        var eco by Settings.economyMode.state()
        var th by Settings.economyThreshold.state()
        SectionTitle(stringResource(R.string.island_economy))
        SettingsGroup {
            SwitchRow(stringResource(R.string.island_economy), eco, { eco = it }, stringResource(R.string.island_economy_d), Icons.Rounded.DataSaverOn, Color(0xFF5EE6A8))
            if (eco) SliderRow(stringResource(R.string.island_economy_th), th.toFloat(), 5f..50f, { th = it.roundToInt() }, { "${it.roundToInt()}%" }, steps = 5f)
        }
    }
}

