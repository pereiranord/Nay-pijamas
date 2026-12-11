package com.pereira.music.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.pereira.music.App
import com.pereira.music.MainActivity
import com.pereira.music.core.ScrobbleTracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Player de verdade mora aqui, nao na tela: toca com o app fechado, e
 * scrobble e contagem de reproducao tambem acontecem aqui pelo mesmo motivo.
 */
class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null
    private lateinit var player: ExoPlayer
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var ticker: Job? = null

    private var tracker: ScrobbleTracker? = null
    private var playCounted = false
    private var listenedForPlay = 0L
    private var startedAtSec = 0L

    private val app get() = application as App

    override fun onCreate() {
        super.onCreate()
        player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        player.addListener(listener)
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).putExtra("open", "player"),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaSession.Builder(this, player).setSessionActivity(open).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    private val listener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            startTracking(mediaItem)
            saveQueue()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) startTicker() else { ticker?.cancel(); tracker?.onPause(); saveQueue() }
        }
    }

    private fun startTracking(item: MediaItem?) {
        tracker = item?.let { ScrobbleTracker(player.duration.takeIf { d -> d > 0 } ?: it.mediaMetadata.durationMs ?: 0L) }
        playCounted = false
        listenedForPlay = 0
        startedAtSec = System.currentTimeMillis() / 1000
        val md = item?.mediaMetadata ?: return
        scope.launch(Dispatchers.IO) {
            app.lastFm.nowPlaying(md.artist?.toString().orEmpty(), md.title?.toString().orEmpty(), md.albumTitle?.toString().orEmpty(), ((md.durationMs ?: 0) / 1000).toInt())
        }
    }

    private fun startTicker() {
        ticker?.cancel()
        ticker = scope.launch {
            var last = player.currentPosition
            while (isActive) {
                delay(1000)
                val item = player.currentMediaItem ?: continue
                val pos = player.currentPosition
                val dur = player.duration
                if (tracker == null || tracker?.eligible == false && dur > 0) tracker = ScrobbleTracker(dur).also { it.onProgress(pos) }
                val delta = pos - last
                last = pos
                if (delta in 1..5000) listenedForPlay += delta
                // conta reproducao com 30 s ouvidos (ou metade, em faixa curta)
                if (!playCounted && dur > 0 && listenedForPlay >= minOf(30_000L, dur / 2)) {
                    playCounted = true
                    val md = item.mediaMetadata
                    launch(Dispatchers.IO) {
                        app.stats.recordPlay(MediaItems.key(item).orEmpty(), item.mediaId, md.title?.toString().orEmpty(), md.artist?.toString().orEmpty())
                    }
                }
                if (tracker?.onProgress(pos) == true) {
                    val md = item.mediaMetadata
                    val ts = startedAtSec
                    launch(Dispatchers.IO) {
                        app.lastFm.scrobble(md.artist?.toString().orEmpty(), md.title?.toString().orEmpty(), md.albumTitle?.toString().orEmpty(), (dur / 1000).toInt(), ts)
                    }
                }
            }
        }
    }

    private fun saveQueue() {
        val ids = (0 until player.mediaItemCount).map { player.getMediaItemAt(it).mediaId }.filter { it.startsWith("local:") }
        val idx = player.currentMediaItemIndex
        val pos = player.currentPosition
        scope.launch(Dispatchers.IO) { app.prefs.saveQueue(ids, idx, pos) }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = session?.player
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        saveQueue()
        scope.cancel()
        session?.run { player.release(); release() }
        session = null
        super.onDestroy()
    }
}
