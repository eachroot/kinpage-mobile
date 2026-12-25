package org.eachroot.kinpage.mobile

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URLDecoder
import java.security.SecureRandom
import java.util.Base64
import java.util.Locale
import javax.net.ssl.HttpsURLConnection

private val hexKey = Regex("[a-f0-9]{64}")
private val uuidPattern = Regex("[a-fA-F0-9]{8}(-[a-fA-F0-9]{4}){3}-[a-fA-F0-9]{12}")
private val unsupportedCharacters = Regex("[\\p{Cntrl}\\\\]")
private val cidPattern = Regex("(?:Qm[1-9A-HJ-NP-Za-km-z]{44}|[bBkKzZ][a-zA-Z0-9]{9,255})")
private const val desktopResponseLimit = 256 * 1024
internal const val requestLimit = 1024 * 1024
internal const val photoLimit = 512 * 1024

internal enum class Issue {
    PairLink, PairCode, DeviceLimit, Name, Address, Authentication, Offline, Timeout, Unsupported,
    WrongDesktop, UnknownTask, Conflict, Site, Publication, Response, Photo, Storage, Feed
}

internal class KinPageError(val issue: Issue) : Exception(issue.name)

internal fun httpsUri(raw: String): URI? {
    if (raw.length > 4096 || unsupportedCharacters.containsMatchIn(raw)) return null
    val uri = runCatching { URI(raw) }.getOrNull() ?: return null
    return uri.takeIf {
        it.scheme.equals("https", true) && !it.host.isNullOrEmpty() && it.rawUserInfo == null &&
            (it.port == -1 || it.port in 1..65535)
    }
}

internal fun httpsOrigin(raw: String): String? {
    val uri = httpsUri(raw.trim()) ?: return null
    if (uri.rawPath !in setOf("", "/") || uri.rawQuery != null || uri.rawFragment != null) return null
    val port = if (uri.port in setOf(-1, 443)) "" else ":${uri.port}"
    return "https://${uri.host.lowercase(Locale.ROOT)}$port".takeIf { it.length <= 255 }
}

internal fun uuid(value: String?): String? = value?.takeIf(uuidPattern::matches)?.lowercase(Locale.ROOT)

@Immutable
internal data class PairingOffer(val origin: String, val host: String, val code: String) {
    val identity: String get() = "$origin/remote/v1/desktops/$host"
}

internal fun pairingOffer(raw: String): PairingOffer {
    val value = raw.trim()
    // Released Windows clients generate the original scheme. Accept it in
    // scanned/pasted offers only. Android registers the new scheme exclusively.
    val prefix = when {
        value.startsWith("kinlink://pair?") -> "kinlink://pair?"
        value.startsWith("kinpage://pair?") -> "kinpage://pair?"
        else -> throw KinPageError(Issue.PairLink)
    }
    if (value.length > 1024 || '#' in value ||
        unsupportedCharacters.containsMatchIn(value)
    ) throw KinPageError(Issue.PairLink)
    val parts = value.removePrefix(prefix).split('&')
    val fields = try {
        parts.associate { part ->
            val key = part.substringBefore('=')
            key to URLDecoder.decode(part.substringAfter('=', ""), Charsets.UTF_8.name())
        }
    } catch (_: IllegalArgumentException) {
        throw KinPageError(Issue.PairLink)
    }
    if (parts.size != 4 || fields.keys != setOf("v", "relay", "host", "code") || fields["v"] != "1") {
        throw KinPageError(Issue.PairLink)
    }
    return PairingOffer(
        fields["relay"]?.takeIf { it == it.trim() }?.let(::httpsOrigin) ?: throw KinPageError(Issue.PairLink),
        fields["host"]?.takeIf(hexKey::matches) ?: throw KinPageError(Issue.PairLink),
        fields["code"]?.takeIf(hexKey::matches) ?: throw KinPageError(Issue.PairLink),
    )
}

internal fun deviceToken(): String = ByteArray(32).also(SecureRandom()::nextBytes)
    .joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }

internal fun validDeviceName(raw: String): String = raw.trim().takeIf {
    it.isNotEmpty() && it.toByteArray().size <= 160 && it.none { character -> character.isISOControl() }
} ?: throw KinPageError(Issue.Name)

@Immutable
internal sealed interface DesktopConnection {
    val identity: String
    val name: String
    val mobileRoot: String
    fun authorization(): String

    class Relay(
        val origin: String,
        val host: String,
        val desktopId: String,
        override val name: String,
        val token: String,
    ) : DesktopConnection {
        override val identity = "$origin/remote/v1/desktops/$host"
        override val mobileRoot = "$identity/mobile/"
        override fun authorization() = "Bearer $token"
    }

    class Direct(val origin: String, val username: String, val password: String) : DesktopConnection {
        override val identity = origin
        override val name = origin
        override val mobileRoot = "$origin/v0/mobile/"
        override fun authorization(): String {
            val credentials = "$username:$password".toByteArray()
            return "Basic ${Base64.getEncoder().encodeToString(credentials)}"
        }
    }
}

internal fun directConnection(rawOrigin: String, rawName: String, password: String): DesktopConnection.Direct {
    val origin = httpsOrigin(rawOrigin) ?: throw KinPageError(Issue.Address)
    val username = rawName.trim()
    if (username.isEmpty() || password.isEmpty() || ':' in username ||
        username.any(Char::isISOControl) || password.any(Char::isISOControl)
    ) throw KinPageError(Issue.Authentication)
    return DesktopConnection.Direct(origin, username, password)
}

internal fun relayConnection(
    origin: String, host: String, desktopId: String?, name: String, token: String,
): DesktopConnection.Relay {
    if (httpsOrigin(origin) != origin || !hexKey.matches(host) || !hexKey.matches(token)) {
        throw KinPageError(Issue.Response)
    }
    return DesktopConnection.Relay(
        origin, host, uuid(desktopId) ?: throw KinPageError(Issue.Response), validDeviceName(name), token,
    )
}

@Immutable
internal data class Site(val id: String, val name: String, val canPublish: Boolean)

@Immutable
internal data class DailyDesk(
    val date: String,
    val calendarText: String,
    val quote: String,
    val imageUrl: String?,
    val images: List<String>,
) {
    fun nextImage(current: String?): String? {
        val index = images.indexOf(current)
        return if (index < 0) imageUrl else images[(index + 1) % images.size]
    }
}

@Immutable
internal data class Workspace(
    val desktopId: String,
    val sites: List<Site>,
    val supportsImages: Boolean,
    val supportsArticles: Boolean = false,
    val daily: DailyDesk? = null,
    val writingStats: WritingStats? = null,
) {
    fun toJson() = JSONObject().put("desktopId", desktopId).put("publishTasksVersion", 1)
        .put("publishImagesVersion", if (supportsImages) 1 else 0)
        .put("articlesVersion", if (supportsArticles) 1 else 0)
        .apply {
            writingStats?.writeTo(this)
            daily?.let { d ->
                put(
                    "daily",
                    JSONObject()
                        .put("date", d.date)
                        .put("calendarText", d.calendarText)
                        .put("quote", d.quote)
                        .put("images", JSONArray(d.images))
                        .apply { if (d.imageUrl != null) put("imageUrl", d.imageUrl) },
                )
            }
        }
        .put("sites", JSONArray(sites.map {
            JSONObject().put("id", it.id).put("name", it.name).put("canPublish", it.canPublish)
        }))
}

internal enum class DesktopArticleStatus { draft, published }

@Immutable
internal data class DesktopArticle(
    val articleId: String,
    val siteId: String,
    val siteName: String,
    val title: String,
    val preview: String,
    val status: DesktopArticleStatus,
    val updatedAt: Long,
    val publishedAt: Long?,
    val articleUrl: String?,
    val content: String? = null,
)

internal enum class TaskStatus {
    accepted, publishing, verifying, completed, failed;
    val finished: Boolean get() = this == completed || this == failed
}

@Immutable
internal data class PublishTask(
    val id: String,
    val desktopId: String,
    val siteId: String,
    val siteName: String,
    val articleId: String?,
    val title: String,
    val source: String,
    val status: TaskStatus,
    val version: Long,
    val updatedAt: Long,
    val articleUrl: String?,
    val cid: String?,
    val hosted: Boolean,
    val failure: String?,
    val snapshot: String,
)

internal fun jsonObject(raw: String): JSONObject = try {
    JSONObject(raw)
} catch (_: JSONException) {
    throw KinPageError(Issue.Response)
}

internal fun JSONObject.string(key: String): String? = opt(key) as? String
internal fun JSONObject.wholeNumber(key: String): Long? {
    val number = opt(key) as? Number ?: return null
    val value = number.toLong()
    return value.takeIf { number.toDouble() == value.toDouble() && it in 0..8_640_000_000_000_000L }
}

internal fun JSONArray.objects(): List<JSONObject> = (0 until length()).map {
    optJSONObject(it) ?: throw KinPageError(Issue.Response)
}

internal fun parseWorkspace(json: JSONObject): Workspace {
    val desktopId = uuid(json.string("desktopId")) ?: throw KinPageError(Issue.Unsupported)
    if (json.wholeNumber("publishTasksVersion") != 1L) throw KinPageError(Issue.Unsupported)
    val sites = json.optJSONArray("sites")?.objects() ?: throw KinPageError(Issue.Unsupported)
    val daily = json.optJSONObject("daily")?.let { d ->
        val date = d.string("date").orEmpty().trim()
        val calendarText = d.string("calendarText").orEmpty().trim()
        val quote = d.string("quote").orEmpty().trim()
        fun image(raw: Any?) = (raw as? String)?.trim()?.let(::httpsUri)?.toASCIIString()
        val preferred = image(d.opt("imageUrl"))
        val candidates = d.optJSONArray("images") ?: JSONArray()
        val images = (0 until candidates.length()).asSequence()
            .mapNotNull { image(candidates.opt(it)) }
            .distinct().take(6).toList()
            .ifEmpty { listOfNotNull(preferred) }
        val imageUrl = preferred?.takeIf { it in images } ?: images.firstOrNull()
        if (date.isNotEmpty() || calendarText.isNotEmpty() || quote.isNotEmpty() || imageUrl != null) {
            DailyDesk(date, calendarText, quote, imageUrl, images)
        } else null
    }
    return Workspace(
        desktopId,
        sites.map {
            Site(
                uuid(it.string("id")) ?: throw KinPageError(Issue.Response),
                it.string("name") ?: throw KinPageError(Issue.Response),
                it.opt("canPublish") as? Boolean ?: throw KinPageError(Issue.Response),
            )
        },
        json.wholeNumber("publishImagesVersion") == 1L,
        (json.wholeNumber("articlesVersion") ?: 0L) >= 1L,
        daily,
        parseWritingStats(json, daily?.date),
    )
}

internal fun parseArticles(json: JSONObject): List<DesktopArticle> {
    val array = json.optJSONArray("articles")?.objects() ?: throw KinPageError(Issue.Response)
    return array.mapNotNull { item ->
        val status = when (item.string("status")) {
            "published" -> DesktopArticleStatus.published
            "draft" -> DesktopArticleStatus.draft
            else -> return@mapNotNull null // Strictly ignore deleted/trashed/unknown states
        }
        val articleId = uuid(item.string("articleId")) ?: return@mapNotNull null
        val siteId = uuid(item.string("siteId")) ?: return@mapNotNull null
        val siteName = item.string("siteName") ?: return@mapNotNull null
        val title = item.string("title").orEmpty()
        val preview = item.string("preview").orEmpty()
        val updatedAt = item.wholeNumber("updatedAt") ?: return@mapNotNull null
        val publishedAt = item.wholeNumber("publishedAt")
        val articleUrl = item.string("articleUrl")?.let(::httpsUri)?.toASCIIString()
        val content = item.string("content")?.takeIf { it.isNotBlank() }
        DesktopArticle(articleId, siteId, siteName, title, preview, status, updatedAt, publishedAt, articleUrl, content)
    }
}

internal fun parseTask(json: JSONObject, expectedDesktop: String): PublishTask {
    val desktop = uuid(json.string("desktopId")) ?: throw KinPageError(Issue.Response)
    if (desktop != expectedDesktop) throw KinPageError(Issue.WrongDesktop)
    val source = json.string("source")?.takeIf { it == "desktop" || it == "mobile" }
        ?: throw KinPageError(Issue.Response)
    val status = TaskStatus.entries.find { it.name == json.string("status") } ?: throw KinPageError(Issue.Response)
    val articleId = uuid(json.string("articleId"))
    if ((json.has("articleId") || source == "mobile") && articleId == null) throw KinPageError(Issue.Response)
    val result = json.optJSONObject("result")
    val cid = result?.string("cid")?.takeIf(cidPattern::matches)
    val hosted = result?.optJSONObject("hosted")
    val failure = json.optJSONObject("failure")
    if (status == TaskStatus.failed && (failure?.string("code") == null || failure.string("message") == null)) {
        throw KinPageError(Issue.Response)
    }
    return PublishTask(
        uuid(json.string("taskId")) ?: throw KinPageError(Issue.Response), desktop,
        uuid(json.string("siteId")) ?: throw KinPageError(Issue.Response),
        json.string("siteName") ?: throw KinPageError(Issue.Response), articleId,
        json.string("title") ?: throw KinPageError(Issue.Response), source, status,
        json.wholeNumber("version")?.takeIf { it > 0 } ?: throw KinPageError(Issue.Response),
        json.wholeNumber("updatedAt") ?: throw KinPageError(Issue.Response),
        result?.string("articleUrl")?.let(::httpsUri)?.toASCIIString(), cid,
        status == TaskStatus.completed && cid != null && hosted?.string("cid") == cid &&
            (hosted.wholeNumber("verifiedAt") ?: 0L) > 0L,
        failure?.string("message"), json.toString(),
    )
}

internal data class HttpReply(val code: Int, val text: String, val location: String? = null)

internal fun interface HttpsTransport {
    fun send(url: String, headers: Map<String, String>, body: String?, maxBytes: Int): HttpReply
}

internal object AndroidHttps : HttpsTransport {
    override fun send(url: String, headers: Map<String, String>, body: String?, maxBytes: Int): HttpReply {
        val target = httpsUri(url) ?: throw KinPageError(Issue.Address)
        val connection = target.toURL().openConnection() as HttpsURLConnection
        DohNetwork.applyTo(connection)
        connection.instanceFollowRedirects = false
        connection.useCaches = false
        connection.connectTimeout = 12_000
        connection.readTimeout = 12_000
        headers.forEach(connection::setRequestProperty)
        try {
            if (body != null) {
                val bytes = body.toByteArray()
                if (bytes.size > requestLimit) throw KinPageError(Issue.Publication)
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.setFixedLengthStreamingMode(bytes.size)
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(bytes) }
            }
            val code = connection.responseCode
            val location = connection.getHeaderField("Location")
            if (code !in 200..299) return HttpReply(code, "", location)
            val deadline = System.nanoTime() + 12_000_000_000L
            val text = connection.inputStream.use { stream ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val count = stream.read(buffer)
                    if (count < 0) break
                    if (System.nanoTime() > deadline) throw KinPageError(Issue.Timeout)
                    if (output.size() + count > maxBytes) throw KinPageError(Issue.Response)
                    output.write(buffer, 0, count)
                }
                output.toString(Charsets.UTF_8.name())
            }
            return HttpReply(code, text, location)
        } catch (_: SocketTimeoutException) {
            throw KinPageError(Issue.Timeout)
        } catch (_: IOException) {
            throw KinPageError(Issue.Offline)
        } finally {
            connection.disconnect()
        }
    }
}

internal class DesktopClient(private val transport: HttpsTransport = AndroidHttps) {
    fun pair(offer: PairingOffer, token: String, name: String): DesktopConnection.Relay {
        val body = JSONObject().put("code", offer.code).put("name", validDeviceName(name))
        val reply = transport.send(
            offer.identity + "/pair", headers("Bearer $token"), body.toString(), 4096,
        )
        when (reply.code) {
            403 -> throw KinPageError(Issue.PairCode)
            409 -> throw KinPageError(Issue.DeviceLimit)
        }
        val result = checked(reply)
        if (result.string("hostId") != offer.host) throw KinPageError(Issue.WrongDesktop)
        return relayConnection(offer.origin, offer.host, result.string("desktopId"), result.string("name").orEmpty(), token)
    }

    fun workspace(desktop: DesktopConnection): Workspace {
        val workspace = parseWorkspace(checked(request(desktop, "workspace")))
        if (desktop is DesktopConnection.Relay && workspace.desktopId != desktop.desktopId) {
            throw KinPageError(Issue.WrongDesktop)
        }
        return workspace
    }

    fun tasks(desktop: DesktopConnection, desktopId: String): List<PublishTask> {
        val json = checked(request(desktop, "publish-tasks?limit=50", desktopId))
        return (json.optJSONArray("tasks")?.objects() ?: throw KinPageError(Issue.Response))
            .map { parseTask(it, desktopId) }
    }

    fun articles(desktop: DesktopConnection, desktopId: String): List<DesktopArticle> {
        val json = checked(request(desktop, "articles", desktopId))
        return parseArticles(json)
    }

    fun task(desktop: DesktopConnection, desktopId: String, id: String): PublishTask {
        if (uuid(id) == null) throw KinPageError(Issue.UnknownTask)
        val json = checked(request(desktop, "publish-tasks/$id", desktopId), Issue.UnknownTask)
        return parseTask(json, desktopId).also { if (it.id != id) throw KinPageError(Issue.Response) }
    }

    fun submit(desktop: DesktopConnection, publication: Publication): PublishTask {
        if (desktop.identity != publication.identity) throw KinPageError(Issue.WrongDesktop)
        val reply = request(desktop, "publish-tasks", publication.desktopId, publication.operationId, publication.body())
        val json = checked(reply)
        if (reply.code !in setOf(200, 202)) throw KinPageError(Issue.Response)
        val task = parseTask(json, publication.desktopId)
        if (task.articleId != uuid(publication.draftId) || task.siteId != uuid(publication.siteId) || task.source != "mobile") {
            throw KinPageError(Issue.Response)
        }
        return task
    }

    private fun request(
        desktop: DesktopConnection, path: String, desktopId: String? = null,
        operationId: String? = null, body: String? = null,
    ): HttpReply {
        val headers = headers(desktop.authorization()).toMutableMap()
        desktopId?.let {
            // Send a single request, including for non-idempotent operations.
            // Pre-KinLink relays and direct v0.2.0 desktops read only the second name.
            headers["X-KinLink-Desktop-Id"] = it
            headers["X-Kinpage-Desktop-Id"] = it
        }
        operationId?.let { headers["Idempotency-Key"] = it }
        return transport.send(desktop.mobileRoot + path, headers, body, desktopResponseLimit)
    }

    private fun headers(authorization: String) = mapOf(
        "Authorization" to authorization, "Accept" to "application/json", "Cache-Control" to "no-store",
    )

    private fun checked(reply: HttpReply, missing: Issue = Issue.Unsupported): JSONObject {
        if (reply.code in 200..299) return jsonObject(reply.text)
        throw KinPageError(when (reply.code) {
            401, 403 -> Issue.Authentication
            404 -> missing
            409 -> Issue.Conflict
            410 -> Issue.Site
            412 -> Issue.WrongDesktop
            413, 422 -> Issue.Publication
            503 -> Issue.Offline
            504 -> Issue.Timeout
            else -> Issue.Response
        })
    }
}
