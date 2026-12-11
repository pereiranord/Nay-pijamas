package com.pereira.music.core

/**
 * Letra em memoria. [synced] falso quando veio texto puro: a tela mostra
 * rolavel, sem destaque, em vez de fingir sincronia.
 */
data class Lyrics(
    val lines: List<LyricLine>,
    val synced: Boolean,
    val source: String = "",
) {
    val hasWordTiming: Boolean get() = lines.any { it.words.isNotEmpty() }

    /** Indice da linha ativa em [positionMs], ou -1 antes da primeira. */
    fun activeIndex(positionMs: Long): Int {
        if (!synced || lines.isEmpty()) return -1
        var lo = 0
        var hi = lines.size - 1
        var ans = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (lines[mid].timeMs <= positionMs) {
                ans = mid; lo = mid + 1
            } else hi = mid - 1
        }
        return ans
    }

    fun toLrc(): String = buildString {
        for (line in lines) {
            if (synced) append('[').append(Lrc.formatTime(line.timeMs)).append(']')
            if (line.words.isNotEmpty()) {
                for (w in line.words) {
                    append('<').append(Lrc.formatTime(w.startMs)).append('>').append(w.text)
                }
                val end = line.words.last().endMs
                if (end > 0) append('<').append(Lrc.formatTime(end)).append('>')
            } else append(line.text)
            append('\n')
        }
    }

    fun plainText(): String = lines.joinToString("\n") { it.text }
}

data class LyricLine(
    val timeMs: Long,
    val text: String,
    val words: List<LyricWord> = emptyList(),
    /** Fim da linha (inicio da proxima, ou ultimo timestamp de palavra). */
    val endMs: Long = -1,
)

data class LyricWord(val startMs: Long, val endMs: Long, val text: String)

object Lrc {
    private val lineTime = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")
    private val wordTime = Regex("""<(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?>""")
    private val metaTag = Regex("""^\[([a-zA-Z#]+):(.*)]\s*$""")

    fun looksSynced(text: String): Boolean = text.lineSequence().any { lineTime.containsMatchIn(it) }

    /**
     * Le LRC simples, multiplos timestamps por linha e LRC estendido
     * (palavra por palavra com `<mm:ss.xx>`). Texto sem timestamp vira letra
     * nao sincronizada.
     */
    fun parse(text: String, source: String = ""): Lyrics {
        if (!looksSynced(text)) {
            val lines = text.replace("\r", "").lines()
                .dropWhile { it.isBlank() }.dropLastWhile { it.isBlank() }
                .map { LyricLine(0, it.trim()) }
            return Lyrics(lines, synced = false, source = source)
        }
        var offset = 0L
        val raw = ArrayList<Pair<Long, String>>()
        for (rawLine in text.replace("\r", "").lines()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            val meta = metaTag.find(line)
            if (meta != null && !lineTime.matches(line.substring(0, line.indexOf(']') + 1))) {
                if (meta.groupValues[1].equals("offset", ignoreCase = true)) {
                    offset = meta.groupValues[2].trim().toLongOrNull() ?: 0L
                }
                continue
            }
            // timestamps so contam no comeco: "[colchete]" no meio do verso e texto
            val times = ArrayList<Long>()
            var rest = line
            while (true) {
                val m = lineTime.find(rest) ?: break
                if (m.range.first != 0) break
                times += toMs(m)
                rest = rest.substring(m.range.last + 1)
            }
            if (times.isEmpty()) continue
            for (t in times) raw += t to rest
        }
        // o offset do LRC e "adiantar a letra": positivo mostra antes
        val sorted = raw.sortedBy { it.first }
        val out = ArrayList<LyricLine>(sorted.size)
        for ((i, pair) in sorted.withIndex()) {
            val start = (pair.first - offset).coerceAtLeast(0)
            val nextStart = sorted.getOrNull(i + 1)?.let { (it.first - offset).coerceAtLeast(0) } ?: -1L
            out += parseLine(start, pair.second, nextStart, offset)
        }
        return Lyrics(out, synced = true, source = source)
    }

    private fun parseLine(start: Long, body: String, nextStart: Long, offset: Long): LyricLine {
        val marks = wordTime.findAll(body).toList()
        if (marks.isEmpty()) {
            return LyricLine(start, body.trim(), endMs = nextStart)
        }
        val words = ArrayList<LyricWord>()
        val prefix = body.substring(0, marks.first().range.first)
        for ((i, m) in marks.withIndex()) {
            val textEnd = marks.getOrNull(i + 1)?.range?.first ?: body.length
            var wordText = body.substring(m.range.last + 1, textEnd)
            if (i == 0) wordText = prefix + wordText
            val wStart = (toMs(m) - offset).coerceAtLeast(0)
            val wEnd = marks.getOrNull(i + 1)?.let { (toMs(it) - offset).coerceAtLeast(0) }
                ?: if (nextStart > 0) nextStart else wStart + 1000
            if (wordText.isEmpty()) continue
            words += LyricWord(wStart, wEnd, wordText)
        }
        val text = words.joinToString("") { it.text }.trim()
        val lineEnd = words.lastOrNull()?.endMs ?: nextStart
        return LyricLine(start, text, words, lineEnd)
    }

    private fun toMs(m: MatchResult): Long {
        val min = m.groupValues[1].toLong()
        val sec = m.groupValues[2].toLong()
        val frac = m.groupValues[3]
        val ms = when (frac.length) {
            0 -> 0L
            1 -> frac.toLong() * 100
            2 -> frac.toLong() * 10
            else -> frac.take(3).toLong()
        }
        return min * 60_000 + sec * 1000 + ms
    }

    fun formatTime(ms: Long): String {
        val m = ms / 60_000
        val s = (ms / 1000) % 60
        val cs = (ms % 1000) / 10
        return "%02d:%02d.%02d".format(m, s, cs)
    }
}

/**
 * Provedores chineses (NetEase, Kugou) colocam creditos como linhas
 * sincronizadas no comeco ("作词 : ...", "Written by: ..."). Na tela isso
 * vira a "primeira linha da letra" por 50 segundos.
 */
object LyricsCleaner {
    private val credit = Regex(
        """^\s*(作词|作曲|编曲|制作人|混音|母带|和声|吉他|贝斯|鼓|录音|监制|出品|发行|词|曲|written by|composed by|lyrics by|lyricist|composer|arranged by|produced by|producer)\s*[:：]""",
        RegexOption.IGNORE_CASE,
    )

    fun clean(l: Lyrics, title: String = ""): Lyrics {
        val head = l.lines.takeWhile { line ->
            credit.containsMatchIn(line.text) ||
                line.text.isBlank() ||
                (title.isNotBlank() && line.timeMs < 1_000 && TextNorm.basic(line.text).contains(TextNorm.basic(title)) && line.text.contains(" - "))
        }
        val rest = l.lines.drop(head.size).filterNot { credit.containsMatchIn(it.text) }
        return l.copy(lines = rest)
    }
}
