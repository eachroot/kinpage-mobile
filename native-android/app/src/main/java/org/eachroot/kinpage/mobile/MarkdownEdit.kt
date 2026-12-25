package org.eachroot.kinpage.mobile

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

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
