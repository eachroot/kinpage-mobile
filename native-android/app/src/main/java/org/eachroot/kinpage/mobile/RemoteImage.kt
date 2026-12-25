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
import androidx.compose.runtime.key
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
internal fun rememberRemoteImageBitmap(url: String?): State<ImageBitmap?> {
    val safeUrl = url?.let(::httpsUri)?.toASCIIString()
    return key(safeUrl) {
        produceState(initialValue = safeUrl?.let(RemoteImageCache::get)) {
            if (safeUrl == null || value != null) return@produceState
            val fetched = withContext(Dispatchers.IO) { fetchRemoteBitmap(safeUrl) }
            if (fetched != null) {
                RemoteImageCache.put(safeUrl, fetched)
                value = fetched
            }
        }
    }
}

private val MarkdownImageRegex = Regex("""!\[[^\]]*]\(([^)\s]+)\)""")
private val HtmlImageRegex = Regex("""<img[^>]+(?:data-src|data-original|src)=["']([^"']+)["']""", RegexOption.IGNORE_CASE)

internal fun resolveHttpsUrl(raw: String, baseUrl: String? = null): String? {
    val trimmed = raw.trim().removeSurrounding("<", ">")
    if (trimmed.isEmpty()) return null
    httpsUri(trimmed)?.let { return it.toASCIIString() }
    if (trimmed.startsWith("//")) {
        httpsUri("https:$trimmed")?.let { return it.toASCIIString() }
    }
    if (baseUrl.isNullOrBlank()) return null
    return runCatching {
        val resolved = java.net.URI(baseUrl).resolve(trimmed).toASCIIString()
        httpsUri(resolved)?.toASCIIString()
    }.getOrNull()
}

internal fun extractLeadImageUrl(body: String, baseUrl: String? = null): String? {
    if (body.isBlank()) return null
    for (match in MarkdownImageRegex.findAll(body)) {
        val candidate = match.groupValues.getOrNull(1).orEmpty()
        resolveHttpsUrl(candidate, baseUrl)?.let { return it }
    }
    for (match in HtmlImageRegex.findAll(body)) {
        val candidate = match.groupValues.getOrNull(1).orEmpty()
        resolveHttpsUrl(candidate, baseUrl)?.let { return it }
    }
    return null
}

@Composable
internal fun rememberDailyBackdropBitmap(url: String?): State<ImageBitmap?> {
    val context = LocalContext.current
    val safeUrl = url?.let(::httpsUri)?.toASCIIString()
    // Do not reuse the previous picture if the next one cannot be loaded.
    return key(safeUrl) {
        produceState(initialValue = safeUrl?.let(RemoteImageCache::get)) {
            if (safeUrl == null || value != null) return@produceState
            value = withContext(Dispatchers.IO) {
                loadOrFetchDiskImage(context, safeUrl)
            }?.also { RemoteImageCache.put(safeUrl, it) }
        }
    }
}

private fun loadOrFetchDiskImage(context: Context, url: String): ImageBitmap? {
    val dir = File(context.cacheDir, "daily_images").apply { mkdirs() }
    val key = MessageDigest.getInstance("SHA-256").digest(url.toByteArray())
        .take(12).joinToString("") { "%02x".format(it) }
    val file = File(dir, "$key.img")
    if (file.isFile && file.length() > 0) {
        runCatching { decodeDownsampled(file.readBytes()) }.getOrNull()?.let { return it }
    }
    val bytes = fetchRemoteBytes(url, followRedirects = false) ?: return null
    val bitmap = decodeDownsampled(bytes) ?: return null
    runCatching {
        file.writeBytes(bytes)
        // Keep a full day's six illustrations after cycling through them.
        dir.listFiles()?.filter { it != file }?.sortedByDescending { it.lastModified() }
            ?.drop(5)?.forEach { it.delete() }
    }
    return bitmap
}

private fun fetchRemoteBytes(url: String, followRedirects: Boolean = true): ByteArray? = runCatching {
    val conn = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 6_000
        readTimeout = 8_000
        instanceFollowRedirects = followRedirects
        setRequestProperty("User-Agent", "KinPageMobile/1.0")
        setRequestProperty("Accept", "image/*,*/*;q=0.8")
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
