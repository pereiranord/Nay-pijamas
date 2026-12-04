package com.pereiranord.ilhadinamica.island.ui

import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import android.graphics.Bitmap
import android.os.SystemClock
import android.text.format.DateUtils
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pereiranord.ilhadinamica.R
import com.pereiranord.ilhadinamica.data.ButtonStyle
import com.pereiranord.ilhadinamica.data.CardDesign
import com.pereiranord.ilhadinamica.data.IconShape
import com.pereiranord.ilhadinamica.data.PlayerBackground
import com.pereiranord.ilhadinamica.data.Settings
import com.pereiranord.ilhadinamica.data.SliderKind
import com.pereiranord.ilhadinamica.island.CallOngoing
import com.pereiranord.ilhadinamica.island.ChargeSource
import com.pereiranord.ilhadinamica.island.ChargingOngoing
import com.pereiranord.ilhadinamica.island.Environment
import com.pereiranord.ilhadinamica.island.EventAlert
import com.pereiranord.ilhadinamica.island.FlashlightOngoing
import com.pereiranord.ilhadinamica.island.MediaOngoing
import com.pereiranord.ilhadinamica.island.NavigationOngoing
import com.pereiranord.ilhadinamica.island.NotifAction
import com.pereiranord.ilhadinamica.island.NotificationAlert
import com.pereiranord.ilhadinamica.island.Ongoing
import com.pereiranord.ilhadinamica.island.ProgressOngoing
import com.pereiranord.ilhadinamica.island.TimerOngoing
import com.pereiranord.ilhadinamica.service.toBitmap
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

// =====================================================================================================
// idle: the black shape over the camera, with the optional battery ring and privacy dot
// =====================================================================================================

@Composable
fun IdleContent(look: IslandLook, env: Environment) {
    if (!look.batteryRing && !(look.privacyDot && (env.cameraInUse || env.micInUse))) return
    val level by animateFloatAsState(env.batteryLevel / 100f, tween(900), label = "ring")
    val glow = loopFloat(
        active = (look.privacyDot && (env.cameraInUse || env.micInUse)) || (look.batteryRing && env.charging),
        from = 0.55f, to = 1f, durationMs = 1100, reverse = true, easing = androidx.compose.animation.core.FastOutSlowInEasing,
    )
    Canvas(Modifier.fillMaxSize()) {
        if (look.batteryRing) {
            val stroke = look.batteryRingWidth.dp.toPx()
            val inset = stroke / 2f + 1.dp.toPx()
            val color = when {
                env.charging -> Color(0xFF5EE6A8)
                env.batteryLevel <= 15 -> Color(0xFFFF5D6C)
                env.batteryLevel <= 35 -> Color(0xFFFFC46B)
                else -> Color(0xFFE9EDF2)
            }
            drawArc(Color.White.copy(alpha = 0.12f), 0f, 360f, false, Offset(inset, inset), Size(size.width - inset * 2, size.height - inset * 2), style = Stroke(stroke))
            drawArc(
                color.copy(alpha = if (env.charging) glow else 1f), -90f, 360f * level, false,
                Offset(inset, inset), Size(size.width - inset * 2, size.height - inset * 2), style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        if (look.privacyDot && (env.cameraInUse || env.micInUse)) {
            val r = 3.dp.toPx()
            drawCircle(if (env.cameraInUse) Color(0xFF34D27A) else Color(0xFFFF9F2E), r, Offset(size.width - r * 1.6f, r * 1.6f))
        }
    }
}

// =====================================================================================================
// compact: a pill around the camera with something on each side
// =====================================================================================================

@Composable
fun CompactContent(item: Ongoing, secondary: Ongoing?, look: IslandLook) {
    val gap = (look.idleW + 10f).dp
    Row(Modifier.fillMaxSize().padding(horizontal = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { CompactLeading(item, look) }
        Spacer(Modifier.width(gap))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { CompactTrailing(item, look) }
        if (secondary != null && !look.sideBubbles) {
            Spacer(Modifier.width(6.dp))
            Box(Modifier.size(22.dp).clip(CircleShape).background(look.surfaceHigh), contentAlignment = Alignment.Center) {
                Icon(iconFor(secondary), null, Modifier.size(14.dp), tint = itemAccent(secondary, look))
            }
        }
    }
}

@Composable
private fun CompactLeading(item: Ongoing, look: IslandLook) {
    when (item) {
        is MediaOngoing -> Cover(item.art, 24.dp, RoundedCornerShape(7.dp), rotating = look.coverRotating && item.playing, accent = itemAccent(item, look))
        is CallOngoing -> Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(24.dp).clip(CircleShape).background(Color(0xFF34C759)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Call, null, Modifier.size(14.dp), tint = Color.White)
            }
        }
        is TimerOngoing -> Icon(if (item.countDown) Icons.Rounded.HourglassTop else Icons.Rounded.Timer, null, Modifier.size(20.dp), tint = itemAccent(item, look))
        is ProgressOngoing -> AppIcon(item.appIcon, 22.dp, look)
        is NavigationOngoing -> item.icon?.let { BitmapImage(it, 22.dp, RoundedCornerShape(5.dp)) }
            ?: Icon(Icons.Rounded.Navigation, null, Modifier.size(20.dp), tint = itemAccent(item, look))
        is ChargingOngoing -> Icon(Icons.Rounded.Bolt, null, Modifier.size(20.dp), tint = Color(0xFF5EE6A8))
        is FlashlightOngoing -> Icon(Icons.Rounded.FlashlightOn, null, Modifier.size(19.dp), tint = Color(0xFFFFE08A))
    }
}

@Composable
private fun CompactTrailing(item: Ongoing, look: IslandLook) {
    val small = 13.sp * look.textScale
    when (item) {
        is MediaOngoing -> if (look.equalizer) Equalizer(item.playing, itemAccent(item, look), Modifier.size(22.dp, 16.dp))
        is CallOngoing -> if (item.ringing) Text(stringResource(R.string.call_incoming_short), color = Color(0xFF34C759), fontSize = small, fontWeight = FontWeight.SemiBold)
        else CallTimer(item.startedAt, Color(0xFF34C759), small)
        is TimerOngoing -> TimerText(item, itemAccent(item, look), small)
        is ProgressOngoing -> ProgressRing(item.progress, look.accent, Modifier.size(20.dp))
        is NavigationOngoing -> Text(item.title, color = look.onSurface, fontSize = small, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
        is ChargingOngoing -> Text("${item.level}%", color = Color(0xFF5EE6A8), fontSize = small, fontWeight = FontWeight.SemiBold)
        is FlashlightOngoing -> Text(stringResource(R.string.cap_on), color = Color(0xFFFFE08A), fontSize = small, fontWeight = FontWeight.SemiBold)
    }
}

/** Small round bubble next to the island for a second ongoing activity. */
@Composable
fun BubbleContent(item: Ongoing, look: IslandLook) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when (item) {
            is MediaOngoing -> Cover(item.art, 24.dp, CircleShape, rotating = item.playing, accent = itemAccent(item, look))
            is ProgressOngoing -> ProgressRing(item.progress, look.accent, Modifier.size(24.dp))
            is ChargingOngoing -> ProgressRing(item.level / 100f, Color(0xFF5EE6A8), Modifier.size(24.dp), icon = Icons.Rounded.Bolt)
            else -> Icon(iconFor(item), null, Modifier.size(18.dp), tint = itemAccent(item, look))
        }
    }
}

fun iconFor(item: Ongoing): ImageVector = when (item) {
    is MediaOngoing -> Icons.Rounded.MusicNote
    is CallOngoing -> Icons.Rounded.Call
    is TimerOngoing -> Icons.Rounded.Timer
    is ProgressOngoing -> Icons.Rounded.Downloading
    is NavigationOngoing -> Icons.Rounded.Navigation
    is ChargingOngoing -> Icons.Rounded.Bolt
    is FlashlightOngoing -> Icons.Rounded.FlashlightOn
}

// =====================================================================================================
// expanded cards
// =====================================================================================================

@Composable
fun ExpandedContent(item: Ongoing, look: IslandLook, cb: IslandCallbacks) {
    when (item) {
        is MediaOngoing -> MediaCard(item, look, cb)
        is CallOngoing -> CallCard(item, look, cb)
        is TimerOngoing -> TimerCard(item, look, cb)
        is ProgressOngoing -> ProgressCard(item, look)
        is NavigationOngoing -> NavigationCard(item, look)
        is ChargingOngoing -> ChargingCard(item, look)
        is FlashlightOngoing -> FlashlightCard(item, look, cb)
    }
}

@Composable
private fun MediaCard(m: MediaOngoing, look: IslandLook, cb: IslandCallbacks) {
    val accent = itemAccent(m, look)
    val accent2 = (if (look.coverColors) m.accent2 else null) ?: look.accent2
    Box(Modifier.fillMaxSize()) {
        PlayerBackdrop(look.playerBackground, m, accent, accent2, m.playing)
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Cover(m.art, 58.dp, RoundedCornerShape(14.dp), rotating = look.coverRotating && m.playing, accent = accent)
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text(m.title, color = look.onSurface, fontSize = 16.sp * look.textScale, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(m.artist, color = look.onSurfaceDim, fontSize = 13.5.sp * look.textScale, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (look.showAppIcon) Text(m.appLabel, color = accent.copy(alpha = 0.9f), fontSize = 11.sp, maxLines = 1)
                }
                if (look.equalizer) Equalizer(m.playing, accent, Modifier.size(26.dp, 20.dp))
            }
            if (look.playerSlider && m.durationMs > 0) {
                Spacer(Modifier.height(12.dp))
                MediaProgress(m, accent, look, cb)
            } else Spacer(Modifier.weight(1f))
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton(Icons.Rounded.SkipPrevious, look, size = 44.dp) { cb.media(MediaCmd.PREVIOUS) }
                RoundIconButton(if (m.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, look, size = 54.dp, filled = true, accent = accent) { cb.media(MediaCmd.PLAY_PAUSE) }
                RoundIconButton(Icons.Rounded.SkipNext, look, size = 44.dp) { cb.media(MediaCmd.NEXT) }
            }
        }
    }
}

@Composable
private fun MediaProgress(m: MediaOngoing, accent: Color, look: IslandLook, cb: IslandCallbacks) {
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(m.playing) { while (m.playing) { now = SystemClock.elapsedRealtime(); delay(500) } }
    var dragging by remember { mutableStateOf<Float?>(null) }
    val pos = m.positionNow(now)
    val frac = dragging ?: (pos.toFloat() / m.durationMs).coerceIn(0f, 1f)
    Column {
        Box(
            Modifier
                .fillMaxWidth()
                .height(18.dp)
                .pointerInput(m.durationMs) {
                    detectHorizontalDragGestures(
                        onDragStart = { o -> dragging = (o.x / size.width).coerceIn(0f, 1f) },
                        onDragEnd = { dragging?.let { cb.seek((it * m.durationMs).toLong()) }; dragging = null },
                        onDragCancel = { dragging = null },
                    ) { ch, _ -> ch.consume(); dragging = (ch.position.x / size.width).coerceIn(0f, 1f) }
                }
                .pointerInput(m.durationMs) { detectTapGestures { o -> cb.seek(((o.x / size.width).coerceIn(0f, 1f) * m.durationMs).toLong()) } },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxWidth().height(if (dragging != null) 8.dp else 5.dp)) {
                val r = CornerRadius(size.height / 2)
                drawRoundRect(look.onSurface.copy(alpha = 0.16f), cornerRadius = r)
                drawRoundRect(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.85f), accent)), size = Size(size.width * frac, size.height), cornerRadius = r)
            }
        }
        Row(Modifier.fillMaxWidth()) {
            Text(fmt(pos), color = look.onSurfaceDim, fontSize = 11.sp)
            Spacer(Modifier.weight(1f))
            Text("-" + fmt((m.durationMs - pos).coerceAtLeast(0)), color = look.onSurfaceDim, fontSize = 11.sp)
        }
    }
}

private fun fmt(ms: Long): String = DateUtils.formatElapsedTime(ms / 1000)

@Composable
private fun PlayerBackdrop(kind: PlayerBackground, m: MediaOngoing, a: Color, b: Color, playing: Boolean) {
    if (kind == PlayerBackground.NONE) return
    val t = loopFloat(playing && kind != PlayerBackground.COVER, 0f, 1f, 6000)
    when (kind) {
        PlayerBackground.COVER -> m.art?.let {
            Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = 0.32f)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.2f), Color.Black.copy(alpha = 0.55f)))))
        }
        PlayerBackground.GLOW -> Canvas(Modifier.fillMaxSize()) {
            val cx = size.width * (0.25f + 0.5f * (0.5f + 0.5f * sin(t * 2 * PI.toFloat())))
            drawCircle(Brush.radialGradient(listOf(a.copy(alpha = 0.38f), Color.Transparent), Offset(cx, size.height * 0.15f), size.width * 0.6f), size.width * 0.6f, Offset(cx, size.height * 0.15f))
            drawCircle(Brush.radialGradient(listOf(b.copy(alpha = 0.32f), Color.Transparent), Offset(size.width - cx, size.height), size.width * 0.55f), size.width * 0.55f, Offset(size.width - cx, size.height))
        }
        PlayerBackground.WAVES -> Canvas(Modifier.fillMaxSize()) {
            for (k in 0..2) {
                val p = Path()
                val amp = size.height * (0.05f + 0.02f * k)
                val base = size.height * (0.72f + 0.08f * k)
                p.moveTo(0f, size.height)
                var x = 0f
                while (x <= size.width) {
                    p.lineTo(x, base + amp * sin((x / size.width * 2.2f + t + k * 0.3f) * 2 * PI.toFloat()))
                    x += 6f
                }
                p.lineTo(size.width, size.height); p.close()
                drawPath(p, (if (k % 2 == 0) a else b).copy(alpha = 0.16f))
            }
        }
        PlayerBackground.RAIN -> Canvas(Modifier.fillMaxSize()) {
            for (i in 0 until 26) {
                val seed = (i * 7919) % 1000 / 1000f
                val x = size.width * seed
                val y = ((t * (0.6f + seed) + seed) % 1f) * size.height
                drawLine(a.copy(alpha = 0.22f), Offset(x, y), Offset(x - 3f, y + 14f), strokeWidth = 2f, cap = StrokeCap.Round)
            }
        }
        PlayerBackground.NONE -> Unit
    }
}

@Composable
private fun CallCard(c: CallOngoing, look: IslandLook, cb: IslandCallbacks) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (c.avatar != null) BitmapImage(c.avatar, 46.dp, CircleShape)
            else Box(Modifier.size(46.dp).clip(CircleShape).background(look.surfaceHigh), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Person, null, tint = look.onSurface)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(c.name, color = look.onSurface, fontSize = 17.sp * look.textScale, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (c.ringing) Text(stringResource(R.string.call_incoming), color = look.onSurfaceDim, fontSize = 13.sp)
                else CallTimer(c.startedAt, Color(0xFF34C759), 13.sp)
            }
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            c.actions.forEach { a ->
                val danger = isDanger(a.title)
                val good = isAnswer(a.title)
                PillButton(
                    a.title, look, Modifier.weight(1f),
                    color = when { danger -> Color(0xFFFF453A); good -> Color(0xFF34C759); else -> null },
                ) { cb.ongoingAction(c, a) }
            }
        }
    }
}

private fun isDanger(t: String) = t.lowercase().let { s -> listOf("decl", "recus", "rechaz", "deslig", "hang", "colgar", "encerr", "end", "finaliz").any { it in s } }
private fun isAnswer(t: String) = t.lowercase().let { s -> listOf("answ", "atend", "contest", "aceit", "accept").any { it in s } }

@Composable
private fun TimerCard(t: TimerOngoing, look: IslandLook, cb: IslandCallbacks) {
    val accent = itemAccent(t, look)
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(if (t.countDown) Icons.Rounded.HourglassTop else Icons.Rounded.Timer, null, Modifier.size(20.dp), tint = accent)
            Spacer(Modifier.width(8.dp))
            Text(t.title, color = look.onSurfaceDim, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            TimerText(t, accent, 30.sp, FontWeight.Medium)
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            t.actions.forEach { a -> PillButton(a.title, look, Modifier.weight(1f), color = if (isDanger(a.title)) Color(0xFFFF453A) else null) { cb.ongoingAction(t, a) } }
        }
    }
}

@Composable
private fun ProgressCard(p: ProgressOngoing, look: IslandLook) {
    val prog by animateFloatAsState(p.progress ?: 0f, tween(500), label = "p")
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(p.appIcon, 38.dp, look)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(p.title, color = look.onSurface, fontSize = 15.sp * look.textScale, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(p.text.ifBlank { p.appLabel }, color = look.onSurfaceDim, fontSize = 12.5.sp * look.textScale, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (p.progress != null) Text("${(p.progress * 100).toInt()}%", color = look.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(14.dp))
        if (p.progress != null) {
            Canvas(Modifier.fillMaxWidth().height(6.dp)) {
                val r = CornerRadius(size.height / 2)
                drawRoundRect(look.onSurface.copy(alpha = 0.14f), cornerRadius = r)
                drawRoundRect(Brush.horizontalGradient(listOf(look.accent, look.accent2)), size = Size(size.width * prog, size.height), cornerRadius = r)
            }
        } else IndeterminateBar(look.accent)
    }
}

@Composable
private fun NavigationCard(n: NavigationOngoing, look: IslandLook) {
    Row(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        if (n.icon != null) BitmapImage(n.icon, 56.dp, RoundedCornerShape(12.dp))
        else Icon(Icons.Rounded.TurnRight, null, Modifier.size(48.dp), tint = Color(0xFF6FD3FF))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(n.title, color = look.onSurface, fontSize = 20.sp * look.textScale, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(n.text, color = look.onSurfaceDim, fontSize = 13.5.sp * look.textScale, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        AppIcon(n.appIcon, 22.dp, look)
    }
}

@Composable
private fun ChargingCard(c: ChargingOngoing, look: IslandLook) {
    val green = Color(0xFF5EE6A8)
    val level by animateFloatAsState(c.level / 100f, tween(1200), label = "lvl")
    val phase = loopFloat(!c.full, 0f, 1f, 2400)
    val ctx = LocalContext.current
    val remaining = remember(c.level) {
        if (android.os.Build.VERSION.SDK_INT >= 28) ctx.getSystemService(android.os.BatteryManager::class.java).computeChargeTimeRemaining() else -1L
    }
    Row(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        // battery drawn as a glass tube filling with liquid
        Box(Modifier.size(width = 54.dp, height = 92.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                val cap = Size(size.width * 0.36f, size.height * 0.07f)
                drawRoundRect(look.onSurface.copy(alpha = 0.5f), Offset((size.width - cap.width) / 2, 0f), cap, CornerRadius(4f))
                val top = cap.height + 3.dp.toPx()
                val body = Size(size.width, size.height - top)
                val r = CornerRadius(14.dp.toPx())
                drawRoundRect(look.onSurface.copy(alpha = 0.10f), Offset(0f, top), body, r)
                val fillTop = top + body.height * (1f - level)
                val p = Path().apply {
                    moveTo(0f, size.height)
                    var x = 0f
                    while (x <= size.width) {
                        lineTo(x, fillTop + 3.dp.toPx() * sin((x / size.width + phase) * 2 * PI.toFloat()))
                        x += 3f
                    }
                    lineTo(size.width, size.height); close()
                }
                val clip = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, top, size.width, size.height, r)) }
                clipPath(clip) {
                    drawPath(p, Brush.verticalGradient(listOf(green, Color(0xFF2FBF8A))))
                }
                drawRoundRect(look.onSurface.copy(alpha = 0.35f), Offset(0f, top), body, r, style = Stroke(1.5.dp.toPx()))
            }
            Icon(Icons.Rounded.Bolt, null, Modifier.align(Alignment.Center).size(26.dp), tint = Color.White.copy(alpha = 0.92f))
        }
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            Text("${c.level}%", color = look.onSurface, fontSize = 38.sp, fontWeight = FontWeight.SemiBold)
            Text(
                stringResource(
                    when {
                        c.full -> R.string.cap_charged
                        c.source == ChargeSource.WIRELESS -> R.string.cap_wireless
                        c.source == ChargeSource.USB -> R.string.cap_usb_charge
                        else -> R.string.cap_charging
                    }
                ),
                color = green, fontSize = 14.sp, fontWeight = FontWeight.Medium,
            )
            if (remaining > 0 && !c.full) Text(stringResource(R.string.full_in, DateUtils.formatElapsedTime(remaining / 1000).substringBeforeLast(":") + " h"), color = look.onSurfaceDim, fontSize = 12.sp)
        }
    }
}

@Composable
private fun FlashlightCard(f: FlashlightOngoing, look: IslandLook, cb: IslandCallbacks) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.FlashlightOn, null, Modifier.size(26.dp), tint = Color(0xFFFFE08A))
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.card_flashlight), color = look.onSurface, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            PillButton(stringResource(R.string.turn_off), look, color = Color(0xFFFFE08A).copy(alpha = 0.25f)) { cb.flashlightOff() }
        }
        if (f.maxStrength > 1) {
            Spacer(Modifier.height(14.dp))
            GlassSlider(f.strength.toFloat() / f.maxStrength, Color(0xFFFFE08A), look, Icons.Rounded.WbSunny) { cb.slider(SliderKind.FLASHLIGHT, it) }
        }
    }
}

// =====================================================================================================
// alerts
// =====================================================================================================

@Composable
fun EventContent(a: EventAlert, look: IslandLook) {
    Row(Modifier.fillMaxSize().padding(start = 7.dp, end = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(a.tint.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
            Icon(a.icon, null, Modifier.size(17.dp), tint = a.tint)
        }
        Spacer(Modifier.width(9.dp))
        Text(
            a.text, color = look.onSurface, fontSize = 14.sp * look.textScale, fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
        if (a.trailing != null) {
            Text(a.trailing, color = a.tint, fontSize = 14.sp * look.textScale, fontWeight = FontWeight.SemiBold)
        }
        if (a.level != null) {
            Spacer(Modifier.width(7.dp))
            ProgressRing(a.level, a.tint, Modifier.size(18.dp))
        }
    }
}

@Composable
fun NotificationContent(n: NotificationAlert, look: IslandLook, replying: Boolean, cb: IslandCallbacks) {
    val ts = look.textScale
    val expressive = look.cardDesign == CardDesign.EXPRESSIVE
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(
            Modifier.fillMaxWidth().weight(1f).clickable(remember { MutableInteractionSource() }, null) { cb.notifOpen(n) },
            verticalAlignment = Alignment.Top,
        ) {
            val big = n.largeIcon
            Box {
                if (big != null) BitmapImage(big, if (expressive) 44.dp else 38.dp, shapeFor(look.iconShape))
                else AppIcon(n.appIcon, if (expressive) 44.dp else 38.dp, look)
                if (big != null && look.showAppIcon && n.appIcon != null) {
                    Box(Modifier.align(Alignment.BottomEnd).padding(0.dp).size(18.dp).clip(CircleShape).background(Color.Black).padding(1.5.dp)) {
                        BitmapImage(n.appIcon, 15.dp, CircleShape)
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (look.showAppIcon) Text(n.appLabel, color = n.color.copy(alpha = 0.95f), fontSize = 11.5.sp * ts, fontWeight = FontWeight.Medium, maxLines = 1, modifier = Modifier.weight(1f, false))
                    Spacer(Modifier.weight(1f))
                    Text(stringResource(R.string.now), color = look.onSurfaceDim, fontSize = 11.sp)
                }
                Text(n.title, color = look.onSurface, fontSize = 15.5.sp * ts, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (n.text.isNotBlank()) Text(n.text, color = look.onSurfaceDim, fontSize = 13.5.sp * ts, maxLines = 3, overflow = TextOverflow.Ellipsis, lineHeight = 18.sp * ts)
            }
        }
        if (!replying && n.suggestions.isNotEmpty() && n.replyAction != null) {
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                n.suggestions.forEach { s ->
                    Box(
                        Modifier.height(32.dp).clip(RoundedCornerShape(16.dp))
                            .background(n.color.copy(alpha = 0.18f))
                            .clickable { cb.sendReply(n, s) }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(s, color = look.onSurface, fontSize = 13.sp * ts, maxLines = 1, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        if (replying) {
            ReplyField(n, look, cb)
        } else if (n.actions.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                n.actions.forEach { a ->
                    PillButton(a.title, look, Modifier.weight(1f), accent = n.color) {
                        if (a.remoteInput != null && look.quickReply) cb.startReply(n) else cb.notifAction(n, a)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReplyField(n: NotificationAlert, look: IslandLook, cb: IslandCallbacks) {
    var text by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(120); runCatching { focus.requestFocus() } }
    Spacer(Modifier.height(8.dp))
    Row(
        Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(23.dp)).background(look.onSurface.copy(alpha = 0.10f)).padding(start = 16.dp, end = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            if (text.isEmpty()) Text(stringResource(R.string.reply_hint), color = look.onSurfaceDim, fontSize = 14.sp)
            BasicTextField(
                text, { text = it },
                Modifier.fillMaxWidth().focusRequester(focus),
                textStyle = TextStyle(color = look.onSurface, fontSize = 14.sp),
                cursorBrush = SolidColor(n.color),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (text.isNotBlank()) cb.sendReply(n, text) }),
            )
        }
        Box(
            Modifier.size(36.dp).clip(CircleShape).background(if (text.isBlank()) look.onSurface.copy(alpha = 0.1f) else n.color).clickable { if (text.isNotBlank()) cb.sendReply(n, text) else cb.cancelReply() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(if (text.isBlank()) Icons.Rounded.Close else Icons.AutoMirrored.Rounded.Send, null, Modifier.size(18.dp), tint = Color.White)
        }
    }
}

@Composable
fun SliderContent(kind: SliderKind, fixed: Float?, look: IslandLook, cb: IslandCallbacks) {
    var value by remember { mutableFloatStateOf(fixed ?: cb.sliderValue(kind)) }
    LaunchedEffect(fixed) { if (fixed != null) value = fixed }
    val (icon, color) = when (kind) {
        SliderKind.VOLUME -> Icons.AutoMirrored.Rounded.VolumeUp to look.accent
        SliderKind.BRIGHTNESS -> Icons.Rounded.LightMode to Color(0xFFFFD166)
        SliderKind.FLASHLIGHT -> Icons.Rounded.FlashlightOn to Color(0xFFFFE08A)
    }
    Box(Modifier.fillMaxSize().padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
        GlassSlider(value, color, look, icon) { value = it; cb.slider(kind, it) }
    }
}

@Composable
fun ShortcutsContent(look: IslandLook, cb: IslandCallbacks) {
    val ctx = LocalContext.current
    val entries = remember { Settings.shortcuts.get().split("\n").filter { it.isNotBlank() }.take(6) }
    if (entries.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.shortcuts_empty), color = look.onSurfaceDim, fontSize = 13.sp)
        }
        return
    }
    Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        entries.forEach { e ->
            Column(Modifier.width(56.dp).clickable { cb.shortcut(e) }, horizontalAlignment = Alignment.CenterHorizontally) {
                if (e.startsWith("app:")) {
                    val pkg = e.removePrefix("app:")
                    val bmp = remember(pkg) { runCatching { ctx.packageManager.getApplicationIcon(pkg).toBitmap(96) }.getOrNull() }
                    AppIcon(bmp, 44.dp, look)
                    Text(remember(pkg) { runCatching { ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg) }, color = look.onSurfaceDim, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                } else {
                    val name = e.removePrefix("tel:").substringBefore("|")
                    Box(Modifier.size(44.dp).clip(CircleShape).background(Color(0xFF34C759).copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
                        Text(name.take(1).uppercase(), color = Color(0xFF34C759), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(name, color = look.onSurfaceDim, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

// =====================================================================================================
// building blocks
// =====================================================================================================

fun shapeFor(s: IconShape): Shape = when (s) {
    IconShape.CIRCLE -> CircleShape
    IconShape.SQUIRCLE -> RoundedCornerShape(32)
    IconShape.ROUNDED -> RoundedCornerShape(22)
    IconShape.SQUARE -> RoundedCornerShape(8)
}

@Composable
fun AppIcon(b: Bitmap?, size: Dp, look: IslandLook) {
    if (b != null) BitmapImage(b, size, shapeFor(look.iconShape))
    else Box(Modifier.size(size).clip(shapeFor(look.iconShape)).background(look.surfaceHigh), contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.Notifications, null, Modifier.size(size * 0.55f), tint = look.onSurfaceDim)
    }
}

@Composable
fun BitmapImage(b: Bitmap, size: Dp, shape: Shape) {
    val img = remember(b) { b.asImageBitmap() }
    Image(img, null, Modifier.size(size).clip(shape), contentScale = ContentScale.Crop)
}

@Composable
fun Cover(art: Bitmap?, size: Dp, shape: Shape, rotating: Boolean, accent: Color) {
    val angle = loopFloat(rotating, 0f, 360f, 9000)
    val mod = Modifier.size(size).then(if (rotating) Modifier.rotate(angle) else Modifier)
    val sh = if (rotating) CircleShape else shape
    if (art != null) {
        val img = remember(art) { art.asImageBitmap() }
        Image(img, null, mod.clip(sh), contentScale = ContentScale.Crop)
    } else {
        Box(mod.clip(sh).background(Brush.linearGradient(listOf(accent.copy(alpha = 0.7f), accent.copy(alpha = 0.25f)))), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.MusicNote, null, Modifier.size(size * 0.5f), tint = Color.White)
        }
    }
}

@Composable
fun Equalizer(playing: Boolean, color: Color, modifier: Modifier) {
    val t = loopFloat(playing, 0f, 1f, 900)
    Canvas(modifier) {
        val bars = 4
        val gap = size.width / (bars * 2f)
        val w = gap
        for (i in 0 until bars) {
            val h = if (!playing) 0.22f else (0.3f + 0.7f * (0.5f + 0.5f * sin((t + i * 0.27f) * 2 * PI.toFloat() * (1 + i % 2))))
            val bh = size.height * h
            drawRoundRect(color, Offset(i * (w + gap) + gap / 2, (size.height - bh) / 2), Size(w, bh), CornerRadius(w / 2))
        }
    }
}

@Composable
fun ProgressRing(p: Float?, color: Color, modifier: Modifier, icon: ImageVector? = null) {
    val spin = loopFloat(p == null, 0f, 360f, 1100)
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val s = size.minDimension * 0.14f
            val o = Offset(s / 2, s / 2)
            val sz = Size(size.width - s, size.height - s)
            drawArc(color.copy(alpha = 0.22f), 0f, 360f, false, o, sz, style = Stroke(s))
            if (p != null) drawArc(color, -90f, 360f * p.coerceIn(0f, 1f), false, o, sz, style = Stroke(s, cap = StrokeCap.Round))
            else drawArc(color, spin, 90f, false, o, sz, style = Stroke(s, cap = StrokeCap.Round))
        }
        if (icon != null) Icon(icon, null, Modifier.fillMaxSize(0.55f), tint = color)
    }
}

@Composable
private fun IndeterminateBar(color: Color) {
    val x = loopFloat(true, -0.4f, 1.1f, 1300)
    Canvas(Modifier.fillMaxWidth().height(6.dp)) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(color.copy(alpha = 0.18f), cornerRadius = r)
        drawRoundRect(color, Offset(size.width * x, 0f), Size(size.width * 0.3f, size.height), r)
    }
}

@Composable
fun CallTimer(startedAt: Long, color: Color, size: TextUnit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAt) { while (true) { now = System.currentTimeMillis(); delay(1000) } }
    val sec = if (startedAt > 0) (now - startedAt).coerceAtLeast(0) / 1000 else 0
    Text(DateUtils.formatElapsedTime(sec), color = color, fontSize = size, fontWeight = FontWeight.SemiBold)
}

@Composable
fun TimerText(t: TimerOngoing, color: Color, size: TextUnit, weight: FontWeight = FontWeight.SemiBold) {
    if (!t.running || t.base <= 0) {
        Text(t.staticText ?: "--:--", color = color, fontSize = size, fontWeight = weight)
        return
    }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(t.base) { while (true) { now = System.currentTimeMillis(); delay(250) } }
    val ms = if (t.countDown) (t.base - now).coerceAtLeast(0) else (now - t.base).coerceAtLeast(0)
    Text(DateUtils.formatElapsedTime((ms + if (t.countDown) 999 else 0) / 1000), color = color, fontSize = size, fontWeight = weight)
}

@Composable
fun RoundIconButton(icon: ImageVector, look: IslandLook, size: Dp, filled: Boolean = false, accent: Color = look.accent, onClick: () -> Unit) {
    val press = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (filled) look.onSurface.copy(alpha = 0.92f) else Color.Transparent)
            .clickable(press, null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, Modifier.size(size * 0.56f), tint = if (filled) Color(0xFF15171B) else look.onSurface)
    }
}

@Composable
fun PillButton(text: String, look: IslandLook, modifier: Modifier = Modifier, color: Color? = null, accent: Color = look.accent, onClick: () -> Unit) {
    val base = color ?: accent
    val (bg, fg, border) = when {
        color != null -> Triple(color, Color.White, null)
        look.buttonStyle == ButtonStyle.FILLED -> Triple(base, Color(0xFF111316), null)
        look.buttonStyle == ButtonStyle.TONAL -> Triple(look.onSurface.copy(alpha = 0.12f), look.onSurface, null)
        else -> Triple(Color.Transparent, look.onSurface, look.onSurface.copy(alpha = 0.35f))
    }
    Box(
        modifier
            .height(38.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(bg)
            .then(if (border != null) Modifier.border(1.dp, border, RoundedCornerShape(19.dp)) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = fg, fontSize = 13.5.sp * look.textScale, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A thick rounded slider, like the ones of the control center. */
@Composable
fun GlassSlider(value: Float, color: Color, look: IslandLook, icon: ImageVector, onChange: (Float) -> Unit) {
    var v by remember { mutableFloatStateOf(value) }
    LaunchedEffect(value) { v = value }
    val shown by animateFloatAsState(v, tween(80), label = "v")
    Box(
        Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(21.dp))
            .background(look.onSurface.copy(alpha = 0.12f))
            .pointerInput(Unit) {
                detectHorizontalDragGestures { ch, _ -> ch.consume(); v = (ch.position.x / size.width).coerceIn(0f, 1f); onChange(v) }
            }
            .pointerInput(Unit) { detectTapGestures { o -> v = (o.x / size.width).coerceIn(0f, 1f); onChange(v) } }
            .drawBehind {
                drawRoundRect(color.copy(alpha = 0.9f), size = Size(size.width * shown, size.height), cornerRadius = CornerRadius(size.height / 2))
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Icon(icon, null, Modifier.padding(start = 12.dp).size(20.dp), tint = if (shown > 0.12f) Color(0xFF15171B) else look.onSurface)
        Text("${(shown * 100).toInt()}%", Modifier.align(Alignment.CenterEnd).padding(end = 14.dp), color = look.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

