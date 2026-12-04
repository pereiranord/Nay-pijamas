package com.pereiranord.ilhadinamica.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Accessibility
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WifiOff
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.pereiranord.ilhadinamica.R
import com.pereiranord.ilhadinamica.data.Settings
import com.pereiranord.ilhadinamica.data.state
import com.pereiranord.ilhadinamica.island.IslandController
import com.pereiranord.ilhadinamica.ui.LocalNav
import com.pereiranord.ilhadinamica.ui.Route
import com.pereiranord.ilhadinamica.ui.components.GhostButton
import com.pereiranord.ilhadinamica.ui.components.GlassAlert
import com.pereiranord.ilhadinamica.ui.components.GlassPage
import com.pereiranord.ilhadinamica.ui.components.GlassPanel
import com.pereiranord.ilhadinamica.ui.components.GlassScaffold
import com.pereiranord.ilhadinamica.ui.components.IconBadge
import com.pereiranord.ilhadinamica.ui.components.IslandPreview
import com.pereiranord.ilhadinamica.ui.components.PrimaryButton
import com.pereiranord.ilhadinamica.ui.components.SettingsGroup
import com.pereiranord.ilhadinamica.ui.components.SliderRow
import com.pereiranord.ilhadinamica.ui.components.StatusPill
import com.pereiranord.ilhadinamica.ui.components.RowDivider
import com.pereiranord.ilhadinamica.ui.theme.LocalIlha
import com.pereiranord.ilhadinamica.util.Perms
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// ------------------------------------------------------------------ welcome tour

private data class TourPage(val icon: ImageVector, val title: Int, val text: Int)

@Composable
fun WelcomeScreen() {
    val c = LocalIlha.current
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    val pages = listOf(
        TourPage(Icons.Rounded.AutoAwesome, R.string.tour1_title, R.string.tour1_text),
        TourPage(Icons.Rounded.NotificationsActive, R.string.tour2_title, R.string.tour2_text),
        TourPage(Icons.Rounded.Tune, R.string.tour3_title, R.string.tour3_text),
        TourPage(Icons.Rounded.WifiOff, R.string.tour4_title, R.string.tour4_text),
    )
    val pager = rememberPagerState { pages.size }
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    GlassPage {
        Column(Modifier.fillMaxSize().padding(top = top + 24.dp, bottom = bottom + 20.dp)) {
            IslandPreview(Modifier.padding(horizontal = 20.dp), height = 230)
            HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { i ->
                val p = pages[i]
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    IconBadge(p.icon, if (i % 2 == 0) c.accent else c.accent2, 56.dp)
                    Spacer(Modifier.height(18.dp))
                    Text(stringResource(p.title), style = MaterialTheme.typography.headlineMedium, color = c.fg, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                    Text(stringResource(p.text), style = MaterialTheme.typography.bodyLarge, color = c.fg2, textAlign = TextAlign.Center)
                }
            }
            // page dots
            Row(Modifier.align(Alignment.CenterHorizontally).padding(bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(pages.size) { i ->
                    val on = pager.currentPage == i
                    Box(Modifier.height(8.dp).width(if (on) 26.dp else 8.dp).clip(CircleShape).background(if (on) c.accent else c.fg.copy(alpha = 0.25f)))
                }
            }
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (pager.currentPage < pages.lastIndex) {
                    GhostButton(stringResource(R.string.skip), Modifier.weight(1f)) { nav.push(Route.Calibration(true)) }
                    PrimaryButton(stringResource(R.string.next), Modifier.weight(1f)) { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }
                } else {
                    PrimaryButton(stringResource(R.string.start), Modifier.weight(1f)) { nav.push(Route.Calibration(true)) }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ camera calibration

/** Reads the camera cutout of this phone and stores it as the island's resting shape. Returns false if none. */
fun detectCutout(view: android.view.View, density: Float, screenWidthPx: Int): Boolean {
    if (Build.VERSION.SDK_INT < 28) return false
    val cut = view.rootWindowInsets?.displayCutout ?: return false
    val rect = cut.boundingRects.filter { it.top <= 4 || it.top < it.height() * 2 }.minByOrNull { it.top } ?: return false
    if (rect.width() <= 0 || rect.height() <= 0) return false
    val w = rect.width() / density
    val h = rect.height() / density
    // notches are wide; for those the island keeps a pill a little larger than the camera itself
    Settings.offsetX.set(((rect.exactCenterX() - screenWidthPx / 2f) / density))
    Settings.offsetY.set(rect.top / density + if (w > h * 2.2f) 4f else 0f)
    Settings.width.set(if (w > h * 2.2f) h * 1.1f else w)
    Settings.height.set(if (w > h * 2.2f) h * 0.75f else h)
    Settings.roundness.set(1f)
    Settings.calibrated.set(true)
    return true
}

@Composable
fun CalibrationScreen(onboarding: Boolean) {
    val c = LocalIlha.current
    val nav = LocalNav.current
    val view = LocalView.current
    val density = LocalDensity.current
    val cfg = LocalConfiguration.current
    var ox by Settings.offsetX.state()
    var oy by Settings.offsetY.state()
    var w by Settings.width.state()
    var h by Settings.height.state()
    var round by Settings.roundness.state()
    var detected by remember { mutableStateOf<Boolean?>(null) }
    val screenPx = with(density) { cfg.screenWidthDp.dp.roundToPx() }
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // first visit: detect at once
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (!Settings.calibrated.get()) detected = detectCutout(view, density.density, view.rootView.width.takeIf { it > 0 } ?: screenPx)
    }

    val pulse = rememberInfiniteTransition(label = "pulse")
    val glow by pulse.animateFloat(0.35f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "glow")

    GlassPage {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = top + 70.dp, bottom = bottom + 24.dp, start = 16.dp, end = 16.dp),
        ) {
            Text(stringResource(R.string.calib_title), style = MaterialTheme.typography.displaySmall, color = c.fg, modifier = Modifier.padding(start = 4.dp))
            Text(stringResource(R.string.calib_text), style = MaterialTheme.typography.bodyMedium, color = c.fg2, modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 14.dp))
            when (detected) {
                true -> StatusPill(stringResource(R.string.calib_detected), true)
                false -> StatusPill(stringResource(R.string.calib_not_detected), false)
                null -> {}
            }
            Spacer(Modifier.height(12.dp))
            SettingsGroup {
                SliderRow(stringResource(R.string.calib_x), ox, -200f..200f, { ox = it }, { "${it.roundToInt()} dp" }, Icons.Rounded.MyLocation, steps = 0.5f)
                RowDivider()
                SliderRow(stringResource(R.string.calib_y), oy, -10f..80f, { oy = it }, { "${it.roundToInt()} dp" }, Icons.Rounded.MyLocation, steps = 0.5f)
                RowDivider()
                SliderRow(stringResource(R.string.calib_w), w, 8f..200f, { w = it }, { "${it.roundToInt()} dp" }, Icons.Rounded.CenterFocusStrong, steps = 0.5f)
                RowDivider()
                SliderRow(stringResource(R.string.calib_h), h, 8f..60f, { h = it }, { "${it.roundToInt()} dp" }, Icons.Rounded.CenterFocusStrong, steps = 0.5f)
                RowDivider()
                SliderRow(stringResource(R.string.calib_round), round, 0f..1f, { round = it }, { "${(it * 100).roundToInt()}%" }, Icons.Rounded.Layers)
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GhostButton(stringResource(R.string.calib_auto), Modifier.weight(1f), Icons.Rounded.AutoAwesome) {
                    detected = detectCutout(view, density.density, view.rootView.width.takeIf { it > 0 } ?: screenPx)
                }
                PrimaryButton(stringResource(if (onboarding) R.string.next else R.string.done), Modifier.weight(1f)) {
                    Settings.calibrated.set(true)
                    IslandController.settingsChanged()
                    if (onboarding) nav.push(Route.Permissions(true)) else nav.pop()
                }
            }
            Text(
                stringResource(R.string.calib_hint), style = MaterialTheme.typography.bodySmall, color = c.fg3,
                modifier = Modifier.padding(top = 14.dp, start = 4.dp, end = 4.dp),
            )
        }
        // the outline drawn exactly where the island will rest, over the real camera
        val radius = (minOf(w, h) / 2f) * round
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset(x = ox.dp, y = oy.dp)
                .size(w.dp, h.dp)
                .scale(1f + 0.06f * glow)
                .border(2.dp, c.accent.copy(alpha = glow), RoundedCornerShape(radius.dp))
                .background(Color.Black, RoundedCornerShape(radius.dp)),
        )
    }
}

// ------------------------------------------------------------------ permissions

private data class PermItem(
    val icon: ImageVector,
    val tint: Color,
    val title: Int,
    val text: Int,
    val required: Boolean,
    val granted: Boolean,
    val onClick: () -> Unit,
)

@Composable
fun PermissionsScreen(onboarding: Boolean) {
    val c = LocalIlha.current
    val ctx = LocalContext.current
    val nav = LocalNav.current
    var tick by remember { mutableIntStateOf(0) }
    var showA11y by remember { mutableStateOf(false) }
    // Android 13+ "restricted settings" (apps installed from a file): guide the user once, then open the
    // screen they wanted automatically when they come back.
    var pending by remember { mutableStateOf<android.content.Intent?>(null) }
    // 0 = nothing, 1 = explained and opened the setting (user sees Android's warning), 2 = sent to App info
    var stage by remember { mutableIntStateOf(0) }
    var showGuide by remember { mutableStateOf(0) }
    fun openRestricted(i: android.content.Intent) {
        if (com.pereiranord.ilhadinamica.util.Restricted.needsGuide(ctx)) { pending = i; showGuide = 1 }
        else Perms.start(ctx, i)
    }
    LifecycleResumeEffect(Unit) {
        tick++
        val p = pending
        val allowed = com.pereiranord.ilhadinamica.util.Restricted.allowed(ctx)
        if (p != null) when {
            stage == 1 && allowed != true -> showGuide = 2
            stage >= 1 && allowed == true -> { pending = null; stage = 0; Perms.start(ctx, p) }
            stage == 2 && allowed == null -> { pending = null; stage = 0; Perms.start(ctx, p) }
        }
        onPauseOrDispose { }
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }
    val btLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }

    val items = remember(tick) {
        buildList {
            add(PermItem(Icons.Rounded.Layers, Color(0xFF8FC3FF), R.string.perm_overlay, R.string.perm_overlay_d, true, Perms.overlay(ctx)) {
                Perms.start(ctx, Perms.overlayIntent(ctx))
            })
            add(PermItem(Icons.Rounded.Notifications, Color(0xFFFFC46B), R.string.perm_notif, R.string.perm_notif_d, true, Perms.notificationAccess(ctx)) {
                openRestricted(Perms.notificationAccessIntent(ctx))
            })
            if (Build.VERSION.SDK_INT >= 33) add(PermItem(Icons.Rounded.NotificationsActive, Color(0xFFB79CFF), R.string.perm_post, R.string.perm_post_d, false, Perms.postNotifications(ctx)) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            })
            add(PermItem(Icons.Rounded.Accessibility, Color(0xFF5EE6A8), R.string.perm_a11y, R.string.perm_a11y_d, false, Perms.accessibility(ctx)) {
                showA11y = true
            })
            add(PermItem(Icons.Rounded.BatteryChargingFull, Color(0xFFFF8FB1), R.string.perm_battery, R.string.perm_battery_d, false, Perms.batteryUnrestricted(ctx)) {
                Perms.start(ctx, Perms.batteryIntent())
            })
            if (Build.VERSION.SDK_INT >= 31) add(PermItem(Icons.Rounded.Bluetooth, Color(0xFF6FD3FF), R.string.perm_bt, R.string.perm_bt_d, false, Perms.bluetooth(ctx)) {
                btLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
            })
        }
    }
    val requiredOk = items.filter { it.required }.all { it.granted }

    GlassScaffold(
        title = stringResource(R.string.perm_title),
        subtitle = stringResource(R.string.perm_subtitle),
        overlay = {
            GlassAlert(
                visible = showA11y,
                icon = Icons.Rounded.Accessibility,
                title = stringResource(R.string.a11y_disclosure_title),
                text = stringResource(R.string.a11y_disclosure_text),
                confirm = stringResource(R.string.agree_continue),
                dismiss = stringResource(R.string.not_now),
                onConfirm = { showA11y = false; openRestricted(Perms.accessibilityIntent(ctx)) },
                onDismiss = { showA11y = false },
            )
            GlassAlert(
                visible = showGuide == 1,
                icon = Icons.Rounded.Lock,
                title = stringResource(R.string.restricted_title),
                text = stringResource(R.string.restricted_text1),
                confirm = stringResource(R.string.restricted_go),
                dismiss = stringResource(R.string.not_now),
                onConfirm = { showGuide = 0; stage = 1; pending?.let { Perms.start(ctx, it) } },
                onDismiss = { showGuide = 0; pending = null; stage = 0 },
            )
            GlassAlert(
                visible = showGuide == 2,
                icon = Icons.Rounded.Lock,
                title = stringResource(R.string.restricted_title2),
                text = stringResource(R.string.restricted_text),
                confirm = stringResource(R.string.restricted_open),
                dismiss = stringResource(R.string.not_now),
                onConfirm = { showGuide = 0; stage = 2; Perms.start(ctx, Perms.appDetailsIntent(ctx)) },
                onDismiss = { showGuide = 0; pending = null; stage = 0 },
            )
        },
    ) {
        items(items.size) { i ->
            val p = items[i]
            GlassPanel(Modifier.fillMaxWidth().padding(vertical = 6.dp), radius = 24.dp) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(p.icon, p.tint)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(p.title), style = MaterialTheme.typography.titleSmall, color = c.fg)
                            Text(stringResource(if (p.required) R.string.required else R.string.optional), style = MaterialTheme.typography.labelSmall, color = if (p.required) c.accent else c.fg3)
                        }
                        if (p.granted) Icon(Icons.Rounded.CheckCircle, null, tint = c.ok)
                    }
                    Text(stringResource(p.text), style = MaterialTheme.typography.bodySmall, color = c.fg2, modifier = Modifier.padding(top = 8.dp))
                    if (!p.granted) {
                        Spacer(Modifier.height(10.dp))
                        if (p.required) PrimaryButton(stringResource(R.string.grant), onClick = p.onClick)
                        else GhostButton(stringResource(R.string.grant), onClick = p.onClick)
                    }
                }
            }
        }
        item {
            GlassPanel(Modifier.fillMaxWidth().padding(vertical = 6.dp), radius = 24.dp, tint = c.accent.copy(alpha = 0.10f)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, null, tint = c.accent)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.perm_privacy_note), style = MaterialTheme.typography.bodySmall, color = c.fg2)
                }
            }
        }
        if (onboarding) item {
            Spacer(Modifier.height(10.dp))
            PrimaryButton(stringResource(if (requiredOk) R.string.finish else R.string.finish_later), Modifier.fillMaxWidth()) {
                Settings.onboardingDone.set(true)
                nav.replaceAll(Route.Main)
            }
        }
    }
}
