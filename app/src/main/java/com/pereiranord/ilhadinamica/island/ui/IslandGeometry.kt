package com.pereiranord.ilhadinamica.island.ui

import com.pereiranord.ilhadinamica.data.CollapsedMode
import com.pereiranord.ilhadinamica.island.CallOngoing
import com.pereiranord.ilhadinamica.island.ChargingOngoing
import com.pereiranord.ilhadinamica.island.EventAlert
import com.pereiranord.ilhadinamica.island.FlashlightOngoing
import com.pereiranord.ilhadinamica.island.IslandAlert
import com.pereiranord.ilhadinamica.island.MediaOngoing
import com.pereiranord.ilhadinamica.island.NavigationOngoing
import com.pereiranord.ilhadinamica.island.NotificationAlert
import com.pereiranord.ilhadinamica.island.Ongoing
import com.pereiranord.ilhadinamica.island.ProgressOngoing
import com.pereiranord.ilhadinamica.island.ShortcutsAlert
import com.pereiranord.ilhadinamica.island.SliderAlert
import com.pereiranord.ilhadinamica.island.TimerOngoing
import com.pereiranord.ilhadinamica.island.VolumeAlert

/** What the island is doing. */
sealed interface IslandMode {
    data object Hidden : IslandMode
    data object Idle : IslandMode
    data class Compact(val item: Ongoing, val secondary: Ongoing?) : IslandMode
    data class Expanded(val item: Ongoing) : IslandMode
    data class Alerting(val alert: IslandAlert, val replying: Boolean = false) : IslandMode

    /** Changes of this key swap the content with a transition; same key = the content just updates. */
    val contentKey: String
        get() = when (this) {
            Hidden -> "hidden"
            Idle -> "idle"
            is Compact -> "c-${item.key}"
            is Expanded -> "e-${item.key}"
            is Alerting -> "a-${alert.id}"
        }
}

data class Geo(val w: Float, val h: Float, val corner: Float, val top: Float)

object IslandGeometry {
    fun compactHeight(look: IslandLook) = maxOf(look.idleH + 6f, 36f)

    fun idleSize(look: IslandLook): Pair<Float, Float> = when (look.collapsedMode) {
        CollapsedMode.CUTOUT -> {
            val ring = if (look.batteryRing) (look.batteryRingWidth + 3f) * 2 else 0f
            (look.idleW + ring) to (look.idleH + ring)
        }
        CollapsedMode.DOT -> 12f to 12f
        CollapsedMode.HIDDEN -> 0f to 0f
    }

    /** Target size of the island in dp for [mode], on a screen [screenW] dp wide. */
    fun target(mode: IslandMode, look: IslandLook, screenW: Float): Geo {
        val maxW = (screenW - 16f).coerceAtLeast(200f)
        val expW = minOf(look.expandedWidth, maxW)
        val compactH = compactHeight(look)
        val corner = look.expandedCorner
        val (w, h, c) = when (mode) {
            IslandMode.Hidden -> Triple(0f, 0f, 0f)
            IslandMode.Idle -> {
                val (iw, ih) = idleSize(look)
                Triple(iw, ih, look.roundness * minOf(iw, ih) / 2f)
            }
            is IslandMode.Compact -> Triple(minOf(look.compactWidth.coerceAtLeast(look.idleW + 120f), maxW), compactH, compactH / 2f)
            is IslandMode.Expanded -> Triple(expW, expandedHeight(mode.item, look), corner)
            is IslandMode.Alerting -> when (val a = mode.alert) {
                is EventAlert -> {
                    val textW = a.text.length * 7.4f * look.textScale + (a.trailing?.length ?: 0) * 7.6f + if (a.level != null) 26f else 0f
                    val w = (look.idleW + 96f + textW).coerceIn(look.idleW + 150f, minOf(340f, maxW))
                    val hh = compactH + 4f
                    Triple(w, hh, hh / 2f)
                }
                is NotificationAlert -> Triple(expW, notificationHeight(a, look, expW, mode.replying), corner)
                is VolumeAlert, is SliderAlert -> Triple(minOf(300f, maxW), 64f, 32f)
                is ShortcutsAlert -> Triple(expW, 112f, corner)
            }
        }
        // compact shapes stay centred on the camera; taller ones grow downwards from there
        val top = look.offsetY - ((minOf(h, compactH) - look.idleH) / 2f).coerceAtLeast(0f)
        return Geo(w, h, c.coerceAtMost(h / 2f), top)
    }

    fun expandedHeight(item: Ongoing, look: IslandLook): Float {
        val t = look.textScale
        return when (item) {
            is MediaOngoing -> if (look.playerSlider) 196f * t.coerceAtLeast(1f) else 166f
            is CallOngoing -> 136f
            is TimerOngoing -> 124f
            is ProgressOngoing -> 116f * t
            is NavigationOngoing -> 118f * t
            is ChargingOngoing -> 132f
            is FlashlightOngoing -> 120f
        }
    }

    fun notificationHeight(n: NotificationAlert, look: IslandLook, width: Float, replying: Boolean): Float {
        val t = look.textScale
        val charsPerLine = ((width - 96f) / (7.3f * t)).coerceAtLeast(10f)
        val lines = if (n.text.isBlank()) 0 else minOf(3, ((n.text.length / charsPerLine).toInt() + 1))
        var h = 22f + 20f * t + 22f * t + lines * 19f * t + 18f
        if (n.actions.isNotEmpty() && !replying) h += 48f
        if (n.suggestions.isNotEmpty() && n.replyAction != null && !replying) h += 40f * t.coerceAtLeast(1f)
        if (replying) h += 58f
        return h.coerceAtLeast(84f)
    }
}
