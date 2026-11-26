package com.localbeats.player.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import coil.ImageLoader
import coil.decode.DataSource
import coil.decode.ImageSource
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.fetch.SourceResult
import coil.key.Keyer
import coil.request.Options
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.Buffer
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/** Coil model: "load the embedded cover art of this audio file". */
data class AudioArt(val uri: Uri)

private val filesWithoutArt: MutableSet<String> = ConcurrentHashMap.newKeySet()

/** Returns the embedded cover picture bytes of an audio file, or null if none. */
fun extractEmbeddedArt(context: Context, uri: Uri): ByteArray? {
    val key = uri.toString()
    if (filesWithoutArt.contains(key)) return null
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        retriever.embeddedPicture.also { if (it == null) filesWithoutArt.add(key) }
    } catch (e: Exception) {
        filesWithoutArt.add(key)
        null
    } finally {
        try { retriever.release() } catch (_: Exception) {}
    }
}

class AudioArtKeyer : Keyer<AudioArt> {
    override fun key(data: AudioArt, options: Options): String = "audioart:${data.uri}"
}

class AudioArtFetcher(
    private val context: Context,
    private val data: AudioArt
) : Fetcher {
    override suspend fun fetch(): FetchResult {
        val bytes = withContext(Dispatchers.IO) { extractEmbeddedArt(context, data.uri) }
            ?: throw IOException("No embedded artwork")
        return SourceResult(
            source = ImageSource(Buffer().write(bytes), context),
            mimeType = null,
            dataSource = DataSource.DISK
        )
    }

    class Factory(private val context: Context) : Fetcher.Factory<AudioArt> {
        override fun create(data: AudioArt, options: Options, imageLoader: ImageLoader): Fetcher =
            AudioArtFetcher(context, data)
    }
}
