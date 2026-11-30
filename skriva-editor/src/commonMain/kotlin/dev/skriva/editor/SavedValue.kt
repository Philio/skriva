package dev.skriva.editor

import dev.skriva.core.Block
import dev.skriva.core.BlockId
import dev.skriva.core.Blockquote
import dev.skriva.core.BulletList
import dev.skriva.core.CodeBlock
import dev.skriva.core.CustomBlock
import dev.skriva.core.Document
import dev.skriva.core.EditorValue
import dev.skriva.core.Heading
import dev.skriva.core.HorizontalRule
import dev.skriva.core.InlineContent
import dev.skriva.core.ListItem
import dev.skriva.core.Mark
import dev.skriva.core.MarkRange
import dev.skriva.core.OrderedList
import dev.skriva.core.Paragraph
import dev.skriva.core.Position
import dev.skriva.core.TaskItem
import dev.skriva.core.TaskList
import dev.skriva.core.TextAlign
import dev.skriva.core.TextRegion

internal fun EditorValue.saved(): List<Any?> = listOf(
    document.blocks.map { it.saved() },
    focus.value,
    selection.start,
    selection.end,
    storedMarks?.map { it.saved() },
    anchor?.let { listOf(it.block.value, it.offset) },
)

internal fun restoreValue(saved: List<*>): EditorValue = EditorValue(
    document = Document(saved.blocksAt(0)),
    focus = BlockId(saved[1] as Long),
    selection = TextRegion(saved[2] as Int, saved[3] as Int),
    storedMarks = (saved[4] as List<*>?)?.map { restoreMark(it as List<*>) }?.toSet(),
    anchor = (saved[5] as List<*>?)?.let { Position(BlockId(it[0] as Long), it[1] as Int) },
)

private fun Block.saved(): List<Any?> = when (this) {
    is Paragraph -> listOf("paragraph", id.value, content.saved(), align?.name, style)
    is Heading -> listOf("heading", id.value, content.saved(), align?.name, level)
    is CodeBlock -> listOf("code", id.value, content.saved(), language)
    is HorizontalRule -> listOf("rule", id.value)
    is CustomBlock -> listOf("custom", id.value, type, attrs.flatMap { listOf(it.key, it.value) })
    is Blockquote -> listOf("quote", id.value, children.map { it.saved() })
    is BulletList -> listOf("bullets", id.value, children.map { it.saved() })
    is OrderedList -> listOf("numbers", id.value, children.map { it.saved() }, start, type)
    is TaskList -> listOf("tasks", id.value, children.map { it.saved() })
    is ListItem -> listOf("item", id.value, children.map { it.saved() })
    is TaskItem -> listOf("task", id.value, children.map { it.saved() }, checked)
}

private fun restoreBlock(saved: List<*>): Block {
    val id = BlockId(saved[1] as Long)
    return when (val kind = saved[0]) {
        "paragraph" -> Paragraph(id, saved.contentAt(2), saved.alignAt(3), saved[4] as String?)
        "heading" -> Heading(id, saved[4] as Int, saved.contentAt(2), saved.alignAt(3))
        "code" -> CodeBlock(id, saved.contentAt(2), saved[3] as String?)
        "rule" -> HorizontalRule(id)
        "custom" -> CustomBlock(id, saved[2] as String, (saved[3] as List<*>).chunked(2) { it[0] as String to it[1] as String }.toMap())
        "quote" -> Blockquote(id, saved.blocksAt(2))
        "bullets" -> BulletList(id, saved.blocksAt(2))
        "numbers" -> OrderedList(id, saved.blocksAt(2), saved[3] as Int, saved[4] as String?)
        "tasks" -> TaskList(id, saved.blocksAt(2))
        "item" -> ListItem(id, saved.blocksAt(2))
        "task" -> TaskItem(id, saved.blocksAt(2), saved[3] as Boolean)
        else -> error("Unknown saved block $kind")
    }
}

private fun <T : Block> List<*>.blocksAt(index: Int): List<T> =
    (this[index] as List<*>).map {
        @Suppress("UNCHECKED_CAST")
        restoreBlock(it as List<*>) as T
    }

private fun List<*>.alignAt(index: Int): TextAlign? = (this[index] as String?)?.let { TextAlign.valueOf(it) }

private fun InlineContent.saved(): List<Any?> = listOf(text, marks.map { listOf(it.start, it.end, it.mark.saved()) })

private fun List<*>.contentAt(index: Int): InlineContent {
    val saved = this[index] as List<*>
    val marks = (saved[1] as List<*>).map {
        val range = it as List<*>
        MarkRange(range[0] as Int, range[1] as Int, restoreMark(range[2] as List<*>))
    }
    return InlineContent(saved[0] as String, marks)
}

private fun Mark.saved(): List<Any?> = when (this) {
    Mark.Bold -> listOf("bold")
    Mark.Italic -> listOf("italic")
    Mark.Underline -> listOf("underline")
    Mark.Strike -> listOf("strike")
    Mark.Code -> listOf("code")
    is Mark.Link -> listOf("link", href, target, rel)
    is Mark.TextStyle -> listOf("style", color, backgroundColor, font)
}

private fun restoreMark(saved: List<*>): Mark = when (val kind = saved[0]) {
    "bold" -> Mark.Bold
    "italic" -> Mark.Italic
    "underline" -> Mark.Underline
    "strike" -> Mark.Strike
    "code" -> Mark.Code
    "link" -> Mark.Link(saved[1] as String, saved[2] as String?, saved[3] as String?)
    "style" -> Mark.TextStyle(saved[1] as String?, saved[2] as String?, saved[3] as String?)
    else -> error("Unknown saved mark $kind")
}
