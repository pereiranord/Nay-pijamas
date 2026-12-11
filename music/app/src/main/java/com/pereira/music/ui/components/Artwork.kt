package com.pereira.music.ui.components

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.os.Build
import android.util.Size
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.compose.SubcomposeAsyncImage
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.key.Keyer
import coil3.request.ImageRequest
import coil3.request.Options
import com.pereira.music.App
import com.pereira.music.data.Track
import com.pereira.music.tags.TagIO
import okio.Buffer
import okio.FileSystem
import java.io.ByteArrayOutputStream
import java.io.File

/** Capa de arquivo local: embutida no arquivo, com miniatura do MediaStore de reserva. */
data class LocalArt(val path: String, val trackUri: android.net.Uri?)

fun Track.art() = LocalArt(path, uri)

class ArtworkKeyer : Keyer<LocalArt> {
    // muda quando o arquivo muda: capa editada aparece sem limpar cache
    override fun key(data: LocalArt, options: Options) = "art:${data.path}:${File(data.path).lastModified()}"
}

class ArtworkFetcher(private val data: LocalArt, private val app: App) : Fetcher {
    override suspend fun fetch(): FetchResult {
        val bytes = embedded() ?: runCatching { TagIO.readCover(File(data.path)) }.getOrNull() ?: thumbnail()
            ?: throw IllegalStateException("sem capa")
        return SourceFetchResult(
            source = ImageSource(Buffer().write(bytes), FileSystem.SYSTEM),
            mimeType = null,
            dataSource = DataSource.DISK,
        )
    }

    private fun embedded(): ByteArray? = runCatching {
        val r = MediaMetadataRetriever()
        try { r.setDataSource(data.path); r.embeddedPicture } finally { r.release() }
    }.getOrNull()

    private fun thumbnail(): ByteArray? {
        val uri = data.trackUri ?: return null
        if (Build.VERSION.SDK_INT < 29) return null
        return runCatching {
            val bmp = app.contentResolver.loadThumbnail(uri, Size(512, 512), null)
            ByteArrayOutputStream().also { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }.toByteArray()
        }.getOrNull()
    }

    class Factory(private val app: App) : Fetcher.Factory<LocalArt> {
        override fun create(data: LocalArt, options: Options, imageLoader: ImageLoader): Fetcher = ArtworkFetcher(data, app)
    }
}

@Composable
fun Artwork(
    model: Any?,
    modifier: Modifier = Modifier,
    shape: Shape = squircle(18.dp),
    contentScale: ContentScale = ContentScale.Crop,
) {
    val ctx = LocalContext.current
    val request = remember(model) { ImageRequest.Builder(ctx).data(model).build() }
    Box(modifier.clip(shape)) {
        SubcomposeAsyncImage(
            model = request,
            contentDescription = null,
            contentScale = contentScale,
            modifier = Modifier.fillMaxSize(),
            loading = { ArtPlaceholder() },
            error = { ArtPlaceholder() },
        )
    }
}

@Composable
fun ArtPlaceholder(modifier: Modifier = Modifier.fillMaxSize()) {
    Box(
        modifier.background(Brush.linearGradient(listOf(Color(0xFF2B2B33), Color(0xFF1A1A20)))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.MusicNote, null, tint = Color(0x55FFFFFF), modifier = Modifier.fillMaxWidth(0.35f))
    }
}
