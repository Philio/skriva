package dev.skriva.protobuf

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

private val DefaultLink = Mark.Link("")

internal fun Document.toData(): DocumentData = DocumentData(blocks.map { it.toData() })

private fun Block.toData(): BlockData = when (this) {
    is Paragraph -> BlockData(BlockKind.Paragraph, content.text, content.toData(), align = align.toData(), style = style)
    is Heading -> BlockData(BlockKind.Heading, content.text, content.toData(), level = level, align = align.toData())
    is CodeBlock -> BlockData(BlockKind.CodeBlock, content.text, content.toData(), language = language)
    is HorizontalRule -> BlockData(BlockKind.HorizontalRule)
    is CustomBlock -> BlockData(BlockKind.Custom, type = type, attrs = attrs)
    is Blockquote -> BlockData(BlockKind.Blockquote, blocks = children.map { it.toData() })
    is BulletList -> BlockData(BlockKind.BulletList, blocks = children.map { it.toData() })
    is OrderedList -> BlockData(
        BlockKind.OrderedList,
        blocks = children.map { it.toData() },
        start = start.takeIf { it != 1 },
        numbering = type,
    )
    is TaskList -> BlockData(BlockKind.TaskList, blocks = children.map { it.toData() })
    is ListItem -> BlockData(BlockKind.ListItem, blocks = children.map { it.toData() })
    is TaskItem -> BlockData(BlockKind.TaskItem, blocks = children.map { it.toData() }, checked = checked)
}

private fun TextAlign?.toData(): Int = when (this) {
    null -> Align.None
    TextAlign.Left -> Align.Left
    TextAlign.Center -> Align.Center
    TextAlign.Right -> Align.Right
    TextAlign.Justify -> Align.Justify
}

private fun InlineContent.toData(): List<MarkData> = marks.map { range ->
    when (val mark = range.mark) {
        Mark.Bold -> MarkData(MarkKind.Bold, range.start, range.end)
        Mark.Italic -> MarkData(MarkKind.Italic, range.start, range.end)
        Mark.Underline -> MarkData(MarkKind.Underline, range.start, range.end)
        Mark.Strike -> MarkData(MarkKind.Strike, range.start, range.end)
        Mark.Code -> MarkData(MarkKind.Code, range.start, range.end)
        is Mark.Link -> MarkData(
            MarkKind.Link,
            range.start,
            range.end,
            href = mark.href,
            target = mark.target.unlessDefault(DefaultLink.target),
            rel = mark.rel.unlessDefault(DefaultLink.rel),
        )
        is Mark.TextStyle -> MarkData(
            MarkKind.TextStyle,
            range.start,
            range.end,
            color = mark.color,
            backgroundColor = mark.backgroundColor,
            font = mark.font,
        )
    }
}

private fun String?.unlessDefault(default: String?): StringValue? = if (this == default) null else StringValue(this)

internal class DocumentReader {
    private var lastId = 0L

    fun read(data: DocumentData): Document = Document(blocks(data.blocks))

    private fun id() = BlockId(++lastId)

    private fun blocks(data: List<BlockData>): List<Block> = data.flatMap(::block)

    private fun block(data: BlockData): List<Block> = when (data.kind) {
        BlockKind.Paragraph -> listOf(Paragraph(id(), content(data), align(data.align), data.style))
        BlockKind.Heading -> listOf(Heading(id(), (data.level ?: 1).coerceIn(1, 6), content(data), align(data.align)))
        BlockKind.CodeBlock -> listOf(CodeBlock(id(), content(data), data.language))
        BlockKind.HorizontalRule -> listOf(HorizontalRule(id()))
        BlockKind.Custom -> data.type?.let { listOf(CustomBlock(id(), it, data.attrs)) }.orEmpty()
        BlockKind.Blockquote -> {
            val id = id()
            blocks(data.blocks).takeIf { it.isNotEmpty() }?.let { listOf(Blockquote(id, it)) }.orEmpty()
        }
        BlockKind.BulletList -> list(data) { id, items -> BulletList(id, items.map { (itemId, blocks) -> ListItem(itemId, blocks) }) }
        BlockKind.OrderedList -> list(data) { id, items ->
            OrderedList(id, items.map { (itemId, blocks) -> ListItem(itemId, blocks) }, data.start ?: 1, data.numbering)
        }
        BlockKind.TaskList -> {
            val checked = data.blocks.map { it.checked }
            list(data) { id, items -> TaskList(id, items.mapIndexed { index, (itemId, blocks) -> TaskItem(itemId, blocks, checked[index]) }) }
        }
        BlockKind.ListItem, BlockKind.TaskItem -> blocks(data.blocks)
        else -> when {
            data.blocks.isNotEmpty() -> blocks(data.blocks)
            data.text.isNotEmpty() -> listOf(Paragraph(id(), content(data)))
            else -> emptyList()
        }
    }

    private fun list(data: BlockData, build: (BlockId, List<Pair<BlockId, List<Block>>>) -> Block): List<Block> {
        if (data.blocks.isEmpty()) return emptyList()
        val id = id()
        val items = data.blocks.map { item ->
            val itemId = id()
            val blocks = if (item.kind == BlockKind.ListItem || item.kind == BlockKind.TaskItem) blocks(item.blocks) else block(item)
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

    private fun align(value: Int): TextAlign? = when (value) {
        Align.Left -> TextAlign.Left
        Align.Center -> TextAlign.Center
        Align.Right -> TextAlign.Right
        Align.Justify -> TextAlign.Justify
        else -> null
    }

    private fun MarkData.toMark(): Mark? = when (kind) {
        MarkKind.Bold -> Mark.Bold
        MarkKind.Italic -> Mark.Italic
        MarkKind.Underline -> Mark.Underline
        MarkKind.Strike -> Mark.Strike
        MarkKind.Code -> Mark.Code
        MarkKind.Link -> href?.let { Mark.Link(it, target.orDefault(DefaultLink.target), rel.orDefault(DefaultLink.rel)) }
        MarkKind.TextStyle -> Mark.TextStyle(color, backgroundColor, font).takeIf { color != null || backgroundColor != null || font != null }
        else -> null
    }

    private fun StringValue?.orDefault(default: String?): String? = if (this == null) default else value
}
