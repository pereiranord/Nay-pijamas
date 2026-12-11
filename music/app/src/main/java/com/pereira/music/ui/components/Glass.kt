package com.pereira.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.pereira.music.ui.theme.LocalSettings
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

val LocalHaze = compositionLocalOf<HazeState?> { null }

/**
 * Vidro de verdade (desfoca o que passa por tras) no Android 12+; abaixo
 * disso o Haze cai para um tom translucido, sem custo.
 */
@Composable
fun Modifier.glass(shape: Shape, tint: Color = Color(0x99141418), border: Boolean = true): Modifier {
    val haze = LocalHaze.current
    val s = LocalSettings.current
    val base = this.clip(shape)
    val blurred = if (haze != null && s.blurEnabled) {
        base.hazeEffect(haze) {
            blurRadius = (28 * s.blurStrength).dp
            tints = listOf(HazeTint(tint))
            noiseFactor = 0.06f
            fallbackTint = HazeTint(tint.copy(alpha = 0.92f))
        }
    } else base.background(tint.copy(alpha = 0.94f))
    return if (border) blurred.border(0.7.dp, Brush.verticalGradient(listOf(Color(0x30FFFFFF), Color(0x0AFFFFFF))), shape) else blurred
}

/** Faixa de blur gradual (forte em cima, some embaixo): o "gradiente blur" sob a status bar. */
@Composable
fun Modifier.progressiveBlur(fromTop: Boolean = true, tint: Color = Color(0x66000000)): Modifier {
    val haze = LocalHaze.current
    val s = LocalSettings.current
    if (haze == null || !s.blurEnabled) {
        return this.background(Brush.verticalGradient(if (fromTop) listOf(tint.copy(alpha = 0.85f), Color.Transparent) else listOf(Color.Transparent, tint.copy(alpha = 0.85f))))
    }
    return this.hazeEffect(haze) {
        blurRadius = (24 * s.blurStrength).dp
        tints = listOf(HazeTint(tint))
        progressive = HazeProgressive.verticalGradient(startIntensity = if (fromTop) 1f else 0f, endIntensity = if (fromTop) 0f else 1f)
        fallbackTint = HazeTint(tint)
    }
}

@Composable
fun GlassBox(shape: Shape, modifier: Modifier = Modifier, tint: Color = Color(0x99141418), content: @Composable BoxScope.() -> Unit) {
    Box(modifier.glass(shape, tint), content = content)
}
