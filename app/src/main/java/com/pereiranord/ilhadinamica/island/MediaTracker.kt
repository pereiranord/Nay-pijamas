package com.pereiranord.ilhadinamica.island

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import com.pereiranord.ilhadinamica.data.CardType
import com.pereiranord.ilhadinamica.data.Settings
import java.util.concurrent.Executors

/**
 * Follows the phone's media sessions (needs notification access) and keeps a [MediaOngoing] card up to date.
 * Picks the session that is playing; a paused one stays for "player close delay" seconds, then goes away.
 */
object MediaTracker {
    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private var msm: MediaSessionManager? = null
    private var appContext: Context? = null
    private var controllers: List<MediaController> = emptyList()
    private var active: MediaController? = null
    private val callbacks = mutableMapOf<MediaController, MediaController.Callback>()
    private var lastArt: Bitmap? = null
    private var lastColors: Pair<Color?, Color?> = null to null
    private val removePaused = Runnable { IslandController.removeOngoing(CardType.MEDIA.name) }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { list -> onSessions(list ?: emptyList()) }

    fun start(context: Context, listener: ComponentName) {
        appContext = context.applicationContext
        val m = context.getSystemService(MediaSessionManager::class.java)
        msm = m
        runCatching {
            m.addOnActiveSessionsChangedListener(sessionsListener, listener, main)
            onSessions(m.getActiveSessions(listener))
        }
    }

    fun stop() {
        runCatching { msm?.removeOnActiveSessionsChangedListener(sessionsListener) }
        callbacks.forEach { (c, cb) -> c.unregisterCallback(cb) }
        callbacks.clear()
        controllers = emptyList()
        active = null
        IslandController.removeOngoing(CardType.MEDIA.name)
    }

    private fun onSessions(list: List<MediaController>) {
        val gone = callbacks.keys.filter { c -> list.none { it.sessionToken == c.sessionToken } }
        gone.forEach { c -> callbacks.remove(c)?.let { c.unregisterCallback(it) } }
        for (c in list) {
            if (callbacks.keys.any { it.sessionToken == c.sessionToken }) continue
            val cb = object : MediaController.Callback() {
                override fun onPlaybackStateChanged(state: PlaybackState?) = choose()
                override fun onMetadataChanged(metadata: MediaMetadata?) = choose()
                override fun onSessionDestroyed() = choose()
            }
            c.registerCallback(cb, main)
            callbacks[c] = cb
        }
        controllers = list
        choose()
    }

    private fun choose() {
        val playing = controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
        val pick = playing ?: active?.takeIf { a -> controllers.any { it.sessionToken == a.sessionToken } } ?: controllers.firstOrNull()
        active = pick
        publish(pick)
    }

    private fun publish(c: MediaController?) {
        val md = c?.metadata
        val st = c?.playbackState
        if (c == null || md == null || st == null || st.state == PlaybackState.STATE_NONE || st.state == PlaybackState.STATE_STOPPED) {
            main.removeCallbacks(removePaused)
            IslandController.removeOngoing(CardType.MEDIA.name)
            return
        }
        val title = md.getString(MediaMetadata.METADATA_KEY_TITLE) ?: md.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE) ?: return
        val artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: md.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: md.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE) ?: ""
        val art = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: md.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: md.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val playing = st.state == PlaybackState.STATE_PLAYING || st.state == PlaybackState.STATE_BUFFERING
        val label = appContext?.let { ctx ->
            runCatching { ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(c.packageName, 0)).toString() }.getOrNull()
        } ?: c.packageName

        fun emit(colors: Pair<Color?, Color?>) {
            IslandController.setOngoing(
                MediaOngoing(
                    title = title,
                    artist = artist,
                    art = art,
                    playing = playing,
                    durationMs = md.getLong(MediaMetadata.METADATA_KEY_DURATION),
                    positionMs = st.position,
                    positionAt = if (st.lastPositionUpdateTime > 0) st.lastPositionUpdateTime else SystemClock.elapsedRealtime(),
                    speed = if (st.playbackSpeed == 0f) 1f else st.playbackSpeed,
                    accent = colors.first,
                    accent2 = colors.second,
                    pkg = c.packageName,
                    appLabel = label,
                )
            )
        }

        if (art != null && art !== lastArt && Settings.playerCoverColors.get()) {
            lastArt = art
            emit(lastColors)
            worker.execute {
                val p = runCatching { Palette.from(art).maximumColorCount(12).generate() }.getOrNull()
                val a = p?.let { (it.vibrantSwatch ?: it.lightVibrantSwatch ?: it.dominantSwatch)?.rgb }
                val b = p?.let { (it.darkVibrantSwatch ?: it.mutedSwatch ?: it.darkMutedSwatch)?.rgb }
                val colors = (a?.let { Color(it) }) to (b?.let { Color(it) })
                main.post { lastColors = colors; if (active === c) publish(c) }
            }
        } else {
            if (art == null) lastColors = null to null
            emit(lastColors)
        }

        main.removeCallbacks(removePaused)
        if (!playing) main.postDelayed(removePaused, Settings.playerCloseDelay.get().coerceAtLeast(1) * 1000L)
    }

    fun playPause() {
        val c = active ?: return
        if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause() else c.transportControls.play()
    }

    fun next() { active?.transportControls?.skipToNext() }
    fun previous() { active?.transportControls?.skipToPrevious() }
    fun seekTo(ms: Long) { active?.transportControls?.seekTo(ms) }
    fun sessionActivity(): PendingIntent? = active?.sessionActivity
}
