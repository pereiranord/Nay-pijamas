package com.pereiranord.ilhadinamica.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pereiranord.ilhadinamica.data.Settings
import com.pereiranord.ilhadinamica.ui.theme.LocalIlha
import com.pereiranord.ilhadinamica.ui.theme.LocalShapes
import kotlinx.coroutines.launch
import kotlin.math.abs

data class TabItem(val label: String, val icon: ImageVector)

/**
 * Floating liquid-glass tab bar. The selection is a jelly bubble: a leading spring and a softer trailing spring,
 * drawn as one capsule that stretches with speed and keeps its area (wider = flatter). Tap a tab or drag the
 * bubble across the icons; it snaps to the nearest one on release.
 */
@Composable
fun JellyTabBar(tabs: List<TabItem>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = LocalIlha.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val reduce = Settings.appReduceMotion.get()
    val radius = LocalShapes.current.r(30.dp)

    LiquidGlass(modifier.fillMaxWidth().height(70.dp), shape = RoundedCornerShape(radius), refraction = 1.1f) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val widthPx = with(density) { maxWidth.toPx() }
            val cell = widthPx / tabs.size
            fun center(i: Int) = cell * i + cell / 2f
            val lead = remember { Animatable(center(selected)) }
            val trail = remember { Animatable(center(selected)) }
            var dragging by remember { mutableStateOf(false) }
            var dragX by remember { mutableFloatStateOf(0f) }

            // leading bubble: ζ≈0.62 (a little overshoot); trailing: slower, critically damped, follows the lead
            LaunchedEffect(selected, widthPx, dragging) {
                if (dragging) return@LaunchedEffect
                val target = center(selected)
                if (reduce) { lead.snapTo(target); trail.snapTo(target); return@LaunchedEffect }
                launch { lead.animateTo(target, spring(0.62f, 520f)) }
                launch { trail.animateTo(target, spring(1f, 170f)) }
            }

            val bw = with(density) { (cell - 10.dp.toPx()).coerceAtMost(86.dp.toPx()) }
            val bh = with(density) { 54.dp.toPx() }

            Canvas(Modifier.fillMaxSize()) {
                val l = lead.value
                val t = trail.value
                val gap = abs(l - t)
                val stretch = (gap / cell).coerceIn(0f, 1.2f)
                val w = bw + gap
                val h = bh / (1f + stretch * 0.35f)
                val left = minOf(l, t) - bw / 2f
                val top = (size.height - h) / 2f
                val r = CornerRadius(h / 2f)
                // the bubble is a lens of light: tinted, with a bright rim
                drawRoundRect(
                    Brush.verticalGradient(listOf(c.accent.copy(alpha = 0.30f), c.accent2.copy(alpha = 0.18f))),
                    Offset(left, top), Size(w, h), r,
                )
                drawRoundRect(Color.White.copy(alpha = if (c.dark) 0.10f else 0.45f), Offset(left, top), Size(w, h * 0.5f), r)
                drawRoundRect(
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.08f))),
                    Offset(left, top), Size(w, h), r, style = Stroke(1.2.dp.toPx()),
                )
            }

            Row(
                Modifier
                    .fillMaxSize()
                    .pointerInput(tabs.size, widthPx) {
                        detectTapGestures { o -> onSelect((o.x / cell).toInt().coerceIn(0, tabs.size - 1)) }
                    }
                    .pointerInput(tabs.size, widthPx) {
                        detectHorizontalDragGestures(
                            onDragStart = { o -> dragging = true; dragX = o.x },
                            onDragEnd = {
                                dragging = false
                                val i = (lead.value / cell).toInt().coerceIn(0, tabs.size - 1)
                                onSelect(i)
                                scope.launch { lead.animateTo(center(i), spring(0.62f, 520f)) }
                                scope.launch { trail.animateTo(center(i), spring(1f, 170f)) }
                            },
                            onDragCancel = { dragging = false },
                        ) { ch, d ->
                            ch.consume()
                            dragX = (dragX + d).coerceIn(center(0) - cell * 0.3f, center(tabs.size - 1) + cell * 0.3f)
                            scope.launch { lead.animateTo(dragX, spring(0.8f, 1400f)) }
                            scope.launch { trail.animateTo(dragX, spring(1f, 260f)) }
                        }
                    },
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { i, tab ->
                    val near = (1f - abs(lead.value - center(i)) / (cell * 0.8f)).coerceIn(0f, 1f)
                    val col = lerp(c.fg3, c.fg, near)
                    Column(
                        Modifier.weight(1f).fillMaxHeight().scale(1f + 0.08f * near),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(tab.icon, tab.label, Modifier.size(23.dp), tint = lerp(col, c.accent, near * 0.6f))
                        Spacer(Modifier.height(2.dp))
                        Text(tab.label, color = col, fontSize = 10.5.sp, fontWeight = if (near > 0.5f) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
                    }
                }
            }
        }
    }
}

