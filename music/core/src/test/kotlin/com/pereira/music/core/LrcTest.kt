package com.pereira.music.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcTest {
    @Test fun parsesBasicAndSortsMultiTimestamps() {
        val l = Lrc.parse("[ar:Eagles]\n[00:20.00][00:05.50]Refrao\n[00:10.1]Verso")
        assertTrue(l.synced)
        assertEquals(listOf(5500L, 10100L, 20000L), l.lines.map { it.timeMs })
        assertEquals("Refrao", l.lines[0].text)
    }

    @Test fun bracketInsideVerseIsText() {
        val l = Lrc.parse("[00:01.00]Eu disse [baixinho] que sim")
        assertEquals("Eu disse [baixinho] que sim", l.lines.single().text)
    }

    @Test fun offsetReachesLinesAndWords() {
        val l = Lrc.parse("[offset:500]\n[00:02.00]<00:02.00>Oi <00:02.50>tudo<00:03.00>")
        val line = l.lines.single()
        assertEquals(1500L, line.timeMs)
        assertEquals(listOf(1500L, 2000L), line.words.map { it.startMs })
        assertEquals(2500L, line.words.last().endMs)
    }

    @Test fun wordTimingTextAndEnds() {
        val l = Lrc.parse("[00:01.00]<00:01.00>They <00:01.40>fall <00:01.90>together\n[00:04.00]Next")
        val w = l.lines[0].words
        assertEquals("They fall together", l.lines[0].text)
        assertEquals(1400L, w[0].endMs)
        assertEquals(4000L, w[2].endMs) // ultima palavra vai ate a proxima linha
        assertTrue(l.hasWordTiming)
    }

    @Test fun activeIndexBinarySearch() {
        val l = Lrc.parse("[00:01.00]a\n[00:02.00]b\n[00:03.00]c")
        assertEquals(-1, l.activeIndex(500))
        assertEquals(0, l.activeIndex(1000))
        assertEquals(1, l.activeIndex(2999))
        assertEquals(2, l.activeIndex(99999))
    }

    @Test fun plainTextIsUnsynced() {
        val l = Lrc.parse("\nlinha um\nlinha dois\n\n")
        assertFalse(l.synced)
        assertEquals(listOf("linha um", "linha dois"), l.lines.map { it.text })
        assertEquals(-1, l.activeIndex(10_000))
    }

    @Test fun roundTripKeepsTimesAndWords() {
        val src = "[00:01.00]<00:01.00>Oi <00:01.50>la<00:02.00>\n[00:03.25]Fim\n"
        val again = Lrc.parse(Lrc.parse(src).toLrc())
        assertEquals(listOf(1000L, 3250L), again.lines.map { it.timeMs })
        assertEquals(listOf(1000L, 1500L), again.lines[0].words.map { it.startMs })
    }

    @Test fun threeDigitFraction() {
        assertEquals(61234L, Lrc.parse("[01:01.234]x").lines.single().timeMs)
    }
}

class LyricsCleanerTest {
    @Test fun dropsCreditsAndTitleLine() {
        val raw = "[00:00.00]Hotel California (黑胶版) - Eagles\n[00:00.02]Written by：Don Henley\n[00:01.000] 作曲 : Don Felder\n[00:52.20]On a dark desert highway\n[00:56.00]Cool wind in my hair"
        val c = LyricsCleaner.clean(Lrc.parse(raw), "Hotel California")
        assertEquals("On a dark desert highway", c.lines.first().text)
        assertEquals(2, c.lines.size)
    }

    @Test fun keepsVerseWithColonInMiddle() {
        val c = LyricsCleaner.clean(Lrc.parse("[00:10.00]Ela disse: vem\n[00:12.00]Fim"))
        assertEquals(2, c.lines.size)
    }
}

class YrcTest {
    @Test fun parsesWordsAndSkipsJsonCredits() {
        val src = """{"t":-1000,"c":[{"tx":"作词: "}]}
[52730,3150](52730,270,0)On (53000,150,0)a (53150,390,0)dark
[55880,3300](55880,510,0)cool (56390,330,0)wind"""
        val l = Yrc.parse(src)!!
        assertEquals(2, l.lines.size)
        assertEquals("On a dark", l.lines[0].text)
        assertEquals(53000L, l.lines[0].words[1].startMs)
        assertEquals(53150L, l.lines[0].words[1].endMs)
        assertEquals(55880L, l.lines[0].endMs)
        // e o LRC estendido gerado a partir dele mantem as palavras
        assertEquals(3, Lrc.parse(l.toLrc()).lines[0].words.size)
    }
}
