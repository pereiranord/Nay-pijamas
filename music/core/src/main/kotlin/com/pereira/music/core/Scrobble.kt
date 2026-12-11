package com.pereira.music.core

import java.security.MessageDigest

/**
 * Regra oficial do Last.fm: faixa com mais de 30 s conta quando tocou metade
 * ou 4 minutos, o que vier antes. Conta tempo *ouvido*, nao posicao: pular
 * para o fim nao gera scrobble, pausar nao zera.
 */
class ScrobbleTracker(private val durationMs: Long) {
    private var listenedMs = 0L
    private var lastPos = -1L
    var fired = false
        private set

    val eligible: Boolean get() = durationMs > 30_000

    val thresholdMs: Long get() = minOf(durationMs / 2, 240_000L)

    /**
     * Chamar periodicamente com a posicao atual enquanto toca.
     * Retorna true uma unica vez, no momento de enviar o scrobble.
     */
    fun onProgress(positionMs: Long): Boolean {
        if (lastPos >= 0) {
            val delta = positionMs - lastPos
            // salto (seek) nao conta como tempo ouvido; tolera atraso de tick
            if (delta in 1..5_000) listenedMs += delta
        }
        lastPos = positionMs
        if (!fired && eligible && listenedMs >= thresholdMs) {
            fired = true
            return true
        }
        return false
    }

    /** Pausa: a proxima posicao nao deve somar o intervalo parado. */
    fun onPause() { lastPos = -1 }

    val listened: Long get() = listenedMs
}

object LastFmSign {
    /** api_sig: parametros ordenados por chave, concatenados, + secret, md5. */
    fun sign(params: Map<String, String>, secret: String): String {
        val base = params.filterKeys { it != "format" && it != "callback" }
            .toSortedMap()
            .entries.joinToString("") { it.key + it.value } + secret
        val md = MessageDigest.getInstance("MD5").digest(base.toByteArray(Charsets.UTF_8))
        return md.joinToString("") { "%02x".format(it) }
    }
}
