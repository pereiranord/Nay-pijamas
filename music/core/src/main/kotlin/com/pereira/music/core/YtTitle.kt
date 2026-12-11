package com.pereira.music.core

/**
 * "Artista - Titulo (Official Video)" -> artista e titulo limpos.
 * Canal "Artista - Topic" e o auto-gerado do YouTube Music: o titulo ja e so
 * o nome da faixa e o artista e o canal.
 */
object YtTitle {
    data class Parsed(val artist: String, val title: String)

    private val noise = Regex(
        """\s*[(\[](?:[^)\]]*?)(official|oficial|video|clipe|clip|audio|áudio|lyric|lyrics|letra|visualizer|hd|hq|4k|mv|m/v|legendado|tradu[cç][aã]o)(?:[^)\]]*?)[)\]]""",
        RegexOption.IGNORE_CASE,
    )
    private val trailingNoise = Regex(
        """\s*[-|/]\s*(official|oficial)\s+(music\s+)?(video|clipe|audio).*$""",
        RegexOption.IGNORE_CASE,
    )
    private val separators = listOf(" - ", " – ", " — ", " | ", " ~ ")

    fun parse(title: String, channel: String): Parsed {
        val ch = channel.trim()
        var t = clean(title)
        if (ch.endsWith(" - Topic")) return Parsed(ch.removeSuffix(" - Topic").trim(), t)
        for (sep in separators) {
            val i = t.indexOf(sep)
            if (i > 0) {
                val artist = t.substring(0, i).trim()
                t = t.substring(i + sep.length).trim()
                return Parsed(artist, t.trim('"', '\'', ' '))
            }
        }
        val artist = ch.removeSuffix("VEVO").removeSuffix("Vevo").removeSuffix(" Oficial").removeSuffix(" Official").trim()
        return Parsed(artist, t.trim('"', '\'', ' '))
    }

    fun clean(title: String): String {
        var t = noise.replace(title, "")
        t = trailingNoise.replace(t, "")
        return t.replace(Regex("\\s{2,}"), " ").trim()
    }
}
