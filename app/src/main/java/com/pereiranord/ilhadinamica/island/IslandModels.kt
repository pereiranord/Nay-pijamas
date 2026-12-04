package com.pereiranord.ilhadinamica.island

import android.app.PendingIntent
import android.app.RemoteInput
import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.pereiranord.ilhadinamica.data.CardType
import com.pereiranord.ilhadinamica.data.SystemEvent

/** Something the island shows for a short while, then goes away. */
sealed interface IslandAlert {
    val id: String
    /** How long it stays, in ms; 0 = until the user dismisses it. */
    val durationMs: Long
}

data class EventAlert(
    val event: SystemEvent?,
    val text: String,
    val icon: ImageVector,
    val tint: Color,
    /** Optional value 0..1 drawn as a small ring next to the text (battery level, for example). */
    val level: Float? = null,
    val trailing: String? = null,
    override val durationMs: Long = 2600,
    override val id: String = "ev-${event?.name}-${System.nanoTime()}",
) : IslandAlert

data class NotifAction(
    val title: String,
    val intent: PendingIntent?,
    val remoteInput: RemoteInput?,
    val allInputs: Array<RemoteInput>?,
) {
    override fun equals(other: Any?) = other is NotifAction && other.title == title && other.intent == intent
    override fun hashCode() = title.hashCode() * 31 + (intent?.hashCode() ?: 0)
}

data class NotificationAlert(
    val key: String,
    val pkg: String,
    val appLabel: String,
    val title: String,
    val text: String,
    val appIcon: Bitmap?,
    val largeIcon: Bitmap?,
    val color: Color,
    val actions: List<NotifAction>,
    val contentIntent: PendingIntent?,
    val postedAt: Long,
    val autoCancel: Boolean,
    override val durationMs: Long,
    /** Ready answers: the app's own choices and Android's suggested replies, sent with one tap. */
    val suggestions: List<String> = emptyList(),
    override val id: String = "n-$key-$postedAt",
) : IslandAlert {
    val replyAction get() = actions.firstOrNull { it.remoteInput != null }
}

/** Volume changed while something plays: a slider for two seconds. */
data class VolumeAlert(
    val level: Int,
    val max: Int,
    override val durationMs: Long = 1800,
    override val id: String = "volume",
) : IslandAlert

/** Brightness / volume / flashlight slider opened by a gesture. */
data class SliderAlert(
    val kind: com.pereiranord.ilhadinamica.data.SliderKind,
    override val durationMs: Long = 4000,
    override val id: String = "slider",
) : IslandAlert

data class ShortcutsAlert(
    override val durationMs: Long = 6000,
    override val id: String = "shortcuts",
) : IslandAlert

/** Something that keeps going while the island follows it (music, a call, a timer...). */
sealed interface Ongoing {
    val type: CardType
    val pkg: String?
    val key: String get() = type.name
}

data class MediaOngoing(
    val title: String,
    val artist: String,
    val art: Bitmap?,
    val playing: Boolean,
    val durationMs: Long,
    val positionMs: Long,
    val positionAt: Long,
    val speed: Float,
    val accent: Color?,
    val accent2: Color?,
    override val pkg: String?,
    val appLabel: String,
) : Ongoing {
    override val type = CardType.MEDIA
    fun positionNow(now: Long = android.os.SystemClock.elapsedRealtime()): Long =
        if (!playing) positionMs else (positionMs + ((now - positionAt) * speed).toLong()).coerceAtMost(if (durationMs > 0) durationMs else Long.MAX_VALUE)
}

data class CallOngoing(
    val name: String,
    val subtitle: String,
    /** Wall-clock start of the call, or 0 while it rings. */
    val startedAt: Long,
    val ringing: Boolean,
    val avatar: Bitmap?,
    val actions: List<NotifAction>,
    val contentIntent: PendingIntent?,
    override val pkg: String?,
) : Ongoing {
    override val type = CardType.CALL
}

data class TimerOngoing(
    val title: String,
    /** Wall-clock base: the end of a countdown, or the start of a stopwatch. */
    val base: Long,
    val countDown: Boolean,
    val running: Boolean,
    val staticText: String?,
    val actions: List<NotifAction>,
    val contentIntent: PendingIntent?,
    override val pkg: String?,
) : Ongoing {
    override val type = CardType.TIMER
}

data class ProgressOngoing(
    val title: String,
    val text: String,
    /** 0..1, or null when the app does not say how far it is. */
    val progress: Float?,
    val appIcon: Bitmap?,
    val appLabel: String,
    val contentIntent: PendingIntent?,
    override val pkg: String?,
    override val key: String,
) : Ongoing {
    override val type = CardType.PROGRESS
}

data class NavigationOngoing(
    val title: String,
    val text: String,
    val icon: Bitmap?,
    val appIcon: Bitmap?,
    val contentIntent: PendingIntent?,
    override val pkg: String?,
) : Ongoing {
    override val type = CardType.NAVIGATION
}

data class ChargingOngoing(
    val level: Int,
    val source: ChargeSource,
    val full: Boolean,
) : Ongoing {
    override val type = CardType.CHARGING
    override val pkg: String? = null
}

enum class ChargeSource { AC, USB, WIRELESS, OTHER }

data class FlashlightOngoing(val strength: Int, val maxStrength: Int) : Ongoing {
    override val type = CardType.FLASHLIGHT
    override val pkg: String? = null
}
