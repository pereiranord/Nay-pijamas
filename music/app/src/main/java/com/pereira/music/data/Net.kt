package com.pereira.music.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

/** Erro que vale re-tentar mais tarde (rede, 5xx, 429). */
class TransientNetException(msg: String, cause: Throwable? = null) : IOException(msg, cause)

/** Erro que nao adianta re-tentar (4xx, resposta invalida). */
class PermanentNetException(val code: Int, msg: String) : IOException(msg)

suspend fun OkHttpClient.getText(url: String, headers: Map<String, String> = emptyMap()): String? = withContext(Dispatchers.IO) {
    val req = Request.Builder().url(url).apply { headers.forEach { (k, v) -> header(k, v) } }.build()
    try {
        newCall(req).execute().use { r ->
            when {
                r.isSuccessful -> r.body?.string()
                r.code == 404 -> null
                r.code == 429 || r.code >= 500 -> throw TransientNetException("HTTP ${r.code} em ${req.url.host}")
                else -> throw PermanentNetException(r.code, "HTTP ${r.code} em ${req.url.host}")
            }
        }
    } catch (e: IOException) {
        if (e is TransientNetException || e is PermanentNetException) throw e
        throw TransientNetException("sem conexao com ${req.url.host}", e)
    }
}

suspend fun OkHttpClient.getBytes(url: String): ByteArray? = withContext(Dispatchers.IO) {
    try {
        newCall(Request.Builder().url(url).build()).execute().use { r -> if (r.isSuccessful) r.body?.bytes() else null }
    } catch (e: IOException) {
        throw TransientNetException("falha ao baixar ${url.take(60)}", e)
    }
}

fun enc(s: String): String = java.net.URLEncoder.encode(s, "UTF-8")
