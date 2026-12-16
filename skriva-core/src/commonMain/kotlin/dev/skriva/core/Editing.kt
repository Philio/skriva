package dev.skriva.core

fun EditorValue.commitText(text: String, newCursorPosition: Int = 1): EditorValue {
    if (anchor != null) return deleteSelection().commitText(text, newCursorPosition)
    if ('\n' !in text || focusedBlock is CodeBlock) {
        return commitLine(text, newCursorPosition)
    }
    val lines = text.split('\n')
    val first = commitLine(lines.first(), 1).let { if (lines.first().isEmpty()) it.copy(storedMarks = storedMarks) else it }
    return lines.drop(1).fold(first) { value, line ->
        if (line.isEmpty()) value.enter() else value.enter().commitLine(line, 1)
    }
}

fun EditorValue.setComposingText(text: String, newCursorPosition: Int = 1): EditorValue {
    if (anchor != null) return deleteSelection().setComposingText(text, newCursorPosition)
    val range = composition ?: selection
    val cursor = cursorAfter(range.min, text.length, newCursorPosition)
    return replaceInFocus(range.min, range.max, text, storedMarks)
        .withSelection(cursor, cursor)
        .copy(composition = if (text.isEmpty()) null else TextRegion(range.min, range.min + text.length))
}

fun EditorValue.setComposingRegion(start: Int, end: Int): EditorValue {
    val length = focusedBlock.content.length
    val region = TextRegion(start.coerceIn(0, length), end.coerceIn(0, length))
    return copy(composition = if (region.collapsed) null else TextRegion(region.min, region.max))
}

fun EditorValue.finishComposingText(): EditorValue = copy(composition = null)

fun EditorValue.setSelection(start: Int, end: Int): EditorValue = withSelection(start, end)

fun EditorValue.deleteSurroundingText(lengthBeforeCursor: Int, lengthAfterCursor: Int): EditorValue {
    if (anchor != null) return deleteSelection()
    val length = focusedBlock.content.length
    val afterEnd = (selection.max + lengthAfterCursor).coerceAtMost(length)
    val beforeStart = (selection.min - lengthBeforeCursor).coerceAtLeast(0)
    val removedBefore = selection.min - beforeStart
    val trimmed = replaceInFocus(selection.max, afterEnd, "")
        .replaceInFocus(beforeStart, selection.min, "")
        .copy(
            selection = TextRegion(selection.start - removedBefore, selection.end - removedBefore),
            composition = null,
            storedMarks = null,
        )
    val atBlockStart = selection.collapsed && selection.start == 0 && lengthBeforeCursor > 0
    return if (atBlockStart) trimmed.backspaceAtBlockStart() else trimmed
}

fun EditorValue.deleteSurroundingTextInCodePoints(lengthBeforeCursor: Int, lengthAfterCursor: Int): EditorValue {
    if (anchor != null) return deleteSelection()
    val text = focusedBlock.content.text
    val before = if (selection.min == 0) lengthBeforeCursor else text.charsBefore(selection.min, lengthBeforeCursor)
    return deleteSurroundingText(before, text.charsAfter(selection.max, lengthAfterCursor))
}

fun EditorValue.focusAt(id: BlockId, offset: Int): EditorValue {
    val path = document.pathOf(id) ?: return this
    val block = document.blockAt(path) as? TextBlock ?: return this
    return EditorValue(document, id, TextRegion.caret(offset.coerceIn(0, block.content.length)))
}

fun EditorValue.moveCaretLeft(): EditorValue {
    selectionBounds?.let { (from, _) -> return focusAt(from.block, from.offset) }
    val offset = when {
        !selection.collapsed -> selection.min
        selection.start > 0 -> selection.start - focusedBlock.content.text.charsBefore(selection.start, 1)
        else -> return neighbourTextBlock(-1)?.let { focusAt(it.id, it.content.length) } ?: copy(composition = null)
    }
    return focusAt(focus, offset)
}

fun EditorValue.moveCaretRight(): EditorValue {
    selectionBounds?.let { (_, to) -> return focusAt(to.block, to.offset) }
    val text = focusedBlock.content.text
    val offset = when {
        !selection.collapsed -> selection.max
        selection.start < text.length -> selection.start + text.charsAfter(selection.start, 1)
        else -> return neighbourTextBlock(1)?.let { focusAt(it.id, 0) } ?: copy(composition = null)
    }
    return focusAt(focus, offset)
}

val EditorValue.focusedBlock: TextBlock
    get() = document.blockAt(focusPath) as TextBlock

internal val EditorValue.focusPath: Path
    get() = document.pathOf(focus) ?: error("Focus $focus is not in the document")

internal fun EditorValue.commitLine(text: String, newCursorPosition: Int): EditorValue {
    val range = composition ?: selection
    val cursor = cursorAfter(range.min, text.length, newCursorPosition)
    return replaceInFocus(range.min, range.max, text, storedMarks)
        .withSelection(cursor, cursor)
        .copy(composition = null)
}

internal fun EditorValue.replaceFocused(block: Block): EditorValue =
    copy(document = document.replace(focusPath) { listOf(block) })

private fun EditorValue.neighbourTextBlock(step: Int): TextBlock? {
    val blocks = document.textBlocks()
    return blocks.getOrNull(blocks.indexOfFirst { it.id == focus } + step)
}

private fun EditorValue.replaceInFocus(start: Int, end: Int, text: String, marks: Set<Mark>? = null): EditorValue {
    val block = focusedBlock
    return replaceFocused(block.withContent(block.content.replace(start, end, text, marks)))
}

private fun EditorValue.withSelection(start: Int, end: Int): EditorValue {
    val length = focusedBlock.content.length
    return copy(selection = TextRegion(start.coerceIn(0, length), end.coerceIn(0, length)), storedMarks = null, anchor = null)
}

private fun cursorAfter(start: Int, length: Int, newCursorPosition: Int): Int =
    if (newCursorPosition > 0) start + length + newCursorPosition - 1 else start + newCursorPosition

private fun String.charsBefore(index: Int, codePoints: Int): Int {
    var position = index
    repeat(codePoints) {
        if (position == 0) return index - position
        position -= if (position >= 2 && this[position - 1].isLowSurrogate() && this[position - 2].isHighSurrogate()) 2 else 1
    }
    return index - position
}

private fun String.charsAfter(index: Int, codePoints: Int): Int {
    var position = index
    repeat(codePoints) {
        if (position == length) return position - index
        position += if (position + 1 < length && this[position].isHighSurrogate() && this[position + 1].isLowSurrogate()) 2 else 1
    }
    return position - index
}

val EditorValue.hasBlockBefore: Boolean
    get() = document.blocks.firstOrNull()?.firstLeaf()?.id != focus

private fun Block.firstLeaf(): Block = (this as? ContainerBlock)?.children?.firstOrNull()?.firstLeaf() ?: this
