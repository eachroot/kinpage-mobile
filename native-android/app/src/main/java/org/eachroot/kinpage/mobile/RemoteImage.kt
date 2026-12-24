package org.eachroot.kinpage.mobile

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

private object RemoteImageCache {
    private val cache = LruCache<String, ImageBitmap>(24)

    fun get(url: String): ImageBitmap? = synchronized(cache) { cache.get(url) }
    fun put(url: String, bitmap: ImageBitmap) = synchronized(cache) { cache.put(url, bitmap) }
}

private enum class RemoteImageState { Loading, Loaded, Failed }

@Composable
internal fun RemoteArticleImage(
    url: String,
    caption: String,
    modifier: Modifier = Modifier,
) {
    val safeUrl = httpsUri(url)?.toASCIIString() ?: return
    val colors = MaterialTheme.colorScheme
    val result by produceState<Pair<RemoteImageState, ImageBitmap?>>(
        initialValue = RemoteImageCache.get(safeUrl)?.let { RemoteImageState.Loaded to it }
            ?: (RemoteImageState.Loading to null),
        safeUrl,
    ) {
        if (value.first == RemoteImageState.Loaded) return@produceState
        val fetched = withContext(Dispatchers.IO) { fetchRemoteBitmap(safeUrl) }
        value = if (fetched != null) {
            RemoteImageCache.put(safeUrl, fetched)
            RemoteImageState.Loaded to fetched
        } else {
            RemoteImageState.Failed to null
        }
    }

    when (result.first) {
        RemoteImageState.Loaded -> {
            val bmp = result.second ?: return
            Image(
                bitmap = bmp,
                contentDescription = caption.ifBlank { null },
                contentScale = ContentScale.FillWidth,
                modifier = modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )
        }
        RemoteImageState.Loading -> {
            Box(
                modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceContainer),
            )
        }
        RemoteImageState.Failed -> {
            if (caption.isNotBlank()) {
                Text(
                    caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = modifier.padding(vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
internal fun rememberDailyBackdropBitmap(url: String?): State<ImageBitmap?> {
    val context = LocalContext.current
    val safeUrl = url?.let(::httpsUri)?.toASCIIString()
    return produceState<ImageBitmap?>(
        initialValue = safeUrl?.let(RemoteImageCache::get),
        safeUrl,
    ) {
        if (safeUrl == null) {
            value = null
            return@produceState
        }
        RemoteImageCache.get(safeUrl)?.let {
            value = it
            return@produceState
        }
        val bitmap = withContext(Dispatchers.IO) {
            loadOrFetchDiskImage(context, safeUrl)
        }
        if (bitmap != null) {
            RemoteImageCache.put(safeUrl, bitmap)
            value = bitmap
        }
    }
}

private fun loadOrFetchDiskImage(context: Context, url: String): ImageBitmap? {
    val dir = File(context.cacheDir, "daily_images").apply { mkdirs() }
    val key = MessageDigest.getInstance("SHA-256").digest(url.toByteArray())
        .take(12).joinToString("") { "%02x".format(it) }
    val file = File(dir, "$key.img")
    if (file.isFile && file.length() > 0) {
        decodeDownsampled(file.readBytes())?.let { return it }
    }
    val bytes = fetchRemoteBytes(url) ?: return null
    val bitmap = decodeDownsampled(bytes) ?: return null
    runCatching {
        // Keep cache directory small (at most 5 recent daily backdrops)
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(4)?.forEach { it.delete() }
        file.writeBytes(bytes)
    }
    return bitmap
}

private fun fetchRemoteBytes(url: String): ByteArray? = runCatching {
    val conn = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 6_000
        readTimeout = 8_000
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", "KinPageMobile/1.0")
    }
    try {
        if (conn.responseCode !in 200..299) return null
        conn.inputStream.use { stream ->
            val maxBytes = 4 * 1024 * 1024
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(8192)
            var total = 0
            while (true) {
                val read = stream.read(buf)
                if (read <= 0) break
                total += read
                if (total > maxBytes) return null
                out.write(buf, 0, read)
            }
            out.toByteArray()
        }
    } finally {
        conn.disconnect()
    }
}.getOrNull()

private fun decodeDownsampled(bytes: ByteArray): ImageBitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > 1280 || bounds.outHeight / sample > 1280) {
        sample *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
}.getOrNull()

private fun fetchRemoteBitmap(url: String): ImageBitmap? = fetchRemoteBytes(url)?.let(::decodeDownsampled)
