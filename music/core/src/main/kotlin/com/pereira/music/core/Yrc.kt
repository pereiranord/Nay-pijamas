package com.pereira.music.core

/**
 * YRC do NetEase: letra palavra por palavra.
 * `[inicioLinha,duracao](inicioPalavra,duracao,0)palavra(...)palavra`
 * Linhas JSON (`{"t":...}`) sao creditos e sao ignoradas.
 */
object Yrc {
    private val lineHead = Regex("""^\[(\d+),(\d+)]""")
    private val word = Regex("""\((\d+),(\d+),\d+\)""")

    fun parse(text: String, source: String = "NetEase"): Lyrics? {
        val lines = ArrayList<LyricLine>()
        for (raw in text.replace("\r", "").lines()) {
            val head = lineHead.find(raw) ?: continue
            val start = head.groupValues[1].toLong()
            val dur = head.groupValues[2].toLong()
            val body = raw.substring(head.range.last + 1)
            val marks = word.findAll(body).toList()
            val words = marks.mapIndexedNotNull { i, m ->
                val textEnd = marks.getOrNull(i + 1)?.range?.first ?: body.length
                val t = body.substring(m.range.last + 1, textEnd)
                if (t.isEmpty()) null
                else {
                    val ws = m.groupValues[1].toLong()
                    LyricWord(ws, ws + m.groupValues[2].toLong(), t)
                }
            }
            val txt = words.joinToString("") { it.text }.trim()
            if (txt.isEmpty()) continue
            lines += LyricLine(start, txt, words, start + dur)
        }
        if (lines.isEmpty()) return null
        return Lyrics(lines.sortedBy { it.timeMs }, synced = true, source = source)
    }
}
