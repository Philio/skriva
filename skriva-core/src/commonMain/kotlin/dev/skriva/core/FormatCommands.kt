package dev.skriva.core

sealed interface TextType {
    data object Paragraph : TextType
    data class Heading(val level: Int) : TextType
    data object Code : TextType
    data class Styled(val key: String) : TextType
}

enum class ListKind { Bullet, Ordered, Task }

fun EditorValue.setTextType(type: TextType): EditorValue {
    val path = focusPath
    val parent = document.parentOf(path)
    val staysParagraph = type == TextType.Paragraph || type is TextType.Styled
    if (!staysParagraph && path.last() == 0 && parent != null && parent.isItem) return this
    val block = focusedBlock
    val align = (block as? Paragraph)?.align ?: (block as? Heading)?.align
    val converted = when (type) {
        TextType.Paragraph -> Paragraph(block.id, block.content, align)
        is TextType.Heading -> Heading(block.id, type.level, block.content, align)
        TextType.Code -> CodeBlock(block.id, block.content.withoutMarks())
        is TextType.Styled -> Paragraph(block.id, block.content, align, type.key)
    }
    return replaceFocused(converted)
}

fun EditorValue.toggleBlockquote(): EditorValue {
    val path = focusPath
    if (document.parentOf(path) is Blockquote) return liftOutOfQuote(path)
    return replaceFocused(Blockquote(document.nextId(), listOf(focusedBlock)))
}

fun EditorValue.toggleList(kind: ListKind): EditorValue {
    val path = focusPath
    val parent = document.parentOf(path)
    if (parent != null && parent.isItem) {
        val itemPath = path.dropLast(1)
        val listPath = itemPath.dropLast(1)
        val list = document.blockAt(listPath) as ContainerBlock
        if (list.listKind == kind) return liftItem(itemPath)
        return copy(document = document.replace(listPath) { listOf(list.converted(kind)) })
    }
    val block = focusedBlock
    val paragraph = block as? Paragraph ?: Paragraph(block.id, block.content, (block as? Heading)?.align)
    val firstId = document.nextId().value
    val item = ListItem(BlockId(firstId), listOf(paragraph))
    val previousPath = path.dropLast(1) + (path.last() - 1)
    val previous = document.siblingsOf(path).getOrNull(path.last() - 1)
    val wrapped = if (previous is ContainerBlock && previous.listKind == kind) {
        document
            .replace(previousPath) { listOf(previous.withChildren(previous.children + item)) }
            .replace(path) { emptyList() }
    } else {
        document.replace(path) { listOf(BulletList(BlockId(firstId + 1), listOf(item)).converted(kind)) }
    }
    return copy(document = wrapped)
}

fun EditorValue.toggleTask(id: BlockId): EditorValue {
    val path = document.pathOf(id) ?: return this
    val item = document.blockAt(path) as? TaskItem ?: return this
    return copy(document = document.replace(path) { listOf(item.copy(checked = !item.checked)) })
}

fun EditorValue.insertHorizontalRule(): EditorValue = paste(Fragment(listOf(HorizontalRule(BlockId(0)))))

fun EditorValue.insertCustomBlock(type: String, attrs: Map<String, String>): EditorValue =
    paste(Fragment(listOf(CustomBlock(BlockId(0), type, attrs))))

fun EditorValue.removeCustomBlock(id: BlockId): EditorValue {
    val path = document.pathOf(id)?.takeIf { document.blockAt(it) is CustomBlock } ?: return this
    return copy(document = document.replace(path) { emptyList() }.removeEmptyContainers(path.dropLast(1)))
}

fun EditorValue.updateCustomBlock(id: BlockId, attrs: Map<String, String>): EditorValue {
    val path = document.pathOf(id) ?: return this
    val block = document.blockAt(path) as? CustomBlock ?: return this
    return copy(document = document.replace(path) { listOf(block.copy(attrs = attrs)) })
}

fun EditorValue.setAlign(align: TextAlign): EditorValue {
    val stored = align.takeUnless { it == TextAlign.Left }
    val aligned = selectedParts().mapNotNull { (block, _) ->
        when (block) {
            is Paragraph -> block.copy(align = stored)
            is Heading -> block.copy(align = stored)
            is CodeBlock -> null
        }
    }
    if (aligned.isEmpty()) return this
    val document = aligned.fold(document) { document, block ->
        document.pathOf(block.id)?.let { path -> document.replace(path) { listOf(block) } } ?: document
    }
    return copy(document = document)
}

val EditorValue.align: TextAlign
    get() = when (val block = focusedBlock) {
        is Paragraph -> block.align
        is Heading -> block.align
        is CodeBlock -> null
    } ?: TextAlign.Left

val EditorValue.textType: TextType
    get() = when (val block = focusedBlock) {
        is Paragraph -> block.style?.let(TextType::Styled) ?: TextType.Paragraph
        is Heading -> TextType.Heading(block.level)
        is CodeBlock -> TextType.Code
    }

val EditorValue.listKind: ListKind?
    get() = document.ancestorsOf(focusPath).lastOrNull { it.listKind != null }?.listKind

val EditorValue.inBlockquote: Boolean
    get() = document.ancestorsOf(focusPath).any { it is Blockquote }

private fun ContainerBlock.converted(kind: ListKind): ContainerBlock = when (kind) {
    ListKind.Bullet -> BulletList(id, children.map { it.asListItem() })
    ListKind.Ordered -> OrderedList(id, children.map { it.asListItem() }, (this as? OrderedList)?.start ?: 1, (this as? OrderedList)?.type)
    ListKind.Task -> TaskList(id, children.map { it.asTaskItem() })
}
