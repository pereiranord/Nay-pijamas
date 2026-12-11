package com.pereira.music.playback

import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.File

/** "OPUS · 134 kb/s · 48 kHz": o selo de formato do player. */
data class AudioInfo(val codec: String, val bitrateKbps: Int, val sampleRateHz: Int) {
    val badge: String get() = codec
    val detail: String get() = buildList {
        add(codec)
        if (bitrateKbps > 0) add("$bitrateKbps kb/s")
        if (sampleRateHz > 0) add("%.1f kHz".format(sampleRateHz / 1000f))
    }.joinToString(" · ")

    companion object {
        fun read(path: String, durationMs: Long): AudioInfo? = runCatching {
            val f = File(path)
            val ex = MediaExtractor()
            try {
                ex.setDataSource(path)
                val fmt = (0 until ex.trackCount).map { ex.getTrackFormat(it) }
                    .firstOrNull { it.getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true } ?: return null
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                val rate = if (fmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE) else 0
                val br = if (fmt.containsKey(MediaFormat.KEY_BIT_RATE)) fmt.getInteger(MediaFormat.KEY_BIT_RATE) / 1000
                else if (durationMs > 0) ((f.length() * 8) / durationMs).toInt() else 0
                AudioInfo(codecName(mime, f.extension), br, rate)
            } finally { ex.release() }
        }.getOrNull()

        fun codecName(mime: String, ext: String): String = when {
            "opus" in mime -> "OPUS"
            "flac" in mime -> "FLAC"
            "mpeg" in mime && "mp4" !in mime -> "MP3"
            "mp4a" in mime || "aac" in mime -> "AAC"
            "vorbis" in mime -> "VORBIS"
            "alac" in mime -> "ALAC"
            "raw" in mime || "wav" in mime -> "WAV"
            else -> ext.uppercase()
        }
    }
}
