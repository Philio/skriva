package dev.skriva.core

internal fun EditorValue.enter(): EditorValue {
    val path = focusPath
    val parent = document.parentOf(path)
    val empty = focusedBlock.content.length == 0
    if (parent != null && parent.isItem) {
        return if (empty && parent.children.size == 1) liftItem(path.dropLast(1)) else splitItem(path)
    }
    if (empty && parent is Blockquote) return liftOutOfQuote(path)
    return splitTextBlock(path)
}

internal fun EditorValue.backspaceAtBlockStart(): EditorValue {
    val path = focusPath
    val block = focusedBlock
    val parent = document.parentOf(path)
    val above = document.siblingsOf(path).getOrNull(path.last() - 1)
    if (block.isStyled && above is TextBlock && above.content.length == 0) {
        return copy(document = document.replace(path.dropLast(1) + (path.last() - 1)) { emptyList() })
    }
    if (block !is Paragraph) {
        val align = (block as? Heading)?.align
        return replaceFocused(Paragraph(block.id, block.content, align))
    }
    if (path.last() == 0 && parent != null && parent.isItem) return liftItem(path.dropLast(1))
    if (path.last() == 0 && parent is Blockquote) return liftOutOfQuote(path)
    if (document.siblingsOf(path).getOrNull(path.last() - 1)?.isAtom == true) {
        return copy(document = document.replace(path.dropLast(1) + (path.last() - 1)) { emptyList() })
    }
    val textBlocks = document.textBlocks()
    val previous = textBlocks.getOrNull(textBlocks.indexOfFirst { it.id == block.id } - 1) ?: return this
    val previousPath = document.pathOf(previous.id)!!
    val joined = document
        .replace(previousPath) { listOf(previous.withContent(previous.content + block.content)) }
        .replace(path) { emptyList() }
        .removeEmptyContainers(path.dropLast(1))
    return EditorValue(joined, previous.id, TextRegion.caret(previous.content.length))
}

internal fun EditorValue.liftItem(itemPath: Path): EditorValue {
    val listPath = itemPath.dropLast(1)
    val list = document.blockAt(listPath) as ContainerBlock
    val index = itemPath.last()
    val item = list.children[index] as ContainerBlock
    val before = list.children.take(index)
    val rest = list.children.drop(index + 1).let { after ->
        if (after.isEmpty()) emptyList() else listOf(list.withChildren(after).withId(document.nextId()))
    }
    val outer = document.parentOf(listPath)
    val lifted = if (outer != null && outer.isItem) {
        val outerItemPath = listPath.dropLast(1)
        val ownerList = document.blockAt(outerItemPath.dropLast(1))
        val kept = outer.withChildren(
            outer.children.take(listPath.last()) +
                listOfNotNull(list.withChildren(before).takeIf { before.isNotEmpty() }) +
                outer.children.drop(listPath.last() + 1),
        )
        val moved = item.withChildren(item.children + rest)
        val asOwnerItem = if (ownerList is TaskList) moved.asTaskItem() else moved.asListItem()
        document.replace(outerItemPath) { listOf(kept, asOwnerItem) }
    } else {
        document.replace(listPath) {
            listOfNotNull(list.withChildren(before).takeIf { before.isNotEmpty() }) + item.children + rest
        }
    }
    return copy(document = lifted)
}

internal fun EditorValue.liftOutOfQuote(path: Path): EditorValue {
    val quotePath = path.dropLast(1)
    val quote = document.blockAt(quotePath) as Blockquote
    val index = path.last()
    val before = quote.children.take(index)
    val after = quote.children.drop(index + 1)
    val lifted = document.replace(quotePath) {
        listOfNotNull(quote.copy(children = before).takeIf { before.isNotEmpty() }) +
            quote.children[index] +
            listOfNotNull(Blockquote(document.nextId(), after).takeIf { after.isNotEmpty() })
    }
    return copy(document = lifted)
}

private fun EditorValue.splitTextBlock(path: Path): EditorValue {
    val block = focusedBlock
    val caret = selection.min
    if (block.isStyled && caret == 0 && block.content.length > 0) {
        val above = block.continuation(id = document.nextId(), content = block.content.slice(0, 0))
        return EditorValue(
            document = document.replace(path) { listOf(above, block) },
            focus = block.id,
            selection = TextRegion.caret(0),
            storedMarks = keptMarks(),
        )
    }
    val (head, tail) = block.splitAt(caret = caret, tailId = document.nextId())
    return EditorValue(
        document = document.replace(path) { listOf(head, tail) },
        focus = tail.id,
        selection = TextRegion.caret(0),
        storedMarks = keptMarks(),
    )
}

private fun TextBlock.splitAt(caret: Int, tailId: BlockId): Pair<TextBlock, TextBlock> {
    val rest = content.slice(caret, content.length)
    if (!isStyled || caret == content.length) return withContent(content.slice(0, caret)) to continuation(id = tailId, content = rest)
    val head = if (caret == 0) continuation(id = id, content = content.slice(0, 0)) else withContent(content.slice(0, caret))
    return head to withContent(rest).withId(tailId)
}

private fun EditorValue.splitItem(path: Path): EditorValue {
    val itemPath = path.dropLast(1)
    val item = document.blockAt(itemPath) as ContainerBlock
    val index = path.last()
    val block = focusedBlock
    val caret = selection.min
    val firstId = document.nextId().value
    val (before, tail) = block.splitAt(caret = caret, tailId = BlockId(firstId + 1))
    val head = item.withChildren(item.children.take(index) + before)
    val newChildren = listOf(tail) + item.children.drop(index + 1)
    val newItem = if (item is TaskItem) TaskItem(BlockId(firstId), newChildren) else ListItem(BlockId(firstId), newChildren)
    return EditorValue(
        document = document.replace(itemPath) { listOf(head, newItem) },
        focus = tail.id,
        selection = TextRegion.caret(0),
        storedMarks = keptMarks(),
    )
}

private fun EditorValue.keptMarks(): Set<Mark>? =
    storedMarks ?: focusedBlock.content.marksAt(selection.min).takeIf { selection.min > 0 }
