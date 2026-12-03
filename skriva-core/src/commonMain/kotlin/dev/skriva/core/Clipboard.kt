package dev.skriva.core

data class Fragment(val blocks: List<Block>) {
    val text: String get() = Document(blocks).textBlocks().joinToString("\n") { it.content.text }

    companion object {
        fun plainText(text: String): Fragment = Fragment(
            text.replace("\r\n", "\n").replace('\r', '\n').split('\n').mapIndexed { index, line ->
                Paragraph(BlockId(index + 1L), InlineContent(line))
            },
        )
    }
}

fun EditorValue.copySelection(): Fragment? {
    val (from, to) = selectionEnds()
    if (from == to) return null
    val leaves = document.leaves()
    val fromIndex = leaves.indexOfFirst { it.id == from.block }
    val toIndex = leaves.indexOfFirst { it.id == to.block }
    if (fromIndex < 0 || toIndex < fromIndex) return null
    val kept = leaves.subList(fromIndex, toIndex + 1).map { it.id }.toSet()
    fun Block.trimmed(): Block {
        if (this !is TextBlock) return this
        val start = if (id == from.block) from.offset else 0
        val end = if (id == to.block) to.offset else content.length
        return withContent(content.slice(start, end))
    }
    fun List<Block>.pruned(): List<Block> = mapNotNull { block ->
        when (block) {
            is ContainerBlock -> block.children.pruned().takeIf { it.isNotEmpty() }?.let { block.withChildren(it) }
            else -> block.takeIf { it.id in kept }?.trimmed()
        }
    }
    return Fragment(document.blocks.pruned())
}

fun EditorValue.cutSelection(): Pair<EditorValue, Fragment>? = copySelection()?.let { deleteSelection() to it }

fun EditorValue.paste(fragment: Fragment): EditorValue {
    val cleared = deleteSelection()
    val block = cleared.focusedBlock
    val caret = cleared.selection.min
    val content = block.content
    var next = cleared.document.nextId().value
    val pasted = Document(fragment.blocks.map { it.withFreshIds { BlockId(next++) } })
    val leaves = pasted.leaves()
    if (block is CodeBlock && leaves.none { it.isAtom }) {
        val text = fragment.text
        return cleared.replaceFocused(block.withContent(content.replace(caret, caret, text, emptySet())))
            .copy(selection = TextRegion.caret(caret + text.length), composition = null, storedMarks = null)
    }
    val first = leaves.firstOrNull() ?: return cleared
    val last = leaves.last()
    if (leaves.size == 1 && first is TextBlock) {
        val inserted = first.content
        return cleared.replaceFocused(block.withContent(content.slice(0, caret) + inserted + content.slice(caret, content.length)))
            .copy(selection = TextRegion.caret(caret + inserted.length), composition = null, storedMarks = null)
    }
    val blockPath = cleared.document.pathOf(block.id)!!
    if (content.length == 0 && cleared.document.parentOf(blockPath)?.isItem != true) {
        val following = cleared.document.siblingsOf(blockPath).getOrNull(blockPath.last() + 1) as? TextBlock
        val landing = when {
            last is TextBlock -> Position(last.id, last.content.length)
            following != null -> Position(following.id, 0)
            else -> Position(block.id, 0)
        }
        val trailing = block.takeIf { last !is TextBlock && following == null }
        val document = cleared.document.replace(blockPath) { pasted.blocks + listOfNotNull(trailing) }.repaired()
        return EditorValue(document, landing.block, TextRegion.caret(landing.offset))
    }
    val before = content.slice(0, caret)
    val after = content.slice(caret, content.length)
    var body = pasted
    val head = if (first is TextBlock) {
        val firstPath = body.pathOf(first.id)!!
        body = body.replace(firstPath) { emptyList() }.removeEmptyContainers(firstPath.dropLast(1))
        block.withContent(before + first.content)
    } else {
        block.withContent(before).takeIf { before.length > 0 }
    }
    val tail = when {
        last is TextBlock -> null
        head == null -> block.withContent(after)
        else -> block.continuation(BlockId(next++), after)
    }
    val landing = if (last is TextBlock) {
        body = body.replace(body.pathOf(last.id)!!) { listOf(last.withContent(last.content + after)) }
        Position(last.id, last.content.length)
    } else {
        Position(tail!!.id, 0)
    }
    val document = cleared.document.replace(cleared.document.pathOf(block.id)!!) { listOfNotNull(head) + body.blocks + listOfNotNull(tail) }.repaired()
    return EditorValue(document, landing.block, TextRegion.caret(landing.offset))
}

private fun Block.withFreshIds(next: () -> BlockId): Block = when (this) {
    is Paragraph -> copy(id = next())
    is Heading -> copy(id = next())
    is CodeBlock -> copy(id = next())
    is HorizontalRule -> copy(id = next())
    is CustomBlock -> copy(id = next())
    is ContainerBlock -> withId(next()).withChildren(children.map { it.withFreshIds(next) })
}
