package com.pereiranord.ilhadinamica.island.ui

import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.graphics.toArgb
import com.pereiranord.ilhadinamica.data.CollapsedMode
import com.pereiranord.ilhadinamica.data.IslandStyle
import com.pereiranord.ilhadinamica.data.Settings
import com.pereiranord.ilhadinamica.island.Environment
import com.pereiranord.ilhadinamica.island.IslandAlert
import com.pereiranord.ilhadinamica.island.IslandController
import com.pereiranord.ilhadinamica.island.IslandRuntime
import com.pereiranord.ilhadinamica.island.Ongoing
import com.pereiranord.ilhadinamica.util.AppLocale
import kotlinx.coroutines.launch

/** Decides what the island shows, from the controller's state and the settings. */
fun resolveMode(
    ongoing: Map<String, Ongoing>,
    alert: IslandAlert?,
    expanded: Boolean,
    selected: Int,
    hiddenUntil: Long,
    env: Environment,
    look: IslandLook,
    replying: Boolean,
    ownPackage: String,
): IslandMode {
    val hidden = !Settings.enabled.get() ||
        hiddenUntil > System.currentTimeMillis() ||
        !env.screenOn ||
        (env.fullscreen && Settings.hideFullscreen.get()) ||
        (env.landscape && !Settings.rotateWithDevice.get()) ||
        (env.locked && !Settings.showOnLockscreen.get()) ||
        (env.foregroundPkg != null && env.foregroundPkg != ownPackage && env.foregroundPkg in Settings.hiddenInApps.get())
    if (hidden) return IslandMode.Hidden
    if (alert != null) return IslandMode.Alerting(alert, replying)
    val list = IslandController.visibleOngoing(ongoing)
    if (list.isNotEmpty()) {
        val i = selected.coerceIn(0, list.size - 1)
        val primary = list[i]
        if (expanded) return IslandMode.Expanded(primary)
        val secondary = if (list.size > 1) list[(i + 1) % list.size] else null
        return IslandMode.Compact(primary, secondary)
    }
    return if (look.collapsedMode == CollapsedMode.HIDDEN) IslandMode.Hidden else IslandMode.Idle
}

fun <T> islandSpring(look: IslandLook): AnimationSpec<T> =
    if (look.reduceMotion) tween(140)
    else spring(dampingRatio = look.motion.dampingRatio, stiffness = look.motion.stiffness * look.speed * look.speed)

/** Content of the main island window. */
@Composable
fun MainIslandHost() {
    val base = LocalContext.current
    val ctx = remember { AppLocale.wrap(base) }
    CompositionLocalProvider(LocalContext provides ctx, LocalResources provides ctx.resources) {
        MainIslandBody()
    }
}

@Composable
private fun MainIslandBody() {
    val ctx = LocalContext.current
    val density = LocalDensity.current
    val cfg = LocalConfiguration.current
    val ongoing by IslandController.ongoing.collectAsState()
    val alert by IslandController.alert.collectAsState()
    val expanded by IslandController.expanded.collectAsState()
    val selected by IslandController.selected.collectAsState()
    val hiddenUntil by IslandController.hiddenUntil.collectAsState()
    val env by IslandController.env.collectAsState()
    val version by IslandController.settingsVersion.collectAsState()
    val replying = IslandRuntime.replying.value
    val look = remember(version) { IslandLook.read(ctx) }
    val economy = IslandController.economyActive(env)

    val mode = resolveMode(ongoing, alert, expanded, selected, hiddenUntil, env, look, replying, ctx.packageName)
    val modeName = mode::class.simpleName ?: "?"
    LaunchedEffect(modeName) {
        IslandRuntime.lastMode = modeName
        com.pereiranord.ilhadinamica.util.Diag.log("ilha: $modeName" + if (mode is IslandMode.Hidden) " (" + hiddenReason(env, hiddenUntil) + ")" else "")
    }
    val landscape = env.landscape
    val screenW = cfg.screenWidthDp.toFloat()
    val target = IslandGeometry.target(mode, look, screenW).let { if (landscape) it.copy(top = 6f) else it }

    val w = remember { Animatable(target.w) }
    val h = remember { Animatable(target.h) }
    val c = remember { Animatable(target.corner) }
    val top = remember { Animatable(target.top) }
    LaunchedEffect(target, look) {
        val spec = islandSpring<Float>(look)
        launch { w.animateTo(target.w, spec) }
        launch { h.animateTo(target.h, spec) }
        launch { c.animateTo(target.corner, spec) }
        launch { top.animateTo(target.top, spec) }
    }

    val window = IslandRuntime.mainWindow
    val glassWindow = look.style == IslandStyle.GLASS && mode !is IslandMode.Idle && !economy && (window?.crossWindowBlur == true)
    val tint = androidx.compose.ui.graphics.Color(0xFF1E2127).copy(alpha = look.glassTint).toArgb()

    LaunchedEffect(window, look, glassWindow, landscape) {
        snapshotFlow { listOf(w.value, h.value, c.value, top.value) }.collect { (ww, hh, cc, tt) ->
            val win = window ?: return@collect
            with(density) {
                val screenPx = cfg.screenWidthDp.dp.toPx()
                val centerX = screenPx / 2f + if (landscape) 0f else look.offsetX.dp.toPx()
                val wPx = ww.coerceAtLeast(0f).dp.roundToPx()
                val hPx = hh.coerceAtLeast(0f).dp.roundToPx()
                win.setVisible(wPx > 1 && hPx > 1)
                win.setBounds(centerX.toInt(), tt.dp.roundToPx(), wPx, hPx)
                win.setBackground(if (glassWindow) tint else 0, cc.dp.toPx(), if (glassWindow) look.glassBlur.dp.roundToPx() else 0)
                IslandRuntime.mainWidth.floatValue = ww
                IslandRuntime.mainCenterPx.floatValue = centerX
                IslandRuntime.mainTopPx.floatValue = tt.dp.toPx()
            }
        }
    }

    IslandView(
        mode = mode,
        look = look,
        env = env,
        target = target,
        corner = c.value,
        windowGlass = glassWindow,
        economy = economy,
        callbacks = IslandRuntime.callbacks,
    )
}

/** Content of the small bubble window next to the island (a second ongoing activity). */
@Composable
fun BubbleHost() {
    val base = LocalContext.current
    val ctx = remember { AppLocale.wrap(base) }
    CompositionLocalProvider(LocalContext provides ctx, LocalResources provides ctx.resources) {
        BubbleBody()
    }
}

@Composable
private fun BubbleBody() {
    val ctx = LocalContext.current
    val density = LocalDensity.current
    val ongoing by IslandController.ongoing.collectAsState()
    val alert by IslandController.alert.collectAsState()
    val expanded by IslandController.expanded.collectAsState()
    val selected by IslandController.selected.collectAsState()
    val hiddenUntil by IslandController.hiddenUntil.collectAsState()
    val env by IslandController.env.collectAsState()
    val version by IslandController.settingsVersion.collectAsState()
    val look = remember(version) { IslandLook.read(ctx) }
    val economy = IslandController.economyActive(env)
    val mode = resolveMode(ongoing, alert, expanded, selected, hiddenUntil, env, look, false, ctx.packageName)
    val secondary = (mode as? IslandMode.Compact)?.secondary?.takeIf { look.sideBubbles }
    val size = IslandGeometry.compactHeight(look)
    val shownItem = remember { androidx.compose.runtime.mutableStateOf<Ongoing?>(null) }
    if (secondary != null) shownItem.value = secondary

    val scale = remember { Animatable(0f) }
    LaunchedEffect(secondary != null) { scale.animateTo(if (secondary != null) 1f else 0f, islandSpring(look)) }

    val window = IslandRuntime.bubbleWindow
    val glassWindow = look.style == IslandStyle.GLASS && !economy && (window?.crossWindowBlur == true)
    val tint = androidx.compose.ui.graphics.Color(0xFF1E2127).copy(alpha = look.glassTint).toArgb()

    LaunchedEffect(window, look, glassWindow) {
        snapshotFlow { Triple(scale.value, IslandRuntime.mainWidth.floatValue, IslandRuntime.mainCenterPx.floatValue) }.collect { (s, mw, mc) ->
            val win = window ?: return@collect
            with(density) {
                val d = (size * s).dp.roundToPx()
                win.setVisible(d > 2)
                val cx = mc + (mw / 2f + 8f + size / 2f).dp.toPx()
                val top = IslandRuntime.mainTopPx.floatValue + ((size - size * s) / 2f).dp.toPx()
                win.setBounds(cx.toInt(), top.toInt(), d, d)
                win.setBackground(if (glassWindow) tint else 0, d / 2f, if (glassWindow) look.glassBlur.dp.roundToPx() else 0)
            }
        }
    }

    val item = shownItem.value ?: return
    IslandView(
        mode = IslandMode.Compact(item, null),
        look = look,
        env = env,
        target = Geo(size, size, size / 2, 0f),
        corner = size / 2,
        windowGlass = glassWindow,
        economy = true,
        callbacks = object : IslandCallbacks {
            override fun tap(mode: IslandMode) { IslandController.nextCard() }
            override fun longPress(mode: IslandMode) = IslandRuntime.callbacks.longPress(IslandMode.Compact(item, null))
        },
        bubble = true,
    )
}

/** Why the island is hidden right now, for the diagnostics screen. */
fun hiddenReason(env: Environment, hiddenUntil: Long): String = buildList {
    if (!Settings.enabled.get()) add("desligada")
    if (hiddenUntil > System.currentTimeMillis()) add("escondida por gesto")
    if (!env.screenOn) add("tela apagada")
    if (env.fullscreen && Settings.hideFullscreen.get()) add("tela cheia")
    if (env.landscape && !Settings.rotateWithDevice.get()) add("horizontal")
    if (env.locked && !Settings.showOnLockscreen.get()) add("bloqueado")
    if (env.foregroundPkg != null && env.foregroundPkg in Settings.hiddenInApps.get()) add("app escondido: ${env.foregroundPkg}")
    if (Settings.collapsedMode.get() == CollapsedMode.HIDDEN) add("modo parada = escondida")
}.joinToString(", ").ifEmpty { "nada" }
