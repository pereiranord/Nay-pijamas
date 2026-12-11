package com.pereira.music.playback

import android.net.Uri
import android.os.Bundle
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.pereira.music.data.OnlineTrack
import com.pereira.music.data.Track

object MediaItems {
    const val EXTRA_PATH = "path"
    const val EXTRA_KEY = "key"
    const val EXTRA_DURATION = "duration"
    const val EXTRA_ALBUM_ID = "albumId"
    const val EXTRA_THUMB = "thumb"

    fun albumArtUri(albumId: Long): Uri = "content://media/external/audio/albumart/$albumId".toUri()

    fun from(t: Track): MediaItem = MediaItem.Builder()
        .setMediaId(t.mediaId)
        .setUri(t.uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(t.title).setArtist(t.artist).setAlbumTitle(t.album).setAlbumArtist(t.albumArtist)
                .setArtworkUri(albumArtUri(t.albumId))
                .setDurationMs(t.durationMs)
                .setIsPlayable(true).setIsBrowsable(false)
                .setExtras(Bundle().apply {
                    putString(EXTRA_PATH, t.path); putString(EXTRA_KEY, t.key)
                    putLong(EXTRA_DURATION, t.durationMs); putLong(EXTRA_ALBUM_ID, t.albumId)
                })
                .build(),
        )
        .build()

    fun from(t: OnlineTrack, streamUrl: String): MediaItem = MediaItem.Builder()
        .setMediaId(t.mediaId)
        .setUri(streamUrl)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(t.title).setArtist(t.artist)
                .setArtworkUri(t.thumbnail.toUri())
                .setDurationMs(t.durationMs)
                .setIsPlayable(true).setIsBrowsable(false)
                .setExtras(Bundle().apply {
                    putString(EXTRA_KEY, com.pereira.music.core.TextNorm.trackKey(t.artist, t.title))
                    putLong(EXTRA_DURATION, t.durationMs); putString(EXTRA_THUMB, t.thumbnail)
                })
                .build(),
        )
        .build()

    fun path(item: MediaItem?): String? = item?.mediaMetadata?.extras?.getString(EXTRA_PATH)
    fun key(item: MediaItem?): String? = item?.mediaMetadata?.extras?.getString(EXTRA_KEY)
    fun isOnline(item: MediaItem?): Boolean = item?.mediaId?.startsWith("yt:") == true
    fun localId(item: MediaItem?): Long? = item?.mediaId?.takeIf { it.startsWith("local:") }?.removePrefix("local:")?.toLongOrNull()
}
