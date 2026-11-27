package dev.skriva.core

fun EditorValue.toggleMark(mark: Mark): EditorValue {
    if (anchor != null) return toggleMarkAcrossBlocks(mark)
    val block = focusedBlock
    if (block is CodeBlock) return this
    if (selection.collapsed) {
        val current = activeMarks
        return copy(storedMarks = if (mark in current) current - mark else current + mark)
    }
    val content = block.content
    val updated = if (content.hasMark(selection.min, selection.max, mark)) {
        content.removeMark(selection.min, selection.max, mark)
    } else {
        content.addMark(selection.min, selection.max, mark)
    }
    return replaceFocused(block.withContent(updated))
}

val EditorValue.activeMarks: Set<Mark>
    get() {
        if (anchor != null) {
            return markableParts()
                .map { (block, region) -> block.content.marksCovering(region.min, region.max) }
                .reduceOrNull { shared, marks -> shared intersect marks } ?: emptySet()
        }
        val content = focusedBlock.content
        if (selection.collapsed) return storedMarks ?: content.marksAt(selection.start)
        return content.marks.filter { it.start <= selection.min && it.end >= selection.max }.map { it.mark }.toSet()
    }

fun EditorValue.clearFormatting(): EditorValue {
    if (anchor == null && selection.collapsed) return copy(storedMarks = activeMarks.filterIsInstance<Mark.Link>().toSet())
    val parts = if (anchor != null) markableParts() else listOf(focusedBlock to selection)
    val updated = parts.fold(document) { document, (block, region) ->
        val cleared = block.content.marks.map { it.mark }.filterNot { it is Mark.Link }.distinct()
            .fold(block.content) { content, mark -> content.removeMark(region.min, region.max, mark) }
        document.replace(document.pathOf(block.id)!!) { listOf(block.withContent(cleared)) }
    }
    return copy(document = updated)
}

fun EditorValue.setLink(href: String?): EditorValue {
    val parts = if (anchor != null) markableParts() else listOf(focusedBlock to selection).filter { (block, region) -> !region.collapsed && block !is CodeBlock }
    if (parts.isEmpty()) return this
    val updated = parts.fold(document) { document, (block, region) ->
        val unlinked = block.content.marks.map { it.mark }.filterIsInstance<Mark.Link>().distinct()
            .fold(block.content) { content, link -> content.removeMark(region.min, region.max, link) }
        val content = href?.let { unlinked.addMark(region.min, region.max, Mark.Link(it)) } ?: unlinked
        document.replace(document.pathOf(block.id)!!) { listOf(block.withContent(content)) }
    }
    return copy(document = updated)
}

fun EditorValue.insertLink(text: String, href: String): EditorValue {
    if (text.isEmpty()) return this
    val cleared = deleteSelection()
    val start = cleared.selection.min
    val typed = cleared.commitText(text)
    val block = typed.focusedBlock
    if (block is CodeBlock) return typed
    val end = start + text.length
    val unlinked = block.content.marks.map { it.mark }.filterIsInstance<Mark.Link>().distinct()
        .fold(block.content) { content, link -> content.removeMark(start, end, link) }
    return typed.replaceFocused(block.withContent(unlinked.addMark(start, end, Mark.Link(href))))
}

val EditorValue.link: String? get() = activeMarks.filterIsInstance<Mark.Link>().firstOrNull()?.href

fun EditorValue.setFont(font: String?): EditorValue = updateTextStyle { it.copy(font = font) }

fun EditorValue.setColor(color: String?): EditorValue = updateTextStyle { it.copy(color = color) }

fun EditorValue.setBackgroundColor(color: String?): EditorValue = updateTextStyle { it.copy(backgroundColor = color) }

val EditorValue.font: String? get() = sharedTextStyle { it.font }

val EditorValue.color: String? get() = sharedTextStyle { it.color }

val EditorValue.backgroundColor: String? get() = sharedTextStyle { it.backgroundColor }

private fun EditorValue.sharedTextStyle(read: (Mark.TextStyle) -> String?): String? {
    if (anchor == null && selection.collapsed) return activeMarks.filterIsInstance<Mark.TextStyle>().firstOrNull()?.let(read)
    val parts = if (anchor != null) markableParts() else listOf(focusedBlock to selection)
    return parts.flatMap { (block, region) -> block.content.textStylesIn(region.min, region.max).map { it?.let(read) } }
        .distinct()
        .singleOrNull()
}

private fun EditorValue.updateTextStyle(change: (Mark.TextStyle) -> Mark.TextStyle): EditorValue {
    if (anchor != null) {
        val updated = markableParts().fold(document) { document, (block, region) ->
            val content = block.content.updateTextStyle(region.min, region.max, change)
            document.replace(document.pathOf(block.id)!!) { listOf(block.withContent(content)) }
        }
        return copy(document = updated)
    }
    val block = focusedBlock
    if (block is CodeBlock) return this
    if (selection.collapsed) {
        val current = activeMarks
        val changed = change(current.filterIsInstance<Mark.TextStyle>().firstOrNull() ?: Mark.TextStyle())
        val others = current.filterNot { it is Mark.TextStyle }.toSet()
        return copy(storedMarks = if (changed.isEmpty) others else others + changed)
    }
    return replaceFocused(block.withContent(block.content.updateTextStyle(selection.min, selection.max, change)))
}

fun EditorValue.indentListItem(): EditorValue {
    val itemPath = nearestItemPath() ?: return this
    val index = itemPath.last()
    if (index == 0) return this
    val listPath = itemPath.dropLast(1)
    val list = document.blockAt(listPath) as ContainerBlock
    val item = list.children[index]
    val previous = list.children[index - 1] as ContainerBlock
    val nested = previous.children.lastOrNull() as? ContainerBlock
    val newPrevious = if (nested != null && nested.listKind == list.listKind) {
        previous.withChildren(previous.children.dropLast(1) + nested.withChildren(nested.children + item))
    } else {
        previous.withChildren(previous.children + list.nestedListOf(item, document.nextId()))
    }
    val children = list.children.take(index - 1) + newPrevious + list.children.drop(index + 1)
    return copy(document = document.replace(listPath) { listOf(list.withChildren(children)) })
}

fun EditorValue.outdentListItem(): EditorValue = nearestItemPath()?.let { liftItem(it) } ?: this

private fun EditorValue.toggleMarkAcrossBlocks(mark: Mark): EditorValue {
    val parts = markableParts()
    val marked = parts.all { (block, region) -> block.content.hasMark(region.min, region.max, mark) }
    val updated = parts.fold(document) { document, (block, region) ->
        val content = if (marked) {
            block.content.removeMark(region.min, region.max, mark)
        } else {
            block.content.addMark(region.min, region.max, mark)
        }
        document.replace(document.pathOf(block.id)!!) { listOf(block.withContent(content)) }
    }
    return copy(document = updated)
}

private fun EditorValue.markableParts(): List<Pair<TextBlock, TextRegion>> =
    selectedParts().filter { (block, region) -> block !is CodeBlock && !region.collapsed }

private fun InlineContent.marksCovering(start: Int, end: Int): Set<Mark> =
    marks.filter { it.start <= start && it.end >= end }.map { it.mark }.toSet()

private fun EditorValue.nearestItemPath(): Path? {
    val path = focusPath
    return (path.size - 1 downTo 1).map { path.take(it) }.firstOrNull { document.blockAt(it).isItem }
}

private fun ContainerBlock.nestedListOf(item: Block, id: BlockId): ContainerBlock = when (this) {
    is OrderedList -> OrderedList(id, listOf(item.asListItem()), type = type)
    else -> withChildren(listOf(item)).withId(id)
}
