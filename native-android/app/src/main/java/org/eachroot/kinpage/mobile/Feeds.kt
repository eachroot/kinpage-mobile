package org.eachroot.kinpage.mobile

import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.parser.Parser
import java.net.URI
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

internal data class FeedEntry(
    val id: String, val title: String, val body: String, val format: String, val url: String, val publishedAt: Long?,
)

internal data class DownloadedFeed(val title: String, val url: String, val entries: List<FeedEntry>)

internal class FeedReader(private val transport: HttpsTransport = AndroidHttps) {
    fun load(raw: String, discover: Boolean = true): DownloadedFeed {
        val uri = httpsUri(raw.trim()) ?: throw KinPageError(Issue.Feed)
        val first = download(uri.toASCIIString().substringBefore('#'))
        parseFeed(first.second, first.first)?.let { return it }
        if (discover && htmlDocument.containsMatchIn(first.second.take(2048))) {
            val document = Jsoup.parse(first.second, first.first)
            val base = relativeHttps(document.selectFirst("base[href]")?.attr("href").orEmpty(), first.first) ?: first.first
            val links = document.select("link[rel][type][href]").asSequence()
                .filter { element ->
                    element.attr("rel").lowercase().split(Regex("\\s+")).contains("alternate") &&
                        element.attr("type").lowercase().substringBefore(';') in feedTypes
                }
                .mapNotNull { relativeHttps(it.attr("href"), base) }.distinct().take(2).toList()
            val home = first.first.substringBefore('?').let {
                if (!it.endsWith('/') && !it.substringAfterLast('/').contains('.')) "$it/" else it
            }
            val alternatives = (links + relativeHttps("planet.json", home)).filterNotNull().distinct()
            for (url in alternatives.filterNot { it == first.first }) {
                try {
                    val next = download(url)
                    parseFeed(next.second, next.first)?.let { return it }
                } catch (_: KinPageError) {
                    // A page can advertise multiple independent sources.
                }
            }
        }
        throw KinPageError(Issue.Feed)
    }

    private fun download(first: String): Pair<String, String> {
        var url = first
        repeat(5) {
            val response = transport.send(url, mapOf(
                "Accept" to "application/rss+xml, application/atom+xml, application/feed+json, application/json, text/html, */*",
            ), null, 4 * 1024 * 1024)
            if (response.code in 200..299) return url to response.text
            if (response.code !in redirects) throw KinPageError(Issue.Feed)
            url = relativeHttps(response.location.orEmpty(), url)?.substringBefore('#') ?: throw KinPageError(Issue.Feed)
        }
        throw KinPageError(Issue.Feed)
    }

    private companion object {
        val htmlDocument = Regex("<html[\\s>]|<!doctype html|<link[\\s>]", RegexOption.IGNORE_CASE)
        val redirects = setOf(301, 302, 303, 307, 308)
        val feedTypes = setOf("application/rss+xml", "application/atom+xml", "application/feed+json", "application/json")
    }
}

private fun relativeHttps(value: String, base: String): String? {
    val raw = value.trim().takeIf { it.isNotEmpty() } ?: return null
    val resolved = runCatching { URI(base).resolve(raw).toString() }.getOrNull() ?: return null
    return httpsUri(resolved)?.toASCIIString()
}

internal fun parseFeed(raw: String, url: String): DownloadedFeed? {
    val body = raw.trim().removePrefix("\uFEFF").trimStart()
    val parsed = when {
        body.startsWith('{') -> parseJsonFeed(body, url)
        body.startsWith('<') -> parseXmlFeed(body, url)
        else -> null
    } ?: return null
    return DownloadedFeed(parsed.first.ifBlank { URI(url).host }, url, parsed.second.distinctBy { it.id })
}

private fun parseJsonFeed(raw: String, url: String): Pair<String, List<FeedEntry>>? {
    val json = runCatching { JSONObject(raw) }.getOrNull() ?: return null
    val items = json.optJSONArray("items")
    if (json.string("version")?.startsWith("https://jsonfeed.org/version/") == true && items != null) {
        return label(json.string("title").orEmpty()) to items.entries().mapNotNull { entry ->
            val articleUrl = relativeHttps((entry.string("url") ?: entry.string("external_url")).orEmpty(), url).orEmpty()
            val baseForEntry = articleUrl.ifBlank { url }
            val htmlBody = entry.string("content_html").orEmpty()
            val textBody = entry.string("content_text").orEmpty().trim()
            val summary = entry.string("summary").orEmpty().trim()
            val useHtml = htmlBody.isNotBlank()
            var body = if (useHtml) htmlToMarkdown(htmlBody, baseForEntry)
                else textBody.ifBlank { summary }
            val banner = (entry.string("banner_image") ?: entry.string("image"))
                ?.let { resolveHttpsUrl(it, baseForEntry) }
            if (banner != null && !body.contains(banner)) {
                body = "![]($banner)\n\n$body".trim()
            }
            val format = if (useHtml || banner != null) "markdown" else "text"
            story(entry.string("id").orEmpty(), label(entry.string("title").orEmpty()),
                body, format, articleUrl,
                date(entry.string("date_published") ?: entry.string("date_modified")),
            )
        }
    }
    val articles = json.optJSONArray("articles") ?: return null
    val name = json.string("name")?.takeIf { it.isNotBlank() } ?: return null
    return label(name) to articles.entries().mapNotNull { entry ->
        val id = entry.string("id").orEmpty()
        val markdown = entry.string("content").orEmpty()
        val articlePath = entry.string("link")?.takeIf { it.isNotBlank() }
            ?: id.takeIf { it.isNotEmpty() }?.let { URI(null, null, "/$it/", null).rawPath }
        val articleUrl = relativeHttps(entry.string("externalLink").orEmpty(), url)
            ?: relativeHttps(articlePath.orEmpty().let { if (it.startsWith("//")) it else it.removePrefix("/") }, url)
        val baseForEntry = articleUrl ?: url
        val rendered = entry.string("contentRendered").orEmpty()
        val body = markdown.ifBlank { htmlToMarkdown(rendered, baseForEntry) }
        val time = entry.opt("created") ?: entry.opt("modified")
        story(id, label(entry.string("title").orEmpty()),
            body,
            if (markdown.isNotBlank() || rendered.isNotBlank()) "markdown" else "text",
            articleUrl.orEmpty(),
            if (time is Number) ((time.toDouble() + 978307200) * 1000)
                .takeIf { it.isFinite() && kotlin.math.abs(it) <= 8.64e15 }?.toLong() else date(time as? String),
        )
    }
}

private fun parseXmlFeed(raw: String, url: String): Pair<String, List<FeedEntry>>? {
    val root = Jsoup.parse(raw, url, Parser.xmlParser()).children().firstOrNull() ?: return null
    val kind = root.localName()
    val atom = kind == "feed"
    if (!atom && kind != "rss" && kind != "rdf") return null
    val channel = if (atom) root else root.child("channel") ?: return null
    val base = channel.feedBase(root.feedBase(url))
    val parent = if (kind == "rdf") root else channel
    val itemName = if (atom) "entry" else "item"
    return label(channel.field("title")) to parent.children().asSequence()
        .filter { it.localName() == itemName }.take(100).mapNotNull { entry ->
            val entryBase = entry.feedBase(base)
            val link = if (atom) entry.children().firstOrNull {
                it.localName() == "link" && it.attr("rel").let { rel -> rel.isEmpty() || rel == "alternate" }
            } else null
            val path = link?.attr("href") ?: entry.field("link")
            val entryUrl = relativeHttps(path, link?.feedBase(entryBase) ?: entryBase).orEmpty()
            val resolveBase = entryUrl.ifBlank { entryBase }
            val text = entry.children().firstOrNull { it.tagName().equals("content:encoded", true) }
                ?: entry.child("content") ?: entry.child("description") ?: entry.child("summary")
            val isPlainText = text?.attr("type") == "text"
            var body = text?.let {
                val value = if (it.children().isEmpty()) it.wholeText() else it.html()
                if (isPlainText) value.trim() else htmlToMarkdown(value, resolveBase)
            }.orEmpty()
            // Preserve RSS/Atom media enclosure or thumbnail image if not already embedded in body
            val mediaImage = entry.children().firstNotNullOfOrNull { child ->
                val lname = child.localName()
                val rawUrl = when {
                    lname == "enclosure" && child.attr("type").startsWith("image/", ignoreCase = true) -> child.attr("url")
                    (lname == "content" || lname == "thumbnail") && child.tagName().contains(':') -> {
                        val medium = child.attr("medium")
                        val type = child.attr("type")
                        if (lname == "thumbnail" || medium.equals("image", true) || type.startsWith("image/", true)) {
                            child.attr("url")
                        } else null
                    }
                    else -> null
                }
                rawUrl?.let { resolveHttpsUrl(it, resolveBase) }
            }
            if (mediaImage != null && !body.contains(mediaImage)) {
                body = "![]($mediaImage)\n\n$body".trim()
            }
            val format = if (!isPlainText || mediaImage != null) "markdown" else "text"
            val timestamp = if (atom) entry.field("published").ifBlank { entry.field("updated") }
                else entry.field("pubdate").ifBlank { entry.field("date") }
            story(entry.field(if (atom) "id" else "guid"), label(entry.field("title")), body, format,
                entryUrl, date(timestamp))
        }.toList()
}

private fun Element.localName() = tagName().lowercase(Locale.ROOT).substringAfterLast(':')
private fun Element.child(name: String): Element? = children().firstOrNull { it.localName() == name }
private fun Element.field(name: String) = child(name)?.wholeText()?.trim().orEmpty()
private fun Element.feedBase(base: String) = relativeHttps(attr("xml:base"), base) ?: base
private fun JSONArray.entries(): List<JSONObject> = (0 until minOf(100, length())).mapNotNull(::optJSONObject)

private fun story(id: String, title: String, body: String, format: String, url: String, date: Long?): FeedEntry? {
    if (title.isEmpty() && body.isEmpty() && url.isEmpty()) return null
    val key = id.ifBlank { url.ifBlank { JSONArray(listOf(title, date, body.take(120))).toString() } }
    return FeedEntry(key.take(2048), title, body.take(60_000), format, url, date)
}

private fun date(value: String?): Long? {
    val raw = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return runCatching { Instant.parse(raw).toEpochMilli() }.getOrNull()
        ?: runCatching { ZonedDateTime.parse(raw, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli() }.getOrNull()
        ?: runCatching { ZonedDateTime.parse(raw).toInstant().toEpochMilli() }.getOrNull()
}

private fun label(raw: String): String = htmlText(raw).replace(Regex("\\s+"), " ").take(240)

private fun htmlText(raw: String): String {
    val body = Jsoup.parseBodyFragment(raw.take(120_000)).body()
    body.select("script,style,head,template,noscript,svg").remove()
    return body.wholeText().lines().joinToString("\n") { it.trim() }
        .replace(Regex("\n{3,}"), "\n\n").trim()
}

private fun imageSourceUrl(img: Element, baseUrl: String): String? {
    val candidates = listOf(
        img.attr("data-src"),
        img.attr("data-original"),
        img.attr("src"),
        img.attr("srcset").split(',').firstOrNull()?.trim()?.substringBefore(' ').orEmpty(),
    )
    for (raw in candidates) {
        val resolved = resolveHttpsUrl(raw, baseUrl)
        if (resolved != null) return resolved
    }
    return null
}

internal fun htmlToMarkdown(raw: String, baseUrl: String): String {
    if (raw.isBlank()) return ""
    val body = Jsoup.parseBodyFragment(raw.take(160_000), baseUrl).body()
    body.select("script,style,head,template,noscript,svg").remove()
    val blocks = mutableListOf<String>()

    fun walkBlock(el: Element) {
        when (el.tagName().lowercase(Locale.ROOT)) {
            "h1", "h2" -> el.text().trim().takeIf { it.isNotEmpty() }?.let { blocks.add("## $it") }
            "h3", "h4", "h5", "h6" -> el.text().trim().takeIf { it.isNotEmpty() }?.let { blocks.add("### $it") }
            "p" -> {
                val text = el.text().trim()
                if (text.isNotEmpty()) blocks.add(text)
                el.select("img").forEach { img ->
                    imageSourceUrl(img, baseUrl)?.let { src ->
                        blocks.add("![${img.attr("alt").trim()}]($src)")
                    }
                }
            }
            "blockquote" -> {
                val text = el.text().trim()
                if (text.isNotEmpty()) blocks.add("> ${text.replace("\n", "\n> ")}")
            }
            "pre" -> {
                val code = el.wholeText().trim()
                if (code.isNotEmpty()) blocks.add("```\n$code\n```")
            }
            "ul" -> {
                val items = el.select("> li").mapNotNull { li -> li.text().trim().takeIf { it.isNotEmpty() }?.let { "- $it" } }
                if (items.isNotEmpty()) blocks.add(items.joinToString("\n"))
            }
            "ol" -> {
                val items = el.select("> li").mapIndexedNotNull { idx, li ->
                    li.text().trim().takeIf { it.isNotEmpty() }?.let { "${idx + 1}. $it" }
                }
                if (items.isNotEmpty()) blocks.add(items.joinToString("\n"))
            }
            "img" -> {
                imageSourceUrl(el, baseUrl)?.let { src ->
                    blocks.add("![${el.attr("alt").trim()}]($src)")
                }
            }
            "figure", "picture" -> {
                val img = el.selectFirst("img")
                val cap = el.selectFirst("figcaption")?.text()?.trim().orEmpty()
                if (img != null) {
                    imageSourceUrl(img, baseUrl)?.let { src ->
                        blocks.add("![${cap.ifEmpty { img.attr("alt").trim() }}]($src)")
                    }
                }
            }
            else -> {
                if (el.children().isEmpty()) {
                    el.text().trim().takeIf { it.isNotEmpty() }?.let { blocks.add(it) }
                } else {
                    el.children().forEach(::walkBlock)
                }
            }
        }
    }

    if (body.children().isEmpty()) {
        return body.wholeText().trim()
    }
    body.children().forEach(::walkBlock)
    val result = blocks.joinToString("\n\n").trim()
    return result.ifBlank { htmlText(raw) }
}

internal fun fetchPublishedArticleMarkdown(url: String, articleTitle: String = ""): String? {
    val safe = httpsUri(url)?.toASCIIString() ?: return null
    val doc = runCatching {
        Jsoup.connect(safe)
            .userAgent("KinPageMobile/1.0")
            .timeout(12_000)
            .maxBodySize(1_500_000)
            .followRedirects(true)
            .get()
    }.getOrNull() ?: return null

    val root = doc.selectFirst("article, main, .article-content, .post-content, .markdown-body, .entry-content, #content")
        ?: doc.body()
        ?: return null

    root.select("script, style, nav, header, footer, aside, noscript, form, button, .comments, .toc, .nav, .sidebar").remove()

    val normalizedTitle = articleTitle.trim()
    val blocks = mutableListOf<String>()

    fun walkBlock(el: Element) {
        when (el.tagName().lowercase(Locale.ROOT)) {
            "h1" -> {
                val text = el.text().trim()
                if (text.isNotEmpty() && !text.equals(normalizedTitle, ignoreCase = true)) {
                    blocks.add("## $text")
                }
            }
            "h2" -> el.text().trim().takeIf { it.isNotEmpty() }?.let { blocks.add("## $it") }
            "h3", "h4" -> el.text().trim().takeIf { it.isNotEmpty() }?.let { blocks.add("### $it") }
            "p" -> {
                val imgs = el.select("img")
                val text = el.text().trim()
                if (text.isNotEmpty()) blocks.add(text)
                imgs.forEach { img ->
                    val src = relativeHttps(img.attr("src"), safe) ?: img.absUrl("src").let(::httpsUri)?.toASCIIString()
                    if (src != null) blocks.add("![${img.attr("alt").trim()}]($src)")
                }
            }
            "blockquote" -> {
                val text = el.text().trim()
                if (text.isNotEmpty()) blocks.add("> ${text.replace("\n", "\n> ")}")
            }
            "pre" -> {
                val code = el.wholeText().trim()
                if (code.isNotEmpty()) blocks.add("```\n$code\n```")
            }
            "ul" -> {
                val items = el.select("> li").mapNotNull { li -> li.text().trim().takeIf { it.isNotEmpty() }?.let { "- $it" } }
                if (items.isNotEmpty()) blocks.add(items.joinToString("\n"))
            }
            "ol" -> {
                val items = el.select("> li").mapIndexedNotNull { idx, li ->
                    li.text().trim().takeIf { it.isNotEmpty() }?.let { "${idx + 1}. $it" }
                }
                if (items.isNotEmpty()) blocks.add(items.joinToString("\n"))
            }
            "img" -> {
                val src = relativeHttps(el.attr("src"), safe) ?: el.absUrl("src").let(::httpsUri)?.toASCIIString()
                if (src != null) blocks.add("![${el.attr("alt").trim()}]($src)")
            }
            "figure" -> {
                val img = el.selectFirst("img")
                val cap = el.selectFirst("figcaption")?.text()?.trim().orEmpty()
                if (img != null) {
                    val src = relativeHttps(img.attr("src"), safe) ?: img.absUrl("src").let(::httpsUri)?.toASCIIString()
                    if (src != null) blocks.add("![${cap.ifEmpty { img.attr("alt").trim() }}]($src)")
                }
            }
            else -> {
                if (el.children().isEmpty()) {
                    val text = el.text().trim()
                    if (text.length > 24 && !text.equals(normalizedTitle, ignoreCase = true)) {
                        blocks.add(text)
                    }
                } else {
                    el.children().forEach(::walkBlock)
                }
            }
        }
    }

    root.children().forEach(::walkBlock)
    val result = blocks.joinToString("\n\n").trim()
    return result.ifBlank { htmlText(root.html()).takeIf { it.isNotBlank() } }
}
