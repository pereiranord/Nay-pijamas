package com.pereira.music.lyrics

import android.content.Context
import android.util.Log
import com.pereira.music.App
import com.pereira.music.core.Lrc
import com.pereira.music.core.Lyrics
import com.pereira.music.core.TextNorm
import com.pereira.music.data.PermanentNetException
import com.pereira.music.data.TransientNetException
import com.pereira.music.tags.TagIO
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.File
import java.security.MessageDigest

/**
 * Ordem: tag embutida > .lrc ao lado do arquivo > cache > internet.
 * Na internet, um provedor falhar (fora do ar, sem resultado) passa pro
 * proximo. Letra sincronizada de qualquer provedor ganha de texto puro do
 * primeiro.
 */
class LyricsRepository(private val context: Context, http: OkHttpClient) {
    val providers: List<LyricsProvider> = listOf(LrcLibProvider(http), NetEaseProvider(http), KugouProvider(http))

    private val cacheDir = File(context.filesDir, "lyrics").apply { mkdirs() }
    private val memory = object : LinkedHashMap<String, Lyrics>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Lyrics>?) = size > 64
    }

    suspend fun get(path: String?, q: LyricsQuery, online: Boolean): Lyrics? = withContext(Dispatchers.IO) {
        val key = TextNorm.trackKey(q.artist, q.title)
        synchronized(memory) { memory[key] }?.let { return@withContext it }
        val local = path?.let { local(File(it)) }
        val found = local ?: cached(key) ?: if (online && !recentlyMissed(key)) fetch(q)?.also { save(key, it) } else null
        if (found == null && online) markMissed(key)
        found?.also { synchronized(memory) { memory[key] = it } }
    }

    fun local(file: File): Lyrics? {
        runCatching { TagIO.readLyrics(file) }.getOrNull()?.takeIf { it.isNotBlank() }?.let { return Lrc.parse(it, "arquivo") }
        val side = File(file.parentFile, file.nameWithoutExtension + ".lrc")
        if (side.exists()) return Lrc.parse(side.readText(), "arquivo .lrc")
        return null
    }

    /** Busca em todos os provedores, para o editor escolher. */
    suspend fun searchAll(q: LyricsQuery): List<Lyrics> = withContext(Dispatchers.IO) {
        providers.mapNotNull { p -> runCatching { p.find(q) }.onFailure { log(p, it) }.getOrNull() }
    }

    suspend fun fetch(q: LyricsQuery): Lyrics? {
        var plain: Lyrics? = null
        for (p in providers) {
            val l = runCatching { p.find(q) }.onFailure { log(p, it) }.getOrNull() ?: continue
            if (l.synced) return l
            if (plain == null) plain = l
        }
        return plain
    }

    private fun log(p: LyricsProvider, t: Throwable) {
        when (t) {
            is TransientNetException -> Log.i(App.TAG, "${p.name}: ${t.message}")
            is PermanentNetException -> Log.w(App.TAG, "${p.name}: ${t.message}")
            else -> Log.w(App.TAG, "${p.name} falhou", t)
        }
    }

    private fun file(key: String, ext: String) = File(cacheDir, sha1(key) + ext)

    private fun cached(key: String): Lyrics? = file(key, ".lrc").takeIf { it.exists() }?.let { Lrc.parse(it.readText(), "cache") }

    fun save(key: String, l: Lyrics) {
        file(key, ".lrc").writeText(l.toLrc())
        file(key, ".miss").delete()
        synchronized(memory) { memory[key] = l }
    }

    fun forget(key: String) {
        file(key, ".lrc").delete(); file(key, ".miss").delete()
        synchronized(memory) { memory.remove(key) }
    }

    // nao procurar a mesma faixa sem letra a cada vez que ela toca
    private fun recentlyMissed(key: String): Boolean {
        val f = file(key, ".miss")
        return f.exists() && System.currentTimeMillis() - f.lastModified() < 3 * 24 * 3600_000L
    }

    private fun markMissed(key: String) = runCatching { file(key, ".miss").writeText("") }

    private fun sha1(s: String) = MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
}
