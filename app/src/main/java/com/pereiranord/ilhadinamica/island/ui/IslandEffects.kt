package com.pereiranord.ilhadinamica.island.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.pereiranord.ilhadinamica.data.IslandEffect
import kotlin.math.PI
import kotlin.math.sin

/** Decorative layer drawn behind the island content. Off in economy mode and with reduced motion. */
@Composable
fun IslandEffectLayer(effect: IslandEffect, color: Color, key: String) {
    if (effect == IslandEffect.NONE) return
    val t = loopFloat(true, 0f, 1f, 3200)
    val breathe = loopFloat(true, 0.35f, 1f, 1600, reverse = true, easing = FastOutSlowInEasing)
    Canvas(Modifier.fillMaxSize()) {
        val r = CornerRadius(size.height.coerceAtMost(size.width) / 2f)
        when (effect) {
            IslandEffect.GLOW -> {
                drawRoundRect(
                    Brush.radialGradient(listOf(color.copy(alpha = 0.22f * breathe), Color.Transparent), Offset(size.width * 0.15f, size.height * 0.5f), size.width * 0.6f),
                )
                drawRoundRect(color.copy(alpha = 0.35f * breathe), cornerRadius = r, style = Stroke(1.5f))
            }
            IslandEffect.HALO -> {
                // a bright arc running around the rim
                val stops = (0..16).map { i ->
                    val f = i / 16f
                    val a = kotlin.math.cos(2 * PI.toFloat() * (f - t)).coerceAtLeast(0f)
                    f to color.copy(alpha = 0.9f * a * a * a)
                }.toTypedArray()
                drawRoundRect(Brush.sweepGradient(*stops), cornerRadius = r, style = Stroke(2.5f))
            }
            IslandEffect.RADAR -> {
                val c = Offset(size.height * 0.5f + 7f, size.height / 2f)
                for (k in 0..2) {
                    val p = (t + k / 3f) % 1f
                    drawCircle(color.copy(alpha = 0.35f * (1f - p)), radius = size.height * (0.2f + p * 1.6f), center = c, style = Stroke(2f))
                }
            }
            IslandEffect.WAVES -> {
                for (k in 0..1) {
                    val path = androidx.compose.ui.graphics.Path()
                    path.moveTo(0f, size.height)
                    var x = 0f
                    val base = size.height * (0.82f + k * 0.07f)
                    while (x <= size.width) {
                        path.lineTo(x, base + size.height * 0.05f * sin((x / size.width * 3f + t * 2 + k) * 2 * PI.toFloat()))
                        x += 5f
                    }
                    path.lineTo(size.width, size.height); path.close()
                    drawPath(path, color.copy(alpha = 0.14f))
                }
            }
            IslandEffect.HOLOGRAM -> {
                val shift = size.width * (t * 2f - 0.5f)
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, Color(0x33FF7AE0), Color(0x337CE7FF), Color(0x33FFF07A), Color.Transparent),
                        start = Offset(shift - size.width * 0.5f, 0f), end = Offset(shift + size.width * 0.5f, size.height),
                    )
                )
            }
            IslandEffect.SPARKLES -> {
                for (i in 0 until 14) {
                    val seed = ((i * 2654435761L) % 1000) / 1000f
                    val seed2 = ((i * 40503L) % 997) / 997f
                    val a = (0.5f + 0.5f * sin((t * 2 + seed) * 2 * PI.toFloat())).coerceAtLeast(0f)
                    drawCircle(color.copy(alpha = 0.55f * a), radius = 1.2f + 1.6f * a, center = Offset(size.width * seed, size.height * seed2))
                }
            }
            IslandEffect.NONE -> Unit
        }
    }
}

/** A sweep of the alert's color across the island when it appears. */
@Composable
fun EntryFlash(color: Color, key: String) {
    val p = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { p.snapTo(0f); p.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    if (p.value >= 1f) return
    Canvas(Modifier.fillMaxSize()) {
        val x = size.width * (p.value * 1.6f - 0.3f)
        drawRect(
            Brush.horizontalGradient(
                listOf(Color.Transparent, color.copy(alpha = 0.32f * (1f - p.value)), Color.Transparent),
                startX = x - size.width * 0.35f, endX = x + size.width * 0.35f,
            )
        )
    }
}


/** True inside the in-app previews: looping animations stand still there so the app stays smooth. */
val LocalFreezeMotion = androidx.compose.runtime.staticCompositionLocalOf { false }

/**
 * A looping value that only runs while [active] (and not in a frozen preview). When stopped it returns [from]
 * and costs nothing: no frame is drawn.
 */
@Composable
fun loopFloat(
    active: Boolean,
    from: Float,
    to: Float,
    durationMs: Int,
    reverse: Boolean = false,
    easing: androidx.compose.animation.core.Easing = LinearEasing,
): Float {
    if (!active || LocalFreezeMotion.current) return if (reverse) to else from
    val inf = rememberInfiniteTransition(label = "loop")
    val v by inf.animateFloat(from, to, infiniteRepeatable(tween(durationMs, easing = easing), if (reverse) RepeatMode.Reverse else RepeatMode.Restart), label = "v")
    return v
}
