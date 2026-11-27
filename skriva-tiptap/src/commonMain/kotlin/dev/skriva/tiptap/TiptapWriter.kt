package dev.skriva.tiptap

import dev.skriva.core.Block
import dev.skriva.core.BlockId
import dev.skriva.core.Blockquote
import dev.skriva.core.BulletList
import dev.skriva.core.CodeBlock
import dev.skriva.core.CustomBlock
import dev.skriva.core.Document
import dev.skriva.core.Heading
import dev.skriva.core.HorizontalRule
import dev.skriva.core.InlineContent
import dev.skriva.core.ListItem
import dev.skriva.core.Mark
import dev.skriva.core.OrderedList
import dev.skriva.core.Paragraph
import dev.skriva.core.TaskItem
import dev.skriva.core.TaskList
import dev.skriva.core.TextAlign
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

internal fun Document.toTiptap(): TiptapNode =
    TiptapNode("doc", content = blocks.ifEmpty { listOf(Paragraph(BlockId(1))) }.map { it.toTiptap() })

private fun Block.toTiptap(): TiptapNode = when (this) {
    is Paragraph -> TiptapNode("paragraph", attrs(align?.let { "textAlign" to it.json() }, style?.let { "style" to JsonPrimitive(it) }), content.textNodes())
    is Heading -> TiptapNode("heading", attrs("level" to JsonPrimitive(level), align?.let { "textAlign" to it.json() }), content.textNodes())
    is CodeBlock -> TiptapNode(
        "codeBlock",
        attrs(language?.let { "language" to JsonPrimitive(it) }),
        content.text.takeIf { it.isNotEmpty() }?.let { listOf(TiptapNode("text", text = it)) },
    )
    is HorizontalRule -> TiptapNode("horizontalRule")
    is CustomBlock -> TiptapNode(type, attrs(*attrs.map { (key, value) -> key to JsonPrimitive(value) }.toTypedArray()))
    is Blockquote -> TiptapNode("blockquote", content = children.map { it.toTiptap() })
    is BulletList -> TiptapNode("bulletList", content = children.map { it.toTiptap() })
    is OrderedList -> TiptapNode(
        "orderedList",
        attrs(start.takeIf { it != 1 }?.let { "start" to JsonPrimitive(it) }, type?.let { "type" to JsonPrimitive(it) }),
        children.map { it.toTiptap() },
    )
    is TaskList -> TiptapNode("taskList", content = children.map { it.toTiptap() })
    is ListItem -> TiptapNode("listItem", content = children.map { it.toTiptap() })
    is TaskItem -> TiptapNode("taskItem", attrs("checked" to JsonPrimitive(checked)), children.map { it.toTiptap() })
}

private fun attrs(vararg entries: Pair<String, JsonElement>?): JsonObject? =
    entries.filterNotNull().takeIf { it.isNotEmpty() }?.let { JsonObject(it.toMap()) }

private fun TextAlign.json(): JsonPrimitive = JsonPrimitive(name.lowercase())

private fun InlineContent.textNodes(): List<TiptapNode>? {
    if (text.isEmpty()) return null
    val cuts = (marks.flatMap { listOf(it.start, it.end) } + 0 + text.length).filter { it in 0..text.length }.distinct().sorted()
    return cuts.zipWithNext().filter { (start, end) -> start < end }.map { (start, end) ->
        val active = marks.filter { it.start <= start && it.end >= end }.map { it.mark }.sortedBy { it.rank }
        TiptapNode("text", marks = active.map { it.toTiptap() }.ifEmpty { null }, text = text.substring(start, end))
    }
}

private val Mark.rank: Int
    get() = when (this) {
        is Mark.Link -> 0
        is Mark.TextStyle -> 1
        Mark.Bold -> 2
        Mark.Code -> 3
        Mark.Italic -> 4
        Mark.Strike -> 5
        Mark.Underline -> 6
    }

private fun Mark.toTiptap(): TiptapMark = when (this) {
    Mark.Bold -> TiptapMark("bold")
    Mark.Italic -> TiptapMark("italic")
    Mark.Underline -> TiptapMark("underline")
    Mark.Strike -> TiptapMark("strike")
    Mark.Code -> TiptapMark("code")
    is Mark.Link -> TiptapMark("link", attrs("href" to JsonPrimitive(href), "target" to JsonPrimitive(target), "rel" to JsonPrimitive(rel)))
    is Mark.TextStyle -> TiptapMark(
        "textStyle",
        attrs(
            color?.let { "color" to JsonPrimitive(it) },
            backgroundColor?.let { "backgroundColor" to JsonPrimitive(it) },
            font?.let { "fontFamily" to JsonPrimitive(it) },
        ),
    )
}
