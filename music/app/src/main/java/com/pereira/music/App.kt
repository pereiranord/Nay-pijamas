package com.pereira.music

import android.app.Application
import android.util.Log
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.pereira.music.data.AppDb
import com.pereira.music.data.LibraryRepository
import com.pereira.music.data.Prefs
import com.pereira.music.data.StatsRepository
import com.pereira.music.download.DownloadQueue
import com.pereira.music.download.YtDl
import com.pereira.music.lastfm.LastFm
import com.pereira.music.lyrics.LyricsRepository
import com.pereira.music.meta.MetaSearch
import com.pereira.music.playback.PlayerConnection
import com.pereira.music.tags.Enricher
import com.pereira.music.ui.components.ArtworkFetcher
import com.pereira.music.ui.components.ArtworkKeyer
import com.pereira.music.update.Updater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Grafo de dependencias na mao: o app e pequeno o bastante para nao valer um
 * framework de DI, e assim cada singleton tem um dono so.
 */
class App : Application(), SingletonImageLoader.Factory {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                chain.proceed(chain.request().newBuilder().header("User-Agent", "PereiraMusic/${BuildConfig.VERSION_NAME}").build())
            }
            .build()
    }

    val db by lazy { AppDb.build(this) }
    val prefs by lazy { Prefs(this) }
    val library by lazy { LibraryRepository(this, scope) }
    val stats by lazy { StatsRepository(db, scope) }
    val lyrics by lazy { LyricsRepository(this, http) }
    val meta by lazy { MetaSearch(http) }
    val enricher by lazy { Enricher(this) }
    val ytdl by lazy { YtDl(this) }
    val downloads by lazy { DownloadQueue(this) }
    val lastFm by lazy { LastFm(this) }
    val updater by lazy { Updater(this) }
    val player by lazy { PlayerConnection(this) }

    override fun onCreate() {
        super.onCreate()
        instance = this
        // Python + yt-dlp levam ~1 s pra extrair na primeira vez: fora da main
        scope.launch(Dispatchers.IO) {
            runCatching { ytdl.init() }.onFailure { Log.e(TAG, "yt-dlp nao inicializou", it) }
        }
        scope.launch { lastFm.flushPending() }
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                add(ArtworkKeyer())
                add(ArtworkFetcher.Factory(this@App))
                add(OkHttpNetworkFetcherFactory(callFactory = { http }))
            }
            .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.2).build() }
            .crossfade(180)
            .build()

    companion object {
        const val TAG = "PereiraMusic"
        lateinit var instance: App
            private set
    }
}
