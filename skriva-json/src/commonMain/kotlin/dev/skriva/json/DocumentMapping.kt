package dev.skriva.json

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

internal fun Document.toData(): DocumentData = DocumentData(blocks.map { it.toData() })

private fun Block.toData(): BlockData = when (this) {
    is Paragraph -> BlockData("paragraph", text = content.text, marks = content.toData(), align = align?.toData(), style = style)
    is Heading -> BlockData("heading", level = level, text = content.text, marks = content.toData(), align = align?.toData())
    is CodeBlock -> BlockData("codeBlock", text = content.text, marks = content.toData(), language = language)
    is HorizontalRule -> BlockData("horizontalRule")
    is CustomBlock -> BlockData(type, attrs = attrs)
    is Blockquote -> BlockData("blockquote", blocks = children.map { it.toData() })
    is BulletList -> BlockData("bulletList", blocks = children.map { it.toData() })
    is OrderedList -> BlockData("orderedList", start = start.takeIf { it != 1 }, numbering = type, blocks = children.map { it.toData() })
    is TaskList -> BlockData("taskList", blocks = children.map { it.toData() })
    is ListItem -> BlockData("listItem", blocks = children.map { it.toData() })
    is TaskItem -> BlockData("taskItem", checked = checked, blocks = children.map { it.toData() })
}

private fun TextAlign.toData(): String = name.lowercase()

private fun InlineContent.toData(): List<MarkData> = marks.map { range ->
    when (val mark = range.mark) {
        Mark.Bold -> MarkData("bold", range.start, range.end)
        Mark.Italic -> MarkData("italic", range.start, range.end)
        Mark.Underline -> MarkData("underline", range.start, range.end)
        Mark.Strike -> MarkData("strike", range.start, range.end)
        Mark.Code -> MarkData("code", range.start, range.end)
        is Mark.Link -> MarkData("link", range.start, range.end, href = mark.href, target = mark.target, rel = mark.rel)
        is Mark.TextStyle -> MarkData(
            "textStyle",
            range.start,
            range.end,
            color = mark.color,
            backgroundColor = mark.backgroundColor,
            font = mark.font,
        )
    }
}

internal class DocumentReader {
    private var lastId = 0L

    fun read(data: DocumentData): Document = Document(blocks(data.blocks))

    private fun id() = BlockId(++lastId)

    private fun blocks(data: List<BlockData>): List<Block> = data.flatMap(::block)

    private fun block(data: BlockData): List<Block> = when (data.type) {
        "paragraph" -> listOf(Paragraph(id(), content(data), align(data.align), data.style))
        "heading" -> listOf(Heading(id(), (data.level ?: 1).coerceIn(1, 6), content(data), align(data.align)))
        "codeBlock" -> listOf(CodeBlock(id(), content(data), data.language))
        "horizontalRule" -> listOf(HorizontalRule(id()))
        "blockquote" -> {
            val id = id()
            blocks(data.blocks).takeIf { it.isNotEmpty() }?.let { listOf(Blockquote(id, it)) }.orEmpty()
        }
        "bulletList" -> list(data) { id, items -> BulletList(id, items.map { (itemId, blocks) -> ListItem(itemId, blocks) }) }
        "orderedList" -> list(data) { id, items ->
            OrderedList(id, items.map { (itemId, blocks) -> ListItem(itemId, blocks) }, data.start ?: 1, data.numbering)
        }
        "taskList" -> {
            val checked = data.blocks.map { it.checked }
            list(data) { id, items -> TaskList(id, items.mapIndexed { index, (itemId, blocks) -> TaskItem(itemId, blocks, checked[index]) }) }
        }
        "listItem", "taskItem" -> blocks(data.blocks)
        else -> when {
            data.blocks.isNotEmpty() -> blocks(data.blocks)
            data.text.isNotEmpty() -> listOf(Paragraph(id(), content(data)))
            else -> listOf(CustomBlock(id(), data.type, data.attrs))
        }
    }

    private fun list(data: BlockData, build: (BlockId, List<Pair<BlockId, List<Block>>>) -> Block): List<Block> {
        if (data.blocks.isEmpty()) return emptyList()
        val id = id()
        val items = data.blocks.map { item ->
            val itemId = id()
            val blocks = if (item.type == "listItem" || item.type == "taskItem") blocks(item.blocks) else block(item)
            itemId to if (blocks.firstOrNull() is Paragraph) blocks else listOf(Paragraph(id())) + blocks
        }
        return listOf(build(id, items))
    }

    private fun content(data: BlockData): InlineContent {
        val length = data.text.length
        return data.marks.fold(InlineContent(data.text)) { content, range ->
            val mark = range.toMark() ?: return@fold content
            content.addMark(range.start.coerceIn(0, length), range.end.coerceIn(0, length), mark)
        }
    }

    private fun align(value: String?): TextAlign? = TextAlign.entries.firstOrNull { it.name.equals(value, ignoreCase = true) }

    private fun MarkData.toMark(): Mark? = when (type) {
        "bold" -> Mark.Bold
        "italic" -> Mark.Italic
        "underline" -> Mark.Underline
        "strike" -> Mark.Strike
        "code" -> Mark.Code
        "link" -> href?.let { Mark.Link(it, target, rel) }
        "textStyle" -> Mark.TextStyle(color, backgroundColor, font).takeIf { color != null || backgroundColor != null || font != null }
        else -> null
    }
}

