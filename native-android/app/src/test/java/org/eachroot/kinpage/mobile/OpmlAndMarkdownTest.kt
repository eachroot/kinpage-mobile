package org.eachroot.kinpage.mobile

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpmlAndMarkdownTest {
    @Test
    fun opmlRoundTripEscapesAndFiltersUnsafeSchemes() {
        val sources = listOf(
            Subscription("1", "A & B <Blog>", "https://example.org/feed.xml", 100L),
            Subscription("2", "Notes", "https://notes.example.org/rss.xml", 200L),
        )
        val xml = buildOpml(sources)
        assertTrue(xml.contains("A &amp; B &lt;Blog&gt;"))

        val parsed = parseOpmlFeedUrls(
            xml + """<outline xmlUrl="http://insecure.example.org/feed" /><outline xmlUrl="https://example.org/feed.xml" />""",
        )
        assertEquals(
            listOf("https://example.org/feed.xml", "https://notes.example.org/rss.xml"),
            parsed,
        )
    }

    @Test
    fun markdownToolsFormatSelectionAndLines() {
        val bold = applyMarkdownTool(TextFieldValue("hello world", TextRange(6, 11)), MarkdownTool.Bold)
        assertEquals("hello **world**", bold.text)
        assertEquals(TextRange(8, 13), bold.selection)

        val heading = applyMarkdownTool(TextFieldValue("first\nsecond", TextRange(8, 8)), MarkdownTool.Heading)
        assertEquals("first\n## second", heading.text)

        val link = applyMarkdownTool(TextFieldValue("see ", TextRange(4, 4)), MarkdownTool.Link)
        assertEquals("see [链接文字](https://)", link.text)

        val codeBlock = applyMarkdownTool(TextFieldValue("a\nb", TextRange(0, 3)), MarkdownTool.Code)
        assertEquals("```\na\nb\n```", codeBlock.text)
    }

    @Test
    fun textHistoryTracksUndoAndRedo() {
        val history = TextHistory("one")
        assertFalse(history.canUndo)
        assertFalse(history.canRedo)

        history.record("two")
        history.record("three")
        assertTrue(history.canUndo)
        assertEquals("two", history.undo())
        assertEquals("one", history.undo())
        assertNull(history.undo())
        assertTrue(history.canRedo)
        assertEquals("two", history.redo())

        history.record("branch")
        assertFalse(history.canRedo)
    }

    @Test
    fun feedHtmlAndRelativeImagesArePreserved() {
        val rss = """
            <rss version="2.0"><channel><title>Demo</title>
            <item>
                <guid>1</guid>
                <title>Photo Post</title>
                <link>https://puremix.ethna.me/2026-ai/</link>
                <description><![CDATA[<p>Intro text</p><p><img src="cover.webp" alt="Cover" /></p>]]></description>
            </item></channel></rss>
        """.trimIndent()
        val feed = parseFeed(rss, "https://puremix.ethna.me/rss.xml")!!
        val entry = feed.entries.single()
        assertEquals("markdown", entry.format)
        assertTrue(entry.body.contains("![Cover](https://puremix.ethna.me/2026-ai/cover.webp)"))
        assertEquals(
            "https://puremix.ethna.me/2026-ai/cover.webp",
            extractLeadImageUrl("![Cover](cover.webp)", "https://puremix.ethna.me/2026-ai/"),
        )
    }
}
