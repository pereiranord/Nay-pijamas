package com.pereira.music.core

import java.text.Normalizer

/**
 * Normalizacao unica de titulo e artista. Toda comparacao do app passa por
 * aqui: duas normalizacoes diferentes = casa numa tela e falha na outra.
 */
object TextNorm {
    private val diacritics = Regex("\\p{Mn}+")
    private val featRegex = Regex("""\s*[(\[]?\s*(feat\.?|ft\.?|featuring|part\.?|com)\s+[^)\]]*[)\]]?""", RegexOption.IGNORE_CASE)
    private val noiseParen = Regex(
        """\s*[(\[][^)\]]*(remaster|remastered|official|video|clipe|audio|lyric|letra|hd|4k|visualizer|explicit)[^)\]]*[)\]]""",
        RegexOption.IGNORE_CASE,
    )
    private val liveRegex = Regex("""\b(ao vivo|live|en vivo|acustico|acoustic|unplugged)\b""", RegexOption.IGNORE_CASE)
    private val nonWord = Regex("[^\\p{L}\\p{N}]+")

    fun stripAccents(s: String): String =
        diacritics.replace(Normalizer.normalize(s, Normalizer.Form.NFD), "")

    fun title(s: String): String {
        var t = noiseParen.replace(s, "")
        t = featRegex.replace(t, "")
        t = t.replace(Regex("""\s+-\s+(\d{4}\s+)?remaster.*$""", RegexOption.IGNORE_CASE), "")
        return basic(t)
    }

    fun artist(s: String): String {
        val first = s.split(Regex("""\s*(,|&|;| e | x | feat\.?| ft\.?| featuring )\s*""", RegexOption.IGNORE_CASE))
            .firstOrNull() ?: s
        return basic(first.removeSuffix(" - Topic"))
    }

    fun basic(s: String): String =
        nonWord.replace(stripAccents(s).lowercase(), " ").trim().replace(Regex("\\s+"), " ")

    fun isLive(s: String): Boolean = liveRegex.containsMatchIn(stripAccents(s))

    /** Chave estavel para estatistica e cache: artista principal + titulo. */
    fun trackKey(artist: String, title: String): String = artist(artist) + "|" + title(title)

    /** Similaridade 0..1 por bigramas de caractere (Dice). Robusta a ordem e erro pequeno. */
    fun similarity(a: String, b: String): Double {
        val x = basic(a).replace(" ", "")
        val y = basic(b).replace(" ", "")
        if (x == y) return 1.0
        if (x.length < 2 || y.length < 2) return 0.0
        val bx = HashMap<String, Int>()
        for (i in 0 until x.length - 1) bx.merge(x.substring(i, i + 2), 1, Int::plus)
        var inter = 0
        for (i in 0 until y.length - 1) {
            val k = y.substring(i, i + 2)
            val c = bx[k] ?: 0
            if (c > 0) { inter++; bx[k] = c - 1 }
        }
        return 2.0 * inter / ((x.length - 1) + (y.length - 1))
    }
}
