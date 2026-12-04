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
import com.pereiranord.ilhadinamica.data.CollapsedMode
import com.pereiranord.ilhadinamica.data.Settings
import com.pereiranord.ilhadinamica.island.Environment
import com.pereiranord.ilhadinamica.island.IslandAlert
import com.pereiranord.ilhadinamica.island.IslandController
import com.pereiranord.ilhadinamica.island.IslandRuntime
import com.pereiranord.ilhadinamica.island.Ongoing
import com.pereiranord.ilhadinamica.util.AppLocale
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.abs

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
    val window = IslandRuntime.mainWindow

    // The window is resized once when the target changes (to a frame that holds the whole movement, spring
    // overshoot included) and once when the animation settles (to the exact island, so touches around it reach
    // the apps below). In between, the island moves inside the window on Compose's own frame clock: smooth,
    // at the screen's full refresh rate, instead of asking the window manager for a new window every frame.
    LaunchedEffect(target, look, landscape, window) {
        val spec = islandSpring<Float>(look)
        with(density) {
            val dx = if (landscape) 0 else look.offsetX.dp.roundToPx()
            IslandRuntime.mainWidth.floatValue = target.w
            IslandRuntime.mainCenterPx.floatValue = cfg.screenWidthDp.dp.toPx() / 2f + dx
            IslandRuntime.mainTopPx.floatValue = target.top.dp.toPx()
            val moving = abs(w.value - target.w) > 0.5f || abs(h.value - target.h) > 0.5f ||
                abs(top.value - target.top) > 0.5f || abs(c.value - target.corner) > 0.5f
            if (moving) {
                val fw = maxOf(w.value, target.w) + abs(w.value - target.w) * 0.3f + 24f
                val fb = maxOf(top.value + h.value, target.top + target.h) + abs(h.value - target.h) * 0.3f + 24f
                window?.setVisible(true)
                window?.setFrame(dx, 0, fw.dp.roundToPx(), fb.dp.roundToPx(), animating = true)
                coroutineScope {
                    launch { w.animateTo(target.w, spec) }
                    launch { h.animateTo(target.h, spec) }
                    launch { c.animateTo(target.corner, spec) }
                    launch { top.animateTo(target.top, spec) }
                }
            }
            val shown = target.w > 0.5f && target.h > 0.5f
            window?.setFrame(dx, 0, target.w.dp.roundToPx(), (target.top + target.h).coerceAtLeast(1f).dp.roundToPx())
            window?.setVisible(shown)
        }
    }

    IslandView(
        mode = mode,
        look = look,
        env = env,
        target = target,
        corner = { c.value },
        economy = economy,
        callbacks = IslandRuntime.callbacks,
        modifier = Modifier.layout { measurable, constraints ->
            val wp = w.value.coerceAtLeast(0f).dp.roundToPx()
            val hp = h.value.coerceAtLeast(0f).dp.roundToPx()
            val p = measurable.measure(Constraints.fixed(wp, hp))
            layout(constraints.maxWidth, constraints.maxHeight) {
                p.place((constraints.maxWidth - wp) / 2, top.value.coerceAtLeast(0f).dp.roundToPx())
            }
        },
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
    val cfg = LocalConfiguration.current
    // the bubble window keeps its full size and only moves when the island's target changes;
    // the pop in and out is a scale inside it
    LaunchedEffect(window) {
        snapshotFlow {
            listOf(IslandRuntime.mainWidth.floatValue, IslandRuntime.mainCenterPx.floatValue, IslandRuntime.mainTopPx.floatValue, if (scale.value > 0.01f) 1f else 0f)
        }.collect { (mw, mc, mt, vis) ->
            val win = window ?: return@collect
            with(density) {
                val d = size.dp.roundToPx()
                val dx = (mc - cfg.screenWidthDp.dp.toPx() / 2f + (mw / 2f + 8f + size / 2f).dp.toPx()).toInt()
                win.setFrame(dx, mt.toInt(), d, d)
                win.setVisible(vis > 0f)
            }
        }
    }

    val item = shownItem.value ?: return
    IslandView(
        mode = IslandMode.Compact(item, null),
        look = look,
        env = env,
        target = Geo(size, size, size / 2, 0f),
        corner = { size / 2 },
        economy = true,
        callbacks = object : IslandCallbacks {
            override fun tap(mode: IslandMode) { IslandController.nextCard() }
            override fun longPress(mode: IslandMode) = IslandRuntime.callbacks.longPress(IslandMode.Compact(item, null))
        },
        bubble = true,
        modifier = Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value; alpha = scale.value.coerceIn(0f, 1f) },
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
