package com.pereira.music.core

enum class AudioFormat(val label: String, val ext: String) {
    OPUS("Opus (original, sem perda extra)", "opus"),
    M4A("M4A / AAC (compatibilidade)", "m4a"),
    MP3("MP3 320 kbps (convertido)", "mp3"),
}

enum class AudioQuality(val label: String, val maxAbr: Int?) {
    BEST("Melhor disponivel", null),
    HIGH("Alta (ate 160 kbps)", 160),
    SAVER("Economia (ate 70 kbps)", 70),
}

enum class VideoQuality(val label: String, val height: Int) {
    P1080("1080p", 1080), P720("720p", 720), P480("480p", 480),
}

data class DownloadOptions(
    val format: AudioFormat = AudioFormat.OPUS,
    val quality: AudioQuality = AudioQuality.BEST,
    val withVideo: Boolean = false,
    val videoQuality: VideoQuality = VideoQuality.P720,
    val embedLyrics: Boolean = true,
    val saveLrcFile: Boolean = false,
    val enrichMetadata: Boolean = true,
)

/**
 * Argumentos do yt-dlp a partir das preferencias. Funcao pura para ser
 * testavel: erro de argumento so aparece no celular, depois de baixar 5 MB.
 */
object YtDlpArgs {
    const val PATH_MARKER = "FILEPATH::"

    fun audio(o: DownloadOptions, outDir: String): List<String> {
        val abr = o.quality.maxAbr
        val f = when (o.format) {
            // preferir opus nativo evita recodificar: o "original" e opus mesmo
            AudioFormat.OPUS -> if (abr != null) "bestaudio[acodec=opus][abr<=$abr]/bestaudio[abr<=$abr]/bestaudio" else "bestaudio[acodec=opus]/bestaudio"
            AudioFormat.M4A -> if (abr != null) "bestaudio[ext=m4a][abr<=$abr]/bestaudio[abr<=$abr]/bestaudio" else "bestaudio[ext=m4a]/bestaudio"
            AudioFormat.MP3 -> if (abr != null) "bestaudio[abr<=$abr]/bestaudio" else "bestaudio"
        }
        val args = mutableListOf(
            "-f", f,
            "-x", "--audio-format", o.format.ext,
        )
        if (o.format == AudioFormat.MP3) {
            args += listOf("--audio-quality", if (abr == null) "320K" else "${abr}K")
        }
        args += common(outDir)
        return args
    }

    fun video(o: DownloadOptions, outDir: String): List<String> {
        val h = o.videoQuality.height
        return listOf(
            "-f", "bv*[height<=$h][ext=mp4]+ba[ext=m4a]/b[height<=$h][ext=mp4]/bv*[height<=$h]+ba/b",
            "--merge-output-format", "mp4",
        ) + common(outDir)
    }

    private fun common(outDir: String) = listOf(
        "--no-playlist",
        "--embed-metadata",
        "--embed-thumbnail",
        "--convert-thumbnails", "jpg",
        // capa quadrada: o thumbnail do YouTube e 16:9 com tarja preta
        "--ppa", "ThumbnailsConvertor+FFmpeg_o:-c:v mjpeg -qmin 1 -qscale:v 1 -vf crop=\"'if(gt(ih,iw),iw,ih)':'if(gt(iw,ih),ih,iw)'\"",
        "--parse-metadata", "%(track,title)s:%(meta_title)s",
        "--parse-metadata", "%(artist,creator,uploader)s:%(meta_artist)s",
        "--windows-filenames",
        "--no-mtime",
        "--newline",
        "-o", "$outDir/%(artist,creator,uploader)s - %(track,title)s.%(ext)s",
        "--print", "after_move:$PATH_MARKER%(filepath)s",
        "--progress",
    )

    fun pathFromOutput(stdout: String): String? =
        stdout.lineSequence().map { it.trim() }.lastOrNull { it.startsWith(PATH_MARKER) }?.removePrefix(PATH_MARKER)

    /** Busca no YouTube Music (aba musicas) ou no YouTube comum. */
    fun searchUrl(query: String, musicOnly: Boolean): String =
        if (musicOnly) "https://music.youtube.com/search?q=" + java.net.URLEncoder.encode(query, "UTF-8") + "#songs"
        else "ytsearch25:$query"
}
