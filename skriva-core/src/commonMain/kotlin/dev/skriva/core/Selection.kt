package dev.skriva.core

fun EditorValue.selectRange(anchor: Position, head: Position): EditorValue {
    if (anchor.block == head.block) return focusAt(head.block, anchor.offset).setSelection(anchor.offset, head.offset)
    val headBlock = document.textBlocks().firstOrNull { it.id == head.block } ?: return this
    val length = headBlock.content.length
    val boundary = if (document.isBefore(anchor.block, head.block)) 0 else length
    return EditorValue(document, head.block, TextRegion(boundary, head.offset.coerceIn(0, length)), anchor = anchor)
}

fun EditorValue.selectAll(): EditorValue {
    val blocks = document.textBlocks()
    val first = blocks.firstOrNull() ?: return this
    val last = blocks.last()
    return selectRange(Position(first.id, 0), Position(last.id, last.content.length))
}

fun EditorValue.deleteSelection(): EditorValue {
    val (from, to) = selectionBounds ?: return commitLine("", 1)
    val leaves = document.leaves()
    val fromIndex = leaves.indexOfFirst { it.id == from.block }
    val toIndex = leaves.indexOfFirst { it.id == to.block }
    val fromBlock = leaves[fromIndex] as TextBlock
    val toBlock = leaves[toIndex] as TextBlock
    val joined = fromBlock.withContent(
        fromBlock.content.slice(0, from.offset) + toBlock.content.slice(to.offset, toBlock.content.length),
    )
    val removed = leaves.subList(fromIndex + 1, toIndex + 1)
    val document = removed
        .fold(document.replace(document.pathOf(fromBlock.id)!!) { listOf(joined) }) { document, leaf ->
            document.replace(document.pathOf(leaf.id)!!) { emptyList() }
        }
        .repaired()
    return EditorValue(document, fromBlock.id, TextRegion.caret(from.offset))
}

fun EditorValue.selectionIn(id: BlockId): TextRegion? {
    val (from, to) = selectionBounds ?: return selection.takeIf { id == focus }
    val blocks = document.textBlocks()
    val index = blocks.indexOfFirst { it.id == id }
    val fromIndex = blocks.indexOfFirst { it.id == from.block }
    val toIndex = blocks.indexOfFirst { it.id == to.block }
    if (index < fromIndex || index > toIndex) return null
    val start = if (index == fromIndex) from.offset else 0
    val end = if (index == toIndex) to.offset else blocks[index].content.length
    return TextRegion(start, end)
}

fun EditorValue.selectionEnds(): Pair<Position, Position> =
    selectionBounds ?: (Position(focus, selection.min) to Position(focus, selection.max))

val EditorValue.selectedText: String
    get() = selectedParts().joinToString("\n") { (block, region) -> block.content.text.substring(region.min, region.max) }

internal val EditorValue.selectionBounds: Pair<Position, Position>?
    get() {
        val anchor = anchor ?: return null
        val head = Position(focus, selection.end)
        return if (document.isBefore(anchor.block, head.block)) anchor to head else head to anchor
    }

internal fun EditorValue.selectedParts(): List<Pair<TextBlock, TextRegion>> =
    document.textBlocks().mapNotNull { block -> selectionIn(block.id)?.let { block to it } }

fun Document.isBefore(first: Position, second: Position): Boolean =
    if (first.block == second.block) first.offset < second.offset else isBefore(first.block, second.block)

private fun Document.isBefore(first: BlockId, second: BlockId): Boolean {
    val blocks = textBlocks()
    return blocks.indexOfFirst { it.id == first } < blocks.indexOfFirst { it.id == second }
}
