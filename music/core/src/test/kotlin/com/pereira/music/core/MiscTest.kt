package com.pereira.music.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScrobbleTest {
    @Test fun firesAtHalfOnce() {
        val t = ScrobbleTracker(100_000)
        var fired = 0
        for (p in 0..100_000L step 1000) if (t.onProgress(p)) fired++
        assertEquals(1, fired)
    }

    @Test fun capsAtFourMinutes() {
        assertEquals(240_000L, ScrobbleTracker(20 * 60_000L).thresholdMs)
    }

    @Test fun seekToEndDoesNotScrobble() {
        val t = ScrobbleTracker(200_000)
        assertFalse(t.onProgress(0))
        assertFalse(t.onProgress(190_000))
        assertFalse(t.onProgress(191_000))
    }

    @Test fun pauseDoesNotCountGap() {
        val t = ScrobbleTracker(100_000)
        t.onProgress(0); t.onProgress(1000)
        t.onPause()
        t.onProgress(4000)
        assertEquals(1000L, t.listened)
    }

    @Test fun shortTrackNeverScrobbles() {
        val t = ScrobbleTracker(25_000)
        var any = false
        for (p in 0..25_000L step 500) any = any || t.onProgress(p)
        assertFalse(any)
    }

    @Test fun signatureMatchesLastFmExample() {
        // exemplo: md5("api_keyxxxmethodauth.getSessiontokenyyy" + "secret")
        val sig = LastFmSign.sign(mapOf("method" to "auth.getSession", "token" to "yyy", "api_key" to "xxx", "format" to "json"), "secret")
        val expected = java.security.MessageDigest.getInstance("MD5")
            .digest("api_keyxxxmethodauth.getSessiontokenyyysecret".toByteArray())
            .joinToString("") { "%02x".format(it) }
        assertEquals(expected, sig)
    }
}

class VersionTest {
    @Test fun parseAndCompare() {
        assertTrue(AppVersion.parse("music-v1.10.0")!! > AppVersion.parse("1.9.9")!!)
        assertEquals(AppVersion(2, 0, 0), AppVersion.parse("v2"))
    }

    @Test fun ignoresOtherProjectTags() {
        val rel = listOf(
            ReleaseInfo("v9.0.0", "TV Drop", "", "x.apk", 1),
            ReleaseInfo("music-v1.1.0", "", "", "a.apk", 1),
            ReleaseInfo("music-v1.2.0", "", "", null, 0),
        )
        assertEquals("music-v1.1.0", UpdatePicker.newest(AppVersion(1, 0, 0), rel)?.tag)
        assertNull(UpdatePicker.newest(AppVersion(1, 1, 0), rel))
    }
}

class YtTitleTest {
    @Test fun topicChannel() {
        assertEquals(YtTitle.Parsed("Scorpions", "Wind Of Change"), YtTitle.parse("Wind Of Change", "Scorpions - Topic"))
    }

    @Test fun separatorAndNoise() {
        assertEquals(
            YtTitle.Parsed("Marília Mendonça", "Estranho"),
            YtTitle.parse("Marília Mendonça - Estranho (Clipe Oficial)", "Marília Mendonça"),
        )
        assertEquals(YtTitle.Parsed("Eagles", "Hotel California"), YtTitle.parse("Eagles – Hotel California [Official Audio]", "x"))
    }

    @Test fun keepsMeaningfulParens() {
        assertEquals("Estranho (Ao Vivo)", YtTitle.parse("Estranho (Ao Vivo) | Oficial Music Video", "Marília Mendonça").title.replace(" | Oficial Music Video", ""))
    }

    @Test fun vevoChannel() {
        assertEquals("Usher", YtTitle.parse("Hey Daddy", "UsherVEVO").artist)
    }
}

class MatchTest {
    @Test fun accentsCaseAndFeat() {
        assertEquals(TextNorm.trackKey("Marilia Mendonca", "Estranho"), TextNorm.trackKey("Marília Mendonça feat. Maiara", "ESTRANHO"))
    }

    @Test fun picksStudioOverLiveAndRespectsDuration() {
        val list = listOf(
            Candidate("Hotel California (Live)", "Eagles", 430_000, "live"),
            Candidate("Hotel California", "Eagles", 391_000, "studio"),
            Candidate("Hotel California", "Gipsy Kings", 300_000, "cover"),
        )
        assertEquals("studio", CandidateScore.best("Hotel California", "Eagles", 390_000, list)?.payload)
    }

    @Test fun rejectsUnrelated() {
        assertNull(CandidateScore.best("Wind of Change", "Scorpions", 310_000, listOf(Candidate("Still Loving You", "Scorpions", 386_000, 1))))
    }

    @Test fun remasterSuffixIgnored() {
        assertNotNull(CandidateScore.best("Lyin' Eyes - 2013 Remaster", "Eagles", 380_000, listOf(Candidate("Lyin' Eyes", "Eagles", 381_000, 1))))
    }
}

class YtDlpArgsTest {
    @Test fun opusPrefersNativeAndNoReencodeQualityFlag() {
        val a = YtDlpArgs.audio(DownloadOptions(), "/m")
        assertEquals("bestaudio[acodec=opus]/bestaudio", a[a.indexOf("-f") + 1])
        assertFalse(a.contains("--audio-quality"))
        assertEquals("opus", a[a.indexOf("--audio-format") + 1])
    }

    @Test fun mp3HasBitrate() {
        val a = YtDlpArgs.audio(DownloadOptions(format = AudioFormat.MP3), "/m")
        assertEquals("320K", a[a.indexOf("--audio-quality") + 1])
    }

    @Test fun saverCapsAbr() {
        val a = YtDlpArgs.audio(DownloadOptions(quality = AudioQuality.SAVER), "/m")
        assertTrue(a[a.indexOf("-f") + 1].startsWith("bestaudio[acodec=opus][abr<=70]"))
    }

    @Test fun finalPathFromStdout() {
        val out = "[download] 100%\nFILEPATH::/m/A - B.opus\n"
        assertEquals("/m/A - B.opus", YtDlpArgs.pathFromOutput(out))
    }

    @Test fun videoCapsHeight() {
        val a = YtDlpArgs.video(DownloadOptions(videoQuality = VideoQuality.P480), "/v")
        assertTrue(a[1].contains("height<=480"))
    }
}

class SuperellipseTest {
    @Test fun endpointsTouchEdges() {
        val pts = Superellipse.corner(10f, 5f)
        assertEquals(0f, pts.first().first, 1e-4f); assertEquals(10f, pts.first().second, 1e-4f)
        assertEquals(10f, pts.last().first, 1e-4f); assertEquals(0f, pts.last().second, 1e-4f)
    }

    @Test fun higherExponentIsSquarer() {
        // no meio do canto, expoente maior fica mais perto do vertice (0,0)
        val circle = Superellipse.corner(10f, 2f)[8]
        val squircle = Superellipse.corner(10f, 5f)[8]
        assertTrue(squircle.first < circle.first)
    }
}

class RecommenderTest {
    private fun t(id: Long, artist: String, genre: String, plays: Int = 0) = TrackStat(id, artist, "", genre, plays, if (plays > 0) id else 0, id)

    @Test fun similarSameGenreOtherArtistsOnePerArtist() {
        val all = listOf(
            t(1, "Scorpions", "Rock", 10), t(2, "Scorpions", "Rock", 5),
            t(3, "Iron Maiden", "Rock"), t(4, "Iron Maiden", "Rock"),
            t(5, "Uriah Heep", "Rock"), t(6, "Usher", "R&B"),
        )
        val s = Recommender.similarTo("Scorpions", all)
        assertEquals(setOf("Iron Maiden", "Uriah Heep"), s.map { it.artist }.toSet())
        assertEquals(2, s.size)
    }

    @Test fun seedsByTotalPlays() {
        val all = listOf(t(1, "A", "x", 1), t(2, "B", "x", 3), t(3, "A feat. C", "x", 3))
        assertEquals(listOf("A", "B"), Recommender.seedArtists(all, 2))
    }
}
