package com.pereira.music.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pereira.music.core.AudioFormat
import com.pereira.music.core.AudioQuality
import com.pereira.music.core.DownloadOptions
import com.pereira.music.core.VideoQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.store by preferencesDataStore("settings")

data class Settings(
    val download: DownloadOptions = DownloadOptions(),
    /** Perguntar formato/qualidade a cada download. Padrao: nao perguntar. */
    val askEachDownload: Boolean = false,
    val downloadDir: String = "",
    val searchMusicOnly: Boolean = true,
    val blurEnabled: Boolean = true,
    val blurStrength: Float = 1f,
    val cornerSmoothing: Float = 0.6f,
    val dynamicColor: Boolean = true,
    val karaoke: Boolean = true,
    val lyricsOnline: Boolean = true,
    val lyricsWifiOnly: Boolean = false,
    val lastFmApiKey: String = "",
    val lastFmSecret: String = "",
    val lastFmSession: String = "",
    val lastFmUser: String = "",
    val scrobbleEnabled: Boolean = true,
    val autoUpdateCheck: Boolean = true,
    val autoUpdateYtDlp: Boolean = true,
    val ytDlpLastUpdate: Long = 0,
    val lastQueue: String = "",
    val lastIndex: Int = 0,
    val lastPosition: Long = 0,
) {
    val lastFmConnected: Boolean get() = lastFmSession.isNotBlank()
}

class Prefs(private val context: Context) {
    private object K {
        val format = stringPreferencesKey("dl_format")
        val quality = stringPreferencesKey("dl_quality")
        val withVideo = booleanPreferencesKey("dl_video")
        val videoQuality = stringPreferencesKey("dl_video_quality")
        val embedLyrics = booleanPreferencesKey("dl_embed_lyrics")
        val saveLrc = booleanPreferencesKey("dl_save_lrc")
        val enrich = booleanPreferencesKey("dl_enrich")
        val ask = booleanPreferencesKey("dl_ask")
        val dir = stringPreferencesKey("dl_dir")
        val musicOnly = booleanPreferencesKey("search_music_only")
        val blur = booleanPreferencesKey("blur")
        val blurStrength = floatPreferencesKey("blur_strength")
        val corner = floatPreferencesKey("corner")
        val dynamic = booleanPreferencesKey("dynamic_color")
        val karaoke = booleanPreferencesKey("karaoke")
        val lyricsOnline = booleanPreferencesKey("lyrics_online")
        val lyricsWifi = booleanPreferencesKey("lyrics_wifi")
        val lfKey = stringPreferencesKey("lf_key")
        val lfSecret = stringPreferencesKey("lf_secret")
        val lfSession = stringPreferencesKey("lf_session")
        val lfUser = stringPreferencesKey("lf_user")
        val scrobble = booleanPreferencesKey("scrobble")
        val autoUpdate = booleanPreferencesKey("auto_update")
        val autoYtDlp = booleanPreferencesKey("auto_ytdlp")
        val ytDlpLast = longPreferencesKey("ytdlp_last")
        val queue = stringPreferencesKey("last_queue")
        val index = longPreferencesKey("last_index")
        val position = longPreferencesKey("last_position")
    }

    val settings: Flow<Settings> = context.store.data.map { p -> read(p) }

    suspend fun current(): Settings = settings.first()

    private fun read(p: Preferences): Settings {
        val d = DownloadOptions()
        return Settings(
            download = DownloadOptions(
                format = p[K.format]?.let { runCatching { AudioFormat.valueOf(it) }.getOrNull() } ?: d.format,
                quality = p[K.quality]?.let { runCatching { AudioQuality.valueOf(it) }.getOrNull() } ?: d.quality,
                withVideo = p[K.withVideo] ?: d.withVideo,
                videoQuality = p[K.videoQuality]?.let { runCatching { VideoQuality.valueOf(it) }.getOrNull() } ?: d.videoQuality,
                embedLyrics = p[K.embedLyrics] ?: d.embedLyrics,
                saveLrcFile = p[K.saveLrc] ?: d.saveLrcFile,
                enrichMetadata = p[K.enrich] ?: d.enrichMetadata,
            ),
            askEachDownload = p[K.ask] ?: false,
            downloadDir = p[K.dir] ?: "",
            searchMusicOnly = p[K.musicOnly] ?: true,
            blurEnabled = p[K.blur] ?: true,
            blurStrength = p[K.blurStrength] ?: 1f,
            cornerSmoothing = p[K.corner] ?: 0.6f,
            dynamicColor = p[K.dynamic] ?: true,
            karaoke = p[K.karaoke] ?: true,
            lyricsOnline = p[K.lyricsOnline] ?: true,
            lyricsWifiOnly = p[K.lyricsWifi] ?: false,
            lastFmApiKey = p[K.lfKey] ?: "",
            lastFmSecret = p[K.lfSecret] ?: "",
            lastFmSession = p[K.lfSession] ?: "",
            lastFmUser = p[K.lfUser] ?: "",
            scrobbleEnabled = p[K.scrobble] ?: true,
            autoUpdateCheck = p[K.autoUpdate] ?: true,
            autoUpdateYtDlp = p[K.autoYtDlp] ?: true,
            ytDlpLastUpdate = p[K.ytDlpLast] ?: 0,
            lastQueue = p[K.queue] ?: "",
            lastIndex = (p[K.index] ?: 0L).toInt(),
            lastPosition = p[K.position] ?: 0L,
        )
    }

    suspend fun setDownload(o: DownloadOptions) = context.store.edit {
        it[K.format] = o.format.name; it[K.quality] = o.quality.name
        it[K.withVideo] = o.withVideo; it[K.videoQuality] = o.videoQuality.name
        it[K.embedLyrics] = o.embedLyrics; it[K.saveLrc] = o.saveLrcFile; it[K.enrich] = o.enrichMetadata
    }

    suspend fun setAskEachDownload(v: Boolean) = context.store.edit { it[K.ask] = v }
    suspend fun setSearchMusicOnly(v: Boolean) = context.store.edit { it[K.musicOnly] = v }
    suspend fun setBlur(v: Boolean) = context.store.edit { it[K.blur] = v }
    suspend fun setBlurStrength(v: Float) = context.store.edit { it[K.blurStrength] = v }
    suspend fun setCorner(v: Float) = context.store.edit { it[K.corner] = v }
    suspend fun setDynamicColor(v: Boolean) = context.store.edit { it[K.dynamic] = v }
    suspend fun setKaraoke(v: Boolean) = context.store.edit { it[K.karaoke] = v }
    suspend fun setLyricsOnline(v: Boolean) = context.store.edit { it[K.lyricsOnline] = v }
    suspend fun setLyricsWifiOnly(v: Boolean) = context.store.edit { it[K.lyricsWifi] = v }
    suspend fun setScrobble(v: Boolean) = context.store.edit { it[K.scrobble] = v }
    suspend fun setAutoUpdate(v: Boolean) = context.store.edit { it[K.autoUpdate] = v }
    suspend fun setAutoYtDlp(v: Boolean) = context.store.edit { it[K.autoYtDlp] = v }
    suspend fun setYtDlpUpdated(t: Long) = context.store.edit { it[K.ytDlpLast] = t }

    suspend fun setLastFmApp(key: String, secret: String) = context.store.edit { it[K.lfKey] = key.trim(); it[K.lfSecret] = secret.trim() }
    suspend fun setLastFmSession(session: String, user: String) = context.store.edit { it[K.lfSession] = session; it[K.lfUser] = user }

    suspend fun saveQueue(ids: List<String>, index: Int, position: Long) = context.store.edit {
        it[K.queue] = ids.joinToString("\n"); it[K.index] = index.toLong(); it[K.position] = position
    }
}
