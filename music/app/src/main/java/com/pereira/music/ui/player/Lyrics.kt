package com.pereira.music.ui.player

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pereira.music.core.LyricLine
import com.pereira.music.core.Lyrics
import com.pereira.music.ui.theme.Palette

/** Posicao do player a cada quadro: so os composables folha leem, para nao recompor a tela toda. */
@Composable
fun rememberFramePosition(read: () -> Long, running: Boolean): Long {
    val pos by produceState(read(), running) {
        value = read()
        while (running) { withFrameMillis { }; value = read() }
    }
    return pos
}

/** Linha com preenchimento palavra por palavra (karaoke), como no print do Mochy. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KaraokeLine(line: LyricLine, position: Long, style: TextStyle, active: Boolean, karaoke: Boolean, dim: Color = Color.White.copy(alpha = 0.35f)) {
    if (!karaoke || line.words.isEmpty() || !active) {
        val c by animateColorAsState(if (active) Color.White else dim, label = "line")
        Text(line.text.ifBlank { "♪" }, style = style, color = c)
        return
    }
    FlowRow {
        line.words.forEach { w ->
            val p = when {
                position >= w.endMs -> 1f
                position <= w.startMs -> 0f
                else -> (position - w.startMs).toFloat() / (w.endMs - w.startMs).coerceAtLeast(1)
            }
            val brush = when {
                p >= 1f -> Brush.horizontalGradient(listOf(Color.White, Color.White))
                p <= 0f -> Brush.horizontalGradient(listOf(dim, dim))
                // borda macia entre o lido e o por ler
                else -> Brush.horizontalGradient(0f to Color.White, p to Color.White, (p + 0.15f).coerceAtMost(1f) to dim, 1f to dim)
            }
            // a palavra sobe um pouco enquanto e cantada
            val lift = if (p > 0f && p < 1f) -2f else 0f
            Text(w.text, style = style.copy(brush = brush), modifier = Modifier.graphicsLayer { translationY = lift })
        }
    }
}

/** Cartao compacto no player: linha atual + proxima. */
@Composable
fun LyricsPreview(lyrics: Lyrics?, loading: Boolean, positionOf: () -> Long, playing: Boolean, karaoke: Boolean, onOpen: () -> Unit) {
    val pos = rememberFramePosition(positionOf, playing && lyrics?.synced == true)
    val idx = lyrics?.activeIndex(pos) ?: -1
    Column(Modifier.fillMaxWidth().clickable(remember { MutableInteractionSource() }, null, onClick = onOpen).padding(horizontal = 22.dp, vertical = 18.dp)) {
        val style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp, lineHeight = 28.sp)
        when {
            lyrics == null -> Text(if (loading) "Procurando letra..." else "Sem letra. Toque para buscar ou escrever.", style = MaterialTheme.typography.bodyLarge, color = Palette.TextSecondary)
            !lyrics.synced -> Text(lyrics.lines.take(2).joinToString("\n") { it.text }, style = style, color = Color.White.copy(alpha = 0.8f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            else -> {
                val cur = lyrics.lines.getOrNull(idx.coerceAtLeast(0))
                val next = lyrics.lines.getOrNull(idx + 1)
                if (cur != null) KaraokeLine(cur, pos, style, active = idx >= 0, karaoke = karaoke)
                if (next != null) Text(next.text, style = style.copy(fontSize = 18.sp), color = Color.White.copy(alpha = 0.3f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

/** Letra em tela cheia: linha ativa centralizada, as outras desfocadas pela distancia. */
@Composable
fun LyricsFull(lyrics: Lyrics, positionOf: () -> Long, playing: Boolean, karaoke: Boolean, onSeek: (Long) -> Unit, modifier: Modifier = Modifier) {
    val pos = rememberFramePosition(positionOf, playing && lyrics.synced)
    val active = lyrics.activeIndex(pos)
    val state = rememberLazyListState()
    LaunchedEffect(active) {
        if (active >= 0) state.animateScrollToItem(active, scrollOffset = -280)
    }
    val style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp, lineHeight = 36.sp)
    LazyColumn(modifier.fillMaxSize(), state = state, contentPadding = PaddingValues(top = 40.dp, bottom = 320.dp, start = 26.dp, end = 26.dp)) {
        itemsIndexed(lyrics.lines) { i, line ->
            val dist = if (active < 0) 0 else kotlin.math.abs(i - active)
            val scale by animateFloatAsState(if (i == active) 1f else 0.94f, spring(stiffness = 300f, dampingRatio = 0.8f), label = "s")
            val blurR by animateDpAsState(if (!lyrics.synced || i == active) 0.dp else (dist.coerceAtMost(4) * 1.2f).dp, label = "b")
            Box(
                Modifier.fillMaxWidth().padding(vertical = 10.dp)
                    .graphicsLayer { scaleX = scale; scaleY = scale; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f) }
                    .then(if (Build.VERSION.SDK_INT >= 31) Modifier.blur(blurR) else Modifier)
                    .clickable(enabled = lyrics.synced) { onSeek(line.timeMs) },
            ) {
                // so a linha ativa recebe a posicao: as outras nao recompoem a cada quadro
                KaraokeLine(line, if (i == active) pos else 0L, style, active = !lyrics.synced || i == active, karaoke = karaoke, dim = Color.White.copy(alpha = if (lyrics.synced) 0.32f else 0.85f))
            }
        }
        if (lyrics.source.isNotBlank()) item {
            Text("Letra: ${lyrics.source}", style = MaterialTheme.typography.bodySmall, color = Palette.TextTertiary, modifier = Modifier.padding(top = 24.dp))
        }
    }
}
