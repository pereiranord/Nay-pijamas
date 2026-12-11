package com.pereira.music.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.pereira.music.core.Superellipse
import com.pereira.music.ui.theme.LocalSettings

/**
 * Canto continuo (superelipse), nao arco de circulo. [smoothing] 0 = canto
 * comum; 1 = squircle cheio, como os icones e capas dos prints.
 */
class SquircleShape(private val radius: Dp, private val smoothing: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val maxR = minOf(size.width, size.height) / 2f
        // superelipse "gasta" mais area no canto; aumentar o raio compensa visualmente
        val r = (with(density) { radius.toPx() } * (1f + 0.6f * smoothing)).coerceAtMost(maxR)
        val n = 2f + 3f * smoothing.coerceIn(0f, 1f)
        val pts = Superellipse.corner(r, n, 12)
        val w = size.width
        val h = size.height
        val p = Path()
        // canto superior esquerdo: pts vao de (0, r) a (r, 0)
        pts.forEachIndexed { i, (x, y) -> if (i == 0) p.moveTo(x, y) else p.lineTo(x, y) }
        p.lineTo(w - r, 0f)
        pts.reversed().forEach { (x, y) -> p.lineTo(w - x, y) }
        p.lineTo(w, h - r)
        pts.forEach { (x, y) -> p.lineTo(w - x, h - y) }
        p.lineTo(r, h)
        pts.reversed().forEach { (x, y) -> p.lineTo(x, h - y) }
        p.close()
        return Outline.Generic(p)
    }

    override fun equals(other: Any?) = other is SquircleShape && other.radius == radius && other.smoothing == smoothing
    override fun hashCode() = radius.hashCode() * 31 + smoothing.hashCode()
}

@Composable
fun squircle(radius: Dp = 24.dp): Shape {
    val s = LocalSettings.current.cornerSmoothing
    return remember(radius, s) { SquircleShape(radius, s) }
}
