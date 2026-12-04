package com.pereiranord.ilhadinamica.ui.components

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.createBitmap
import com.pereiranord.ilhadinamica.R
import com.pereiranord.ilhadinamica.data.Prefs
import com.pereiranord.ilhadinamica.data.SystemEvent
import com.pereiranord.ilhadinamica.island.ChargeSource
import com.pereiranord.ilhadinamica.island.ChargingOngoing
import com.pereiranord.ilhadinamica.island.Environment
import com.pereiranord.ilhadinamica.island.EventAlert
import com.pereiranord.ilhadinamica.island.MediaOngoing
import com.pereiranord.ilhadinamica.island.NotifAction
import com.pereiranord.ilhadinamica.island.NotificationAlert
import com.pereiranord.ilhadinamica.island.TimerOngoing
import com.pereiranord.ilhadinamica.island.ui.IslandCallbacks
import com.pereiranord.ilhadinamica.island.ui.IslandGeometry
import com.pereiranord.ilhadinamica.island.ui.IslandLook
import com.pereiranord.ilhadinamica.island.ui.IslandMode
import com.pereiranord.ilhadinamica.island.ui.IslandView
import com.pereiranord.ilhadinamica.island.ui.islandSpring
import com.pereiranord.ilhadinamica.ui.theme.LocalIlha
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Demo content used by the previews (and the screenshots of the store page). */
object Demo {
    val art: Bitmap by lazy {
        createBitmap(160, 160).also { b ->
            val c = android.graphics.Canvas(b)
            val p = Paint().apply { shader = LinearGradient(0f, 0f, 160f, 160f, 0xFFFF7AA8.toInt(), 0xFF6A5CFF.toInt(), Shader.TileMode.CLAMP) }
            c.drawRect(0f, 0f, 160f, 160f, p)
            p.shader = null; p.color = 0x55FFFFFF; c.drawCircle(110f, 50f, 34f, p)
            p.color = 0x33000000; c.drawCircle(40f, 130f, 50f, p)
        }
    }

    fun media(playing: Boolean = true) = MediaOngoing(
        "Noites de Neon", "Aurora Lab", art, playing, 214_000, 82_000, android.os.SystemClock.elapsedRealtime(), 1f,
        Color(0xFFFF7AA8), Color(0xFF6A5CFF), "demo", "Música",
    )

    fun charging() = ChargingOngoing(68, ChargeSource.AC, false)
    fun timer() = TimerOngoing("Timer", System.currentTimeMillis() + 5 * 60_000, countDown = true, running = true, staticText = null, actions = emptyList(), contentIntent = null, pkg = null)

    fun notification(text: String, title: String, app: String) = NotificationAlert(
        "demo", "demo", app, title, text, null, null, Color(0xFF5EE6A8),
        listOf(NotifAction("Responder", null, null, null), NotifAction("Marcar como lida", null, null, null)),
        null, System.currentTimeMillis(), false, 0,
    )
}

/**
 * The island on a mock phone top, cycling through what it can do. Uses the real island drawing code with the
 * current settings, so every change in the app shows up here at once.
 */
@Composable
fun IslandPreview(
    modifier: Modifier = Modifier,
    height: Int = 300,
    fixed: IslandMode? = null,
    cycle: Boolean = true,
    /** Island effects animate on every frame; only the Island tab shows them, to keep the app smooth. */
    effects: Boolean = false,
) {
    val ctx = LocalContext.current
    val c = LocalIlha.current
    val version by produceState(0) { Prefs.changes().collect { value++ } }
    val look = remember(version) { IslandLook.read(ctx) }
    val charging = stringResource(R.string.cap_charging)
    val headphones = stringResource(R.string.cap_connected)
    val notifTitle = stringResource(R.string.demo_notif_title)
    val notifText = stringResource(R.string.demo_notif_text)
    val modes = remember(charging, headphones) {
        listOf(
            IslandMode.Idle,
            IslandMode.Alerting(EventAlert(SystemEvent.CHARGING_ON, charging, Icons.Rounded.Bolt, Color(0xFF5EE6A8), 0.68f, "68%")),
            IslandMode.Compact(Demo.media(), Demo.timer()),
            IslandMode.Expanded(Demo.media()),
            IslandMode.Alerting(Demo.notification(notifText, notifTitle, "Mensagens")),
            IslandMode.Alerting(EventAlert(SystemEvent.HEADPHONES_ON, headphones, Icons.Rounded.Headphones, Color(0xFF7CC4FF))),
            IslandMode.Expanded(Demo.charging()),
        )
    }
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(cycle, fixed) {
        if (!cycle || fixed != null) return@LaunchedEffect
        while (true) { delay(2900); index = (index + 1) % modes.size }
    }
    val mode = fixed ?: modes[index]

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(RoundedCornerShape(34.dp))
            .border(1.dp, Color.White.copy(alpha = if (c.dark) 0.08f else 0.6f), RoundedCornerShape(34.dp)),
    ) {
        AuroraBackground(animate = false)
        // fake status bar
        Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("9:41", color = c.fg, fontSize = 13.sp)
            Spacer(Modifier.weight(1f))
            Text("5G  82%", color = c.fg, fontSize = 12.sp)
        }
        val screenW = maxWidth.value
        val g = IslandGeometry.target(mode, look.copy(offsetX = 0f, offsetY = 12f), screenW)
        val w = remember { Animatable(g.w) }
        val h = remember { Animatable(g.h) }
        val r = remember { Animatable(g.corner) }
        LaunchedEffect(g, look) {
            val spec = islandSpring<Float>(look)
            launch { w.animateTo(g.w, spec) }
            launch { h.animateTo(g.h, spec) }
            launch { r.animateTo(g.corner, spec) }
        }
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = g.top.dp)
                .size(w.value.coerceAtLeast(0f).dp, h.value.coerceAtLeast(0f).dp)
        ) {
            if (mode !is IslandMode.Hidden) androidx.compose.runtime.CompositionLocalProvider(
                com.pereiranord.ilhadinamica.island.ui.LocalFreezeMotion provides !effects,
            ) { IslandView(
                mode = mode,
                look = look,
                env = Environment(batteryLevel = 68, charging = true),
                target = g,
                corner = r.value,
                windowGlass = false,
                economy = !effects,
                callbacks = IslandCallbacks.None,
            ) }
        }
    }
}

