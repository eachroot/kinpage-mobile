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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import javax.net.ssl.HttpsURLConnection

private object RemoteImageCache {
    private val maxKb = (Runtime.getRuntime().maxMemory() / 1024L / 8L)
        .toInt()
        .coerceIn(4 * 1024, 32 * 1024)

    private val cache = object : LruCache<String, ImageBitmap>(maxKb) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            val kb = (value.width.toLong() * value.height.toLong() * 4L) / 1024L
            return kb.toInt().coerceAtLeast(1)
        }
    }

    private val inFlight = ConcurrentHashMap<String, CompletableDeferred<ImageBitmap?>>()
    private val networkPermits = Semaphore(4)
    private val diskWrites = AtomicInteger(0)

    fun keyFor(url: String, maxDimension: Int): String = "$url#$maxDimension"

    fun get(cacheKey: String): ImageBitmap? = synchronized(cache) { cache.get(cacheKey) }

    fun put(cacheKey: String, bitmap: ImageBitmap) = synchronized(cache) { cache.put(cacheKey, bitmap) }

    suspend fun getOrLoad(
        cacheKey: String,
        loader: suspend () -> ImageBitmap?,
    ): ImageBitmap? {
        get(cacheKey)?.let { return it }
        val created = CompletableDeferred<ImageBitmap?>()
        val existing = inFlight.putIfAbsent(cacheKey, created)
        if (existing != null) return existing.await()
        return try {
            val loaded = loader()
            if (loaded != null) put(cacheKey, loaded)
            created.complete(loaded)
            loaded
        } catch (t: Throwable) {
            created.complete(null)
            throw t
        } finally {
            inFlight.remove(cacheKey, created)
        }
    }

    suspend fun <T> withNetworkPermit(block: suspend () -> T): T = networkPermits.withPermit { block() }

    fun shouldTrimDiskCache(): Boolean = diskWrites.incrementAndGet() % 12 == 0
}

private enum class RemoteImageState { Loading, Loaded, Failed }

@Composable
internal fun RemoteArticleImage(
    url: String,
    caption: String,
    modifier: Modifier = Modifier,
) {
    val safeUrl = httpsUri(url)?.toASCIIString() ?: return
    val context = LocalContext.current.applicationContext
    val colors = MaterialTheme.colorScheme
    val cacheKey = RemoteImageCache.keyFor(safeUrl, 1280)
    val result by produceState<Pair<RemoteImageState, ImageBitmap?>>(
        initialValue = RemoteImageCache.get(cacheKey)?.let { RemoteImageState.Loaded to it }
            ?: (RemoteImageState.Loading to null),
        cacheKey,
    ) {
        if (value.first == RemoteImageState.Loaded) return@produceState
        val fetched = RemoteImageCache.getOrLoad(cacheKey) {
            withContext(Dispatchers.IO) {
                loadOrFetchRemoteImage(context, safeUrl, maxDimension = 1280)
            }
        }
        value = if (fetched != null) {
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
internal fun rememberRemoteImageBitmap(url: String?, maxDimension: Int = 1024): State<ImageBitmap?> {
    val context = LocalContext.current.applicationContext
    val safeUrl = url?.let(::httpsUri)?.toASCIIString()
    val cacheKey = safeUrl?.let { RemoteImageCache.keyFor(it, maxDimension) }
    return key(cacheKey) {
        produceState(initialValue = cacheKey?.let(RemoteImageCache::get)) {
            if (safeUrl == null || cacheKey == null || value != null) return@produceState
            value = RemoteImageCache.getOrLoad(cacheKey) {
                withContext(Dispatchers.IO) {
                    loadOrFetchRemoteImage(context, safeUrl, maxDimension = maxDimension)
                }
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
        val resolved = URI(baseUrl).resolve(trimmed).toASCIIString()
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
    val context = LocalContext.current.applicationContext
    val safeUrl = url?.let(::httpsUri)?.toASCIIString()
    val cacheKey = safeUrl?.let { RemoteImageCache.keyFor(it, 1280) }
    // Do not reuse the previous picture if the next one cannot be loaded.
    return key(cacheKey) {
        produceState(initialValue = cacheKey?.let(RemoteImageCache::get)) {
            if (safeUrl == null || cacheKey == null || value != null) return@produceState
            value = RemoteImageCache.getOrLoad(cacheKey) {
                withContext(Dispatchers.IO) {
                    loadOrFetchDailyImage(context, safeUrl)
                }
            }
        }
    }
}

private fun urlHashKey(url: String): String =
    MessageDigest.getInstance("SHA-256").digest(url.toByteArray())
        .take(12).joinToString("") { "%02x".format(it) }

private suspend fun loadOrFetchRemoteImage(context: Context, url: String, maxDimension: Int): ImageBitmap? {
    val dir = File(context.cacheDir, "remote_images").apply { mkdirs() }
    val file = File(dir, "${urlHashKey(url)}.img")
    if (file.isFile && file.length() > 0) {
        runCatching { decodeDownsampledFile(file, maxDimension) }.getOrNull()?.let {
            file.setLastModified(System.currentTimeMillis())
            return it
        }
    }
    val bytes = RemoteImageCache.withNetworkPermit {
        fetchRemoteBytes(url, followRedirects = true)
    } ?: return null
    val bitmap = decodeDownsampled(bytes, maxDimension) ?: return null
    runCatching {
        file.writeBytes(bytes)
        if (RemoteImageCache.shouldTrimDiskCache()) {
            trimDirectoryBySize(dir, maxBytes = 24L * 1024L * 1024L, exclude = file)
        }
    }
    return bitmap
}

private suspend fun loadOrFetchDailyImage(context: Context, url: String): ImageBitmap? {
    val dir = File(context.cacheDir, "daily_images").apply { mkdirs() }
    val file = File(dir, "${urlHashKey(url)}.img")
    if (file.isFile && file.length() > 0) {
        runCatching { decodeDownsampledFile(file, 1280) }.getOrNull()?.let { return it }
    }
    val bytes = RemoteImageCache.withNetworkPermit {
        fetchRemoteBytes(url, followRedirects = false)
    } ?: return null
    val bitmap = decodeDownsampled(bytes, 1280) ?: return null
    runCatching {
        file.writeBytes(bytes)
        // Keep a full day's six illustrations after cycling through them.
        dir.listFiles()?.filter { it != file }?.sortedByDescending { it.lastModified() }
            ?.drop(5)?.forEach { it.delete() }
    }
    return bitmap
}

private fun trimDirectoryBySize(dir: File, maxBytes: Long, exclude: File?) {
    val files = dir.listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() } ?: return
    var total = 0L
    for (file in files) {
        total += file.length()
        if (total > maxBytes && file != exclude) {
            file.delete()
        }
    }
}

private val RedirectCodes = setOf(301, 302, 303, 307, 308)

private fun fetchRemoteBytes(url: String, followRedirects: Boolean = true): ByteArray? = runCatching {
    var currentUrl = url
    val maxHops = if (followRedirects) 4 else 1
    repeat(maxHops) {
        val safeTarget = httpsUri(currentUrl)?.toASCIIString() ?: return null
        val conn = (URL(safeTarget).openConnection() as HttpsURLConnection).apply {
            DohNetwork.applyTo(this)
            connectTimeout = 6_000
            readTimeout = 8_000
            instanceFollowRedirects = false
            setRequestProperty("User-Agent", "KinPageMobile/1.0")
            setRequestProperty("Accept", "image/*,*/*;q=0.8")
        }
        try {
            val code = conn.responseCode
            if (followRedirects && code in RedirectCodes) {
                val location = conn.getHeaderField("Location")?.trim().orEmpty()
                currentUrl = resolveHttpsUrl(location, safeTarget) ?: return null
                return@repeat
            }
            if (code !in 200..299) return null
            return conn.inputStream.use { stream ->
                val maxBytes = 4 * 1024 * 1024
                val out = ByteArrayOutputStream()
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
    }
    null
}.getOrNull()

private fun decodeDownsampled(bytes: ByteArray, maxDimension: Int = 1280): ImageBitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > maxDimension || bounds.outHeight / sample > maxDimension) {
        sample *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
}.getOrNull()

private fun decodeDownsampledFile(file: File, maxDimension: Int = 1280): ImageBitmap? = runCatching {
    val path = file.absolutePath
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > maxDimension || bounds.outHeight / sample > maxDimension) {
        sample *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
}.getOrNull()
