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
import dev.skriva.core.MarkRange
import dev.skriva.core.OrderedList
import dev.skriva.core.Paragraph
import dev.skriva.core.TaskItem
import dev.skriva.core.TaskList
import dev.skriva.core.TextAlign
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

internal class TiptapReader {
    private var lastId = 0L

    fun read(root: TiptapNode): Document = Document(block(root))

    private fun id() = BlockId(++lastId)

    private fun blocks(nodes: List<TiptapNode>): List<Block> = nodes.flatMap(::block)

    private fun block(node: TiptapNode): List<Block> {
        val attrs = node.attrs
        val content = node.content.orEmpty()
        return when (node.type) {
            "paragraph" -> lines(content) { id, inline -> Paragraph(id, inline, align(attrs), attrs.string("style")) }
            "heading" -> {
                val level = (attrs.int("level") ?: 1).coerceIn(1, 6)
                lines(content) { id, inline -> Heading(id, level, inline, align(attrs)) }
            }
            "codeBlock" -> {
                val code = content.joinToString("") { if (it.type == "hardBreak") "\n" else it.text.orEmpty() }
                listOf(CodeBlock(id(), InlineContent(code), attrs.string("language")))
            }
            "horizontalRule" -> listOf(HorizontalRule(id()))
            "blockquote" -> {
                val id = id()
                blocks(content).takeIf { it.isNotEmpty() }?.let { listOf(Blockquote(id, it)) }.orEmpty()
            }
            "bulletList" -> list(content) { id, items -> BulletList(id, items.map { ListItem(it.id, it.blocks) }) }
            "orderedList" -> list(content) { id, items ->
                OrderedList(id, items.map { ListItem(it.id, it.blocks) }, attrs.int("start") ?: 1, attrs.string("type"))
            }
            "taskList" -> list(content) { id, items -> TaskList(id, items.map { TaskItem(it.id, it.blocks, it.checked) }) }
            "doc", "listItem", "taskItem" -> blocks(content)
            "text" -> lines(listOf(node)) { id, inline -> Paragraph(id, inline) }
            "hardBreak" -> emptyList()
            else -> when {
                content.any { it.type == "text" || it.type == "hardBreak" || it.type in inlineText } -> lines(content) { id, inline -> Paragraph(id, inline) }
                content.isNotEmpty() -> blocks(content)
                else -> listOf(CustomBlock(id(), node.type, attrs.strings()))
            }
        }
    }

    private fun lines(content: List<TiptapNode>, make: (BlockId, InlineContent) -> Block): List<Block> {
        val blocks = mutableListOf<Block>()
        var line = Line()
        var afterBreak = false
        content.forEach { node ->
            when (node.type) {
                "text" -> line.append(node.text, node.marks)
                in inlineText -> line.append(inlineText.getValue(node.type)(node.attrs), node.marks)
                "hardBreak" -> {
                    blocks += make(id(), line.content())
                    line = Line()
                    afterBreak = true
                }
                else -> {
                    if (line.isNotEmpty) blocks += make(id(), line.content())
                    line = Line()
                    afterBreak = false
                    blocks += block(node)
                }
            }
        }
        if (line.isNotEmpty || !afterBreak && blocks.isEmpty()) blocks += make(id(), line.content())
        return blocks
    }

    private fun list(items: List<TiptapNode>, build: (BlockId, List<Item>) -> Block): List<Block> {
        if (items.isEmpty()) return emptyList()
        val id = id()
        val read = items.map { item ->
            val itemId = id()
            val blocks = if (item.type == "listItem" || item.type == "taskItem") blocks(item.content.orEmpty()) else block(item)
            Item(itemId, item.attrs.boolean("checked") ?: false, if (blocks.firstOrNull() is Paragraph) blocks else listOf(Paragraph(id())) + blocks)
        }
        return listOf(build(id, read))
    }

    private class Item(val id: BlockId, val checked: Boolean, val blocks: List<Block>)

    private fun align(attrs: JsonObject?): TextAlign? =
        attrs.string("textAlign")?.let { value -> TextAlign.entries.firstOrNull { it.name.equals(value, ignoreCase = true) } }
}

private class Line {
    private val text = StringBuilder()
    private val ranges = mutableListOf<MarkRange>()

    val isNotEmpty: Boolean get() = text.isNotEmpty()

    fun append(added: String?, marks: List<TiptapMark>?) {
        if (added.isNullOrEmpty()) return
        val start = text.length
        text.append(added)
        marksOf(marks.orEmpty()).forEach { ranges += MarkRange(start, text.length, it) }
    }

    fun content(): InlineContent = ranges.fold(InlineContent(text.toString())) { content, range -> content.addMark(range.start, range.end, range.mark) }
}

private val inlineText: Map<String, (JsonObject?) -> String?> = mapOf(
    "mention" to { attrs -> (attrs.string("label") ?: attrs.string("id"))?.let { (attrs.string("mentionSuggestionChar") ?: "@") + it } },
    "emoji" to { attrs -> attrs.string("name")?.let { ":$it:" } },
)

private fun marksOf(marks: List<TiptapMark>): List<Mark> {
    val result = mutableListOf<Mark>()
    var style = Mark.TextStyle()
    var highlight: String? = null
    marks.forEach { mark ->
        val attrs = mark.attrs
        when (mark.type) {
            "bold" -> result += Mark.Bold
            "italic" -> result += Mark.Italic
            "underline" -> result += Mark.Underline
            "strike" -> result += Mark.Strike
            "code" -> result += Mark.Code
            "link" -> attrs.string("href")?.let { href ->
                result += Mark.Link(href, attrs.optional("target", Mark.Link(href).target), attrs.optional("rel", Mark.Link(href).rel))
            }
            "textStyle" -> style = Mark.TextStyle(attrs.string("color"), attrs.string("backgroundColor"), attrs.string("fontFamily"))
            "highlight" -> highlight = attrs.string("color") ?: "#ffff00"
        }
    }
    if (style.backgroundColor == null && highlight != null) style = style.copy(backgroundColor = highlight)
    if (style.color != null || style.backgroundColor != null || style.font != null) result += style
    return result
}

private fun JsonObject?.string(key: String): String? = (this?.get(key) as? JsonPrimitive)?.contentOrNull

private fun JsonObject?.int(key: String): Int? = (this?.get(key) as? JsonPrimitive)?.intOrNull

private fun JsonObject?.boolean(key: String): Boolean? = (this?.get(key) as? JsonPrimitive)?.booleanOrNull

private fun JsonObject?.optional(key: String, default: String?): String? = when (val value = this?.get(key)) {
    null -> default
    is JsonNull -> null
    is JsonPrimitive -> value.content
    else -> default
}

private fun JsonObject?.strings(): Map<String, String> = this.orEmpty().mapNotNull { (key, value) ->
    when (value) {
        is JsonNull -> null
        is JsonPrimitive -> key to value.content
        else -> key to value.toString()
    }
}.toMap()
