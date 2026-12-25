package org.eachroot.kinpage.mobile

import org.jsoup.Jsoup
import org.jsoup.parser.Parser

internal fun parseOpmlFeedUrls(xml: String): List<String> {
    val doc = Jsoup.parse(xml, "", Parser.xmlParser())
    val urls = LinkedHashSet<String>()
    for (outline in doc.select("outline")) {
        val raw = outline.attr("xmlUrl").ifBlank { outline.attr("xmlurl") }.trim()
        val safe = httpsUri(raw)?.toASCIIString()
        if (safe != null) urls.add(safe)
    }
    return urls.toList()
}

internal fun buildOpml(sources: List<Subscription>): String = buildString {
    appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
    appendLine("""<opml version="2.0">""")
    appendLine("  <head><title>KinPage Subscriptions</title></head>")
    appendLine("  <body>")
    for (source in sources) {
        val title = xmlEscape(source.title.ifBlank { source.url })
        val url = xmlEscape(source.url)
        appendLine("""    <outline type="rss" text="$title" title="$title" xmlUrl="$url" />""")
    }
    appendLine("  </body>")
    appendLine("</opml>")
}

private fun xmlEscape(value: String): String = value
    .replace("&", "&amp;")
    .replace("\"", "&quot;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")
    .replace("'", "&apos;")
