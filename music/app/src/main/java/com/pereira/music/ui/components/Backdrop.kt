package com.pereira.music.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import coil3.asDrawable
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Fundo desfocado + cores extraidas da capa. */
data class ArtColors(val blurred: ImageBitmap?, val dominant: Color, val vibrant: Color)

/**
 * Blur barato que roda em qualquer Android: a capa reduzida a 48 px, borrada
 * em software (stack blur) e esticada com filtro bilinear. Desfocar a imagem
 * grande na GPU custaria por quadro; isto custa ~2 ms uma vez por faixa.
 */
@Composable
fun rememberArtColors(model: Any?): ArtColors {
    val ctx = LocalContext.current
    var colors by remember { mutableStateOf(ArtColors(null, Color(0xFF1A1A1F), Color(0xFFF08080))) }
    LaunchedEffect(model) {
        if (model == null) return@LaunchedEffect
        val result = ctx.imageLoader.execute(
            ImageRequest.Builder(ctx).data(model).size(Size(96, 96)).allowHardware(false).build(),
        )
        val bmp = (result as? SuccessResult)?.image?.asDrawable(ctx.resources)?.toBitmap(96, 96, Bitmap.Config.ARGB_8888) ?: return@LaunchedEffect
        colors = withContext(Dispatchers.Default) {
            val small = Bitmap.createScaledBitmap(bmp, 48, 48, true)
            val blurred = StackBlur.blur(small, 10)
            val p = Palette.from(bmp).maximumColorCount(16).generate()
            val dom = p.getDominantColor(0xFF1A1A1F.toInt())
            val vib = p.getVibrantColor(p.getLightVibrantColor(p.getMutedColor(0xFFF08080.toInt())))
            ArtColors(blurred.asImageBitmap(), Color(dom), Color(vib))
        }
    }
    return colors
}

@Composable
fun BlurredBackdrop(colors: ArtColors, modifier: Modifier = Modifier, dim: Float = 0.45f) {
    Box(modifier.background(colors.dominant.copy(alpha = 1f).darken(0.55f))) {
        Crossfade(colors.blurred, animationSpec = tween(600), label = "backdrop") { img ->
            if (img != null) {
                Image(
                    img, null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.High,
                )
            }
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color.Black.copy(alpha = dim * 0.6f), Color.Black.copy(alpha = dim), Color.Black.copy(alpha = dim + 0.25f))),
            ),
        )
    }
}

fun Color.darken(f: Float) = Color(red * (1 - f), green * (1 - f), blue * (1 - f), alpha)

object StackBlur {
    /** Desfoque em bitmap pequeno: instantaneo, sem depender de RenderEffect (API 31). */
    fun blur(src: Bitmap, radius: Int): Bitmap {
        val bmp = src.copy(Bitmap.Config.ARGB_8888, true)
        val w = bmp.width
        val h = bmp.height
        val pix = IntArray(w * h)
        bmp.getPixels(pix, 0, w, 0, 0, w, h)
        repeat(2) {
            boxPass(pix, w, h, radius, horizontal = true)
            boxPass(pix, w, h, radius, horizontal = false)
        }
        bmp.setPixels(pix, 0, w, 0, 0, w, h)
        return bmp
    }

    // duas passadas de caixa ~ gaussiana; suficiente para fundo
    private fun boxPass(pix: IntArray, w: Int, h: Int, r: Int, horizontal: Boolean) {
        val outer = if (horizontal) h else w
        val inner = if (horizontal) w else h
        val line = IntArray(inner)
        for (o in 0 until outer) {
            for (i in 0 until inner) line[i] = pix[if (horizontal) o * w + i else i * w + o]
            for (i in 0 until inner) {
                var a = 0; var rr = 0; var g = 0; var b = 0; var n = 0
                for (k in -r..r) {
                    val c = line[(i + k).coerceIn(0, inner - 1)]
                    a += c ushr 24; rr += c shr 16 and 0xFF; g += c shr 8 and 0xFF; b += c and 0xFF; n++
                }
                pix[if (horizontal) o * w + i else i * w + o] = (a / n shl 24) or (rr / n shl 16) or (g / n shl 8) or (b / n)
            }
        }
    }
}
