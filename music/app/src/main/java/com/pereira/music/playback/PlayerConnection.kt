package com.pereira.music.playback

import android.content.ComponentName
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.pereira.music.App
import com.pereira.music.data.OnlineTrack
import com.pereira.music.data.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PlayerState(
    val current: MediaItem? = null,
    val isPlaying: Boolean = false,
    val buffering: Boolean = false,
    val durationMs: Long = 0,
    val queue: List<MediaItem> = emptyList(),
    val index: Int = -1,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val loadingOnline: String? = null,
    val error: String? = null,
)

/** Lado da tela: um MediaController falando com o PlaybackService. */
class PlayerConnection(private val app: App) {
    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state

    private var controller: MediaController? = null
    private var connecting = false
    private var restored = false

    val position: Long get() = controller?.currentPosition ?: 0L
    val bufferedPosition: Long get() = controller?.bufferedPosition ?: 0L

    fun connect() {
        if (controller != null || connecting) return
        connecting = true
        app.scope.launch(Dispatchers.Main) {
            try {
                val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
                val c = MediaController.Builder(app, token).buildAsync().await()
                controller = c
                c.addListener(listener)
                sync()
                restoreQueue(c)
            } catch (e: Exception) {
                Log.e(App.TAG, "nao conectou ao player", e)
            } finally {
                connecting = false
            }
        }
    }

    private suspend fun restoreQueue(c: MediaController) {
        if (restored || c.mediaItemCount > 0) return
        restored = true
        val s = app.prefs.current()
        if (s.lastQueue.isBlank()) return
        // a biblioteca pode ainda estar carregando; espera ela, sem travar a tela
        val lib = app.library
        var tries = 0
        while (!lib.loaded.value && tries++ < 50) kotlinx.coroutines.delay(100)
        val byId = lib.tracks.value.associateBy { it.mediaId }
        val items = s.lastQueue.split("\n").mapNotNull { byId[it] }.map { MediaItems.from(it) }
        if (items.isEmpty()) return
        val idx = s.lastIndex.coerceIn(0, items.size - 1)
        c.setMediaItems(items, idx, s.lastPosition)
        c.prepare()
    }

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = sync()
        override fun onPlayerError(error: PlaybackException) {
            _state.update { it.copy(error = "Nao deu pra tocar: ${error.errorCodeName}") }
            // faixa com problema nao pode travar a fila inteira
            controller?.let { c -> if (c.hasNextMediaItem()) { c.seekToNextMediaItem(); c.prepare(); c.play() } }
        }
    }

    private fun sync() {
        val c = controller ?: return
        val queue = (0 until c.mediaItemCount).map { c.getMediaItemAt(it) }
        _state.update {
            it.copy(
                current = c.currentMediaItem,
                isPlaying = c.isPlaying,
                buffering = c.playbackState == Player.STATE_BUFFERING,
                durationMs = c.duration.takeIf { d -> d > 0 } ?: (c.currentMediaItem?.mediaMetadata?.durationMs ?: 0),
                queue = queue,
                index = c.currentMediaItemIndex,
                shuffle = c.shuffleModeEnabled,
                repeatMode = c.repeatMode,
            )
        }
    }

    fun clearError() = _state.update { it.copy(error = null) }

    fun play(tracks: List<Track>, start: Int = 0, shuffle: Boolean = false) {
        val c = controller ?: return connect()
        if (tracks.isEmpty()) return
        c.shuffleModeEnabled = shuffle
        val startIndex = if (shuffle) (tracks.indices).random() else start.coerceIn(0, tracks.size - 1)
        c.setMediaItems(tracks.map { MediaItems.from(it) }, startIndex, 0)
        c.prepare()
        c.play()
    }

    fun playNext(track: Track) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) return play(listOf(track))
        c.addMediaItem(c.currentMediaItemIndex + 1, MediaItems.from(track))
    }

    fun enqueue(tracks: List<Track>) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) return play(tracks)
        c.addMediaItems(tracks.map { MediaItems.from(it) })
    }

    /** Tocar do YouTube sem baixar: resolve a URL pelo yt-dlp (3-6 s). */
    fun playOnline(t: OnlineTrack, queueNext: Boolean = false) {
        _state.update { it.copy(loadingOnline = t.title, error = null) }
        app.scope.launch {
            try {
                val url = app.ytdl.streamUrl(t.videoId)
                withContext(Dispatchers.Main) {
                    val c = controller ?: return@withContext
                    val item = MediaItems.from(t, url)
                    if (queueNext && c.mediaItemCount > 0) c.addMediaItem(c.currentMediaItemIndex + 1, item)
                    else { c.setMediaItem(item); c.prepare(); c.play() }
                }
            } catch (e: Exception) {
                Log.w(App.TAG, "stream falhou", e)
                _state.update { it.copy(error = "Nao consegui tocar do YouTube: ${e.message?.take(120)}") }
            } finally {
                _state.update { it.copy(loadingOnline = null) }
            }
        }
    }

    fun toggle() { controller?.let { if (it.isPlaying) it.pause() else { if (it.playbackState == Player.STATE_IDLE) it.prepare(); it.play() } } }
    fun next() { controller?.seekToNext() }
    fun previous() { controller?.seekToPrevious() }
    fun seekTo(ms: Long) { controller?.seekTo(ms) }
    fun skipTo(index: Int) { controller?.let { it.seekTo(index, 0); it.play() } }
    fun removeAt(index: Int) { controller?.removeMediaItem(index) }
    fun move(from: Int, to: Int) { controller?.moveMediaItem(from, to) }
    fun setShuffle(on: Boolean) { controller?.shuffleModeEnabled = on }
    fun cycleRepeat() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }
    fun pause() { controller?.pause() }
}
