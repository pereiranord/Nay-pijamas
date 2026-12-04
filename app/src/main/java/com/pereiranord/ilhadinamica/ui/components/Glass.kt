package com.pereiranord.ilhadinamica.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.emptyBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.pereiranord.ilhadinamica.data.Settings
import com.pereiranord.ilhadinamica.ui.theme.LocalIlha
import com.pereiranord.ilhadinamica.ui.theme.LocalShapes
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The layer behind the floating glass (tab bar, top bar, sheets): the wallpaper plus the scrolling content. */
val LocalBackdrop = staticCompositionLocalOf<Backdrop> { emptyBackdrop() }

/** Slow aurora behind everything: soft blobs drifting over graphite. This is what the glass refracts. */
@Composable
fun AuroraBackground(modifier: Modifier = Modifier, animate: Boolean = true) {
    val c = LocalIlha.current
    val inf = rememberInfiniteTransition(label = "aurora")
    val t by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(28_000, easing = LinearEasing)), label = "t")
    val time = if (animate && !Settings.appReduceMotion.get()) t else 0.15f
    Canvas(modifier.fillMaxSize().background(c.bg)) {
        val w = size.width
        val h = size.height
        fun blob(color: Color, cx: Float, cy: Float, r: Float) {
            drawCircle(Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), Offset(cx, cy), r), r, Offset(cx, cy))
        }
        val a = time * 2 * PI.toFloat()
        blob(c.blobA, w * (0.22f + 0.10f * sin(a)), h * (0.16f + 0.05f * cos(a * 1.3f)), w * 0.85f)
        blob(c.blobB, w * (0.86f + 0.08f * cos(a)), h * (0.42f + 0.07f * sin(a * 0.8f)), w * 0.75f)
        blob(c.blobC, w * (0.30f + 0.12f * cos(a * 0.7f)), h * (0.86f + 0.04f * sin(a)), w * 0.8f)
        // fine vignette keeps the edges calm
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, c.bg.copy(alpha = 0.55f)), startY = h * 0.55f, endY = h))
    }
}

/**
 * Real liquid glass: refracts and blurs what is behind (Android 13+ lens, Android 12 blur, older phones a frosted
 * fill). Use it for things that float: the tab bar, the top bar, dialogs.
 */
@Composable
fun LiquidGlass(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(LocalShapes.current.r(28.dp)),
    tint: Color = Color.Unspecified,
    refraction: Float = 1f,
    content: @Composable BoxScope.() -> Unit,
) {
    val c = LocalIlha.current
    val backdrop = LocalBackdrop.current
    val fill = if (tint == Color.Unspecified) c.glass.copy(alpha = if (c.dark) 0.42f else 0.55f) else tint
    Box(
        modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur(10.dp.toPx())
                if (refraction > 0f) lens(14.dp.toPx() * refraction, 26.dp.toPx() * refraction, chromaticAberration = true)
            },
            highlight = { Highlight.Default.copy(alpha = if (c.dark) 0.7f else 0.9f) },
            shadow = { Shadow(radius = 22.dp, color = Color.Black.copy(alpha = if (c.dark) 0.35f else 0.12f)) },
            onDrawSurface = {
                drawRect(fill)
                if (android.os.Build.VERSION.SDK_INT < 31) drawRect(c.glass.copy(alpha = 0.5f))
            },
        ),
        content = content,
    )
}

/**
 * Frosted panel for content cards. It does not sample the screen (cheap enough for long scrolling lists) but has
 * the same rim light and sheen as the glass, so both read as one family.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    radius: Dp = 26.dp,
    tint: Color = Color.Unspecified,
    content: @Composable BoxScope.() -> Unit,
) {
    val c = LocalIlha.current
    val shape = RoundedCornerShape(LocalShapes.current.r(radius))
    val fill = if (tint == Color.Unspecified) (if (c.dark) c.surface.copy(alpha = 0.72f) else c.surface.copy(alpha = 0.78f)) else tint
    Box(
        modifier
            .clip(shape)
            .background(fill)
            .drawWithContent {
                drawContent()
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = if (c.dark) 0.05f else 0.35f),
                        0.4f to Color.Transparent,
                    )
                )
            }
            .border(
                1.dp,
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (c.dark) 0.13f else 0.9f),
                        Color.White.copy(alpha = if (c.dark) 0.03f else 0.4f),
                        Color.White.copy(alpha = if (c.dark) 0.06f else 0.6f),
                    )
                ),
                shape,
            ),
        content = content,
    )
}
