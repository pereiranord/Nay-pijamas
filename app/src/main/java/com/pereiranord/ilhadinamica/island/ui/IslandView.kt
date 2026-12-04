package com.pereiranord.ilhadinamica.island.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.pereiranord.ilhadinamica.data.IslandStyle
import com.pereiranord.ilhadinamica.island.Environment
import com.pereiranord.ilhadinamica.island.EventAlert
import com.pereiranord.ilhadinamica.island.NotifAction
import com.pereiranord.ilhadinamica.island.NotificationAlert
import com.pereiranord.ilhadinamica.island.Ongoing
import com.pereiranord.ilhadinamica.island.ShortcutsAlert
import com.pereiranord.ilhadinamica.island.SliderAlert
import com.pereiranord.ilhadinamica.island.VolumeAlert
import com.pereiranord.ilhadinamica.data.SliderKind
import kotlin.math.abs

enum class Swipe { LEFT, RIGHT, UP, DOWN }
enum class MediaCmd { PLAY_PAUSE, NEXT, PREVIOUS }

/** What the island reports back when it is touched. Previews pass [IslandCallbacks.None]. */
interface IslandCallbacks {
    fun tap(mode: IslandMode) {}
    fun doubleTap(mode: IslandMode) {}
    fun longPress(mode: IslandMode) {}
    fun swipe(mode: IslandMode, dir: Swipe) {}
    fun media(cmd: MediaCmd) {}
    fun seek(ms: Long) {}
    fun notifOpen(n: NotificationAlert) {}
    fun notifAction(n: NotificationAlert, a: NotifAction) {}
    fun startReply(n: NotificationAlert) {}
    fun sendReply(n: NotificationAlert, text: String) {}
    fun cancelReply() {}
    fun ongoingAction(item: Ongoing, a: NotifAction) {}
    fun slider(kind: SliderKind, value: Float) {}
    fun sliderValue(kind: SliderKind): Float = 0.5f
    fun flashlightOff() {}
    fun shortcut(entry: String) {}
    val doubleTapEnabled: Boolean get() = false

    object None : IslandCallbacks
}

/**
 * The island itself: background (glass, Material or black), content for the current [mode] and gestures.
 * Fills whatever size its parent gives it; content is laid out at the [target] size so the shape can grow
 * around it like a reveal.
 */
@Composable
fun IslandView(
    mode: IslandMode,
    look: IslandLook,
    env: Environment,
    target: Geo,
    /** Corner radius in dp, read while drawing so animating it does not recompose the content. */
    corner: () -> Float,
    economy: Boolean,
    callbacks: IslandCallbacks,
    modifier: Modifier = Modifier,
    bubble: Boolean = false,
) {
    val idle = mode is IslandMode.Idle
    val accent = accentFor(mode, look)
    val currentMode by rememberUpdatedState(mode)
    val cb by rememberUpdatedState(callbacks)

    Box(
        modifier
            .fillMaxSize()
            .graphicsLayer {
                shape = RoundedCornerShape(corner().coerceAtLeast(0f).dp)
                clip = true
            }
            .then(backgroundFor(look, idle))
            .drawWithContent {
                drawContent()
                val r = corner().coerceAtLeast(0f).dp.toPx()
                val glassEdge = !idle && look.style == IslandStyle.GLASS
                val bw = if (glassEdge) 1.dp.toPx() else look.border.dp.toPx()
                if (bw > 0f) drawRoundRect(
                    brush = if (glassEdge) Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.10f)))
                    else androidx.compose.ui.graphics.SolidColor(accent.copy(alpha = 0.8f)),
                    topLeft = Offset(bw / 2, bw / 2),
                    size = androidx.compose.ui.geometry.Size(size.width - bw, size.height - bw),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius((r - bw / 2).coerceAtLeast(0f)),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(bw),
                )
            }
            .pointerInput(cb.doubleTapEnabled) {
                detectTapGestures(
                    onTap = { cb.tap(currentMode) },
                    onDoubleTap = if (cb.doubleTapEnabled) ({ _: Offset -> cb.doubleTap(currentMode) }) else null,
                    onLongPress = { cb.longPress(currentMode) },
                )
            }
            .pointerInput(Unit) {
                val acc = mutableFloatStateOf(0f)
                var dx = 0f
                var dy = 0f
                detectDragGestures(
                    onDragStart = { dx = 0f; dy = 0f; acc.floatValue = 0f },
                    onDragEnd = {
                        val t = 36.dp.toPx()
                        when {
                            abs(dx) > abs(dy) && dx > t -> cb.swipe(currentMode, Swipe.RIGHT)
                            abs(dx) > abs(dy) && dx < -t -> cb.swipe(currentMode, Swipe.LEFT)
                            dy < -t * 0.6f -> cb.swipe(currentMode, Swipe.UP)
                            dy > t * 0.6f -> cb.swipe(currentMode, Swipe.DOWN)
                        }
                    },
                ) { change, drag -> change.consume(); dx += drag.x; dy += drag.y }
            }
            .clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        if (!idle && look.style == IslandStyle.GLASS) GlassSheen()
        if (!idle && !economy && !look.reduceMotion) IslandEffectLayer(look.effect, accent, mode.contentKey)
        if (!idle && look.entryFlash && !economy && mode is IslandMode.Alerting) EntryFlash(accent, mode.contentKey)

        AnimatedContent(
            targetState = mode,
            contentKey = { it.contentKey },
            transitionSpec = {
                if (look.reduceMotion) fadeIn(tween(90)) togetherWith fadeOut(tween(60))
                else (fadeIn(tween(220, delayMillis = 70)) + scaleIn(spring(0.7f, Spring.StiffnessMediumLow), initialScale = 0.86f))
                    .togetherWith(fadeOut(tween(90)) + scaleOut(tween(120), targetScale = 0.94f))
            },
            label = "island",
        ) { m ->
            val t = if (m.contentKey == mode.contentKey) target else IslandGeometry.target(m, look, 400f)
            Box(Modifier.requiredSize(t.w.dp, t.h.dp), contentAlignment = Alignment.Center) {
                when (m) {
                    IslandMode.Hidden -> Unit
                    IslandMode.Idle -> IdleContent(look, env)
                    is IslandMode.Compact -> if (bubble) BubbleContent(m.item, look) else CompactContent(m.item, m.secondary, look)
                    is IslandMode.Expanded -> ExpandedContent(m.item, look, callbacks)
                    is IslandMode.Alerting -> when (val a = m.alert) {
                        is EventAlert -> EventContent(a, look)
                        is NotificationAlert -> NotificationContent(a, look, m.replying, callbacks)
                        is VolumeAlert -> SliderContent(SliderKind.VOLUME, a.level.toFloat() / a.max.coerceAtLeast(1), look, callbacks)
                        is SliderAlert -> SliderContent(a.kind, null, look, callbacks)
                        is ShortcutsAlert -> ShortcutsContent(look, callbacks)
                    }
                }
            }
        }
    }
}

private fun backgroundFor(look: IslandLook, idle: Boolean): Modifier = when {
    idle -> Modifier.background(Color.Black.copy(alpha = look.collapsedAlpha))
    look.style == IslandStyle.GLASS -> {
        // "glass" that hides what is behind it: dark smoked glass, at least 86% opaque
        val a = (0.86f + 0.14f * look.glassTint).coerceIn(0.86f, 1f)
        Modifier.background(
            Brush.verticalGradient(listOf(Color(0xFF2C3038).copy(alpha = a), Color(0xFF1C1F25).copy(alpha = a), Color(0xFF16181D).copy(alpha = (a + 0.03f).coerceAtMost(1f))))
        )
    }
    else -> Modifier.background(look.surface)
}

/** Light catching the top edge of the glass. */
@Composable
private fun GlassSheen() {
    Box(
        Modifier
            .fillMaxSize()
            .drawWithContent {
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.13f),
                        0.38f to Color.White.copy(alpha = 0.02f),
                        1f to Color.Transparent,
                    )
                )
                drawRect(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.08f), Color.Transparent),
                        center = Offset(size.width * 0.18f, 0f),
                        radius = size.width * 0.55f,
                    )
                )
            }
    )
}

fun accentFor(mode: IslandMode, look: IslandLook): Color = when (mode) {
    is IslandMode.Alerting -> when (val a = mode.alert) {
        is EventAlert -> a.tint
        is NotificationAlert -> a.color
        else -> look.accent
    }
    is IslandMode.Compact -> itemAccent(mode.item, look)
    is IslandMode.Expanded -> itemAccent(mode.item, look)
    else -> look.accent
}

fun itemAccent(item: Ongoing, look: IslandLook): Color = when (item) {
    is com.pereiranord.ilhadinamica.island.MediaOngoing -> (if (look.coverColors) item.accent else null) ?: look.accent
    is com.pereiranord.ilhadinamica.island.CallOngoing -> Color(0xFF4CD97B)
    is com.pereiranord.ilhadinamica.island.TimerOngoing -> Color(0xFFFFB347)
    is com.pereiranord.ilhadinamica.island.ChargingOngoing -> Color(0xFF5EE6A8)
    is com.pereiranord.ilhadinamica.island.FlashlightOngoing -> Color(0xFFFFE08A)
    is com.pereiranord.ilhadinamica.island.NavigationOngoing -> Color(0xFF6FD3FF)
    is com.pereiranord.ilhadinamica.island.ProgressOngoing -> look.accent
}

