package org.eachroot.kinpage.mobile

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.sp

internal enum class MarkdownTool {
    Heading, Bold, Italic, Quote, Bullet, Code, Link,
}

internal fun applyMarkdownTool(value: TextFieldValue, tool: MarkdownTool): TextFieldValue {
    val text = value.text
    val start = value.selection.min.coerceIn(0, text.length)
    val end = value.selection.max.coerceIn(start, text.length)
    val selected = text.substring(start, end)

    return when (tool) {
        MarkdownTool.Heading -> prefixCurrentLine(text, start, end, "## ")
        MarkdownTool.Quote -> prefixCurrentLine(text, start, end, "> ")
        MarkdownTool.Bullet -> prefixCurrentLine(text, start, end, "- ")
        MarkdownTool.Bold -> wrapSelection(text, start, end, selected, "**", "**")
        MarkdownTool.Italic -> wrapSelection(text, start, end, selected, "*", "*")
        MarkdownTool.Code -> {
            if (selected.contains('\n')) {
                wrapSelection(text, start, end, selected, "```\n", "\n```")
            } else {
                wrapSelection(text, start, end, selected, "`", "`")
            }
        }
        MarkdownTool.Link -> {
            val label = selected.ifEmpty { "链接文字" }
            val replacement = "[$label](https://)"
            val next = text.substring(0, start) + replacement + text.substring(end)
            val urlStart = start + label.length + 3
            val urlEnd = urlStart + "https://".length
            TextFieldValue(next, TextRange(urlStart, urlEnd))
        }
    }
}

private fun wrapSelection(
    text: String,
    start: Int,
    end: Int,
    selected: String,
    prefix: String,
    suffix: String,
): TextFieldValue {
    val next = text.substring(0, start) + prefix + selected + suffix + text.substring(end)
    val cursorStart = start + prefix.length
    val cursorEnd = cursorStart + selected.length
    return TextFieldValue(next, TextRange(cursorStart, cursorEnd))
}

private fun prefixCurrentLine(text: String, start: Int, end: Int, prefix: String): TextFieldValue {
    val lineStart = text.lastIndexOf('\n', (start - 1).coerceAtLeast(0)).let { if (it == -1) 0 else it + 1 }
    val next = text.substring(0, lineStart) + prefix + text.substring(lineStart)
    return TextFieldValue(next, TextRange(start + prefix.length, end + prefix.length))
}

internal class TextHistory(initial: String, private val limit: Int = 50) {
    private val undoStack = ArrayDeque<String>()
    private val redoStack = ArrayDeque<String>()
    private var current: String = initial

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun record(next: String) {
        if (next == current) return
        undoStack.addLast(current)
        if (undoStack.size > limit) undoStack.removeFirst()
        redoStack.clear()
        current = next
    }

    fun undo(): String? {
        if (undoStack.isEmpty()) return null
        redoStack.addLast(current)
        current = undoStack.removeLast()
        return current
    }

    fun redo(): String? {
        if (redoStack.isEmpty()) return null
        undoStack.addLast(current)
        current = redoStack.removeLast()
        return current
    }
}

private val InlineBoldRegex = Regex("""(\*\*)(.+?)(\*\*)""")
private val InlineItalicRegex = Regex("""(?<!\*)(\*)([^*]+?)(\*)(?!\*)""")
private val InlineCodeRegex = Regex("""(`)([^`\n]+?)(`)""")

/**
 * Bear-style live Markdown highlighter (1:1 character offset via OffsetMapping.Identity)
 * so headings, quotes, lists, bold, italic, and inline code render richly while typing
 * without breaking cursor movement or CJK IME composition.
 */
internal class LiveMarkdownVisualTransformation(
    private val mutedColor: Color,
    private val accentColor: Color,
    private val codeBg: Color,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty()) return TransformedText(text, OffsetMapping.Identity)
        val builder = AnnotatedString.Builder(raw)
        val syntaxStyle = SpanStyle(color = mutedColor.copy(alpha = 0.55f), fontWeight = FontWeight.Normal)

        var lineStart = 0
        while (lineStart <= raw.length) {
            val nl = raw.indexOf('\n', lineStart)
            val lineEnd = if (nl == -1) raw.length else nl
            val line = raw.substring(lineStart, lineEnd)

            when {
                line.startsWith("### ") -> {
                    builder.addStyle(syntaxStyle, lineStart, lineStart + 4)
                    builder.addStyle(
                        SpanStyle(fontFamily = FontFamily.Serif, fontSize = 18.sp, fontWeight = FontWeight.Bold),
                        lineStart + 4,
                        lineEnd,
                    )
                }
                line.startsWith("## ") -> {
                    builder.addStyle(syntaxStyle, lineStart, lineStart + 3)
                    builder.addStyle(
                        SpanStyle(fontFamily = FontFamily.Serif, fontSize = 20.sp, fontWeight = FontWeight.Bold),
                        lineStart + 3,
                        lineEnd,
                    )
                }
                line.startsWith("# ") -> {
                    builder.addStyle(syntaxStyle, lineStart, lineStart + 2)
                    builder.addStyle(
                        SpanStyle(fontFamily = FontFamily.Serif, fontSize = 22.sp, fontWeight = FontWeight.Bold),
                        lineStart + 2,
                        lineEnd,
                    )
                }
                line.startsWith("> ") -> {
                    builder.addStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold), lineStart, lineStart + 2)
                    builder.addStyle(SpanStyle(color = mutedColor, fontStyle = FontStyle.Italic), lineStart + 2, lineEnd)
                }
                line.startsWith("- ") || line.startsWith("* ") -> {
                    builder.addStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold), lineStart, lineStart + 2)
                }
            }

            if (nl == -1) break
            lineStart = nl + 1
        }

        for (m in InlineBoldRegex.findAll(raw)) {
            val r = m.range
            builder.addStyle(syntaxStyle, r.first, r.first + 2)
            builder.addStyle(SpanStyle(fontWeight = FontWeight.Bold), r.first + 2, r.last - 1)
            builder.addStyle(syntaxStyle, r.last - 1, r.last + 1)
        }
        for (m in InlineItalicRegex.findAll(raw)) {
            val r = m.range
            builder.addStyle(syntaxStyle, r.first, r.first + 1)
            builder.addStyle(SpanStyle(fontStyle = FontStyle.Italic), r.first + 1, r.last)
            builder.addStyle(syntaxStyle, r.last, r.last + 1)
        }
        for (m in InlineCodeRegex.findAll(raw)) {
            val r = m.range
            builder.addStyle(syntaxStyle, r.first, r.first + 1)
            builder.addStyle(
                SpanStyle(fontFamily = FontFamily.Monospace, fontSize = 14.5.sp, background = codeBg),
                r.first + 1,
                r.last,
            )
            builder.addStyle(syntaxStyle, r.last, r.last + 1)
        }

        return TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }
}
