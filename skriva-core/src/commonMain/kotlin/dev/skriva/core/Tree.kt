package dev.skriva.core

internal typealias Path = List<Int>

internal fun Document.blockAt(path: Path): Block = blocks.blockAt(path)

internal fun Document.pathOf(id: BlockId): Path? = blocks.pathOf(id)

internal fun Document.parentOf(path: Path): ContainerBlock? =
    if (path.size == 1) null else blockAt(path.dropLast(1)) as ContainerBlock

internal fun Document.siblingsOf(path: Path): List<Block> = parentOf(path)?.children ?: blocks

internal fun Document.ancestorsOf(path: Path): List<Block> = (1 until path.size).map { blockAt(path.take(it)) }

internal fun Document.replace(path: Path, replacement: (Block) -> List<Block>): Document =
    Document(blocks.replace(path, replacement))

internal fun Document.removeEmptyContainers(from: Path): Document {
    var document = this
    var path = from
    while (path.isNotEmpty() && (document.blockAt(path) as ContainerBlock).children.isEmpty()) {
        document = document.replace(path) { emptyList() }
        path = path.dropLast(1)
    }
    return document
}

fun Document.textBlocks(): List<TextBlock> = blocks.flatMap { it.textBlocks() }

fun Document.mapBlocks(transform: (Block) -> Block): Document = Document(blocks.map { it.mapped(transform) })

fun Document.customBlocks(): List<CustomBlock> = leaves().filterIsInstance<CustomBlock>()

internal val Block.isAtom: Boolean get() = this is HorizontalRule || this is CustomBlock

internal fun Document.leaves(): List<Block> = blocks.flatMap { it.leaves() }

internal fun Document.repaired(): Document {
    var next = nextId().value
    fun List<Block>.repair(): List<Block> = mapNotNull { block ->
        if (block !is ContainerBlock) return@mapNotNull block
        val children = block.children.repair()
        when {
            children.isEmpty() -> null
            block.isItem && children.first() !is Paragraph -> block.withChildren(listOf(Paragraph(BlockId(next++))) + children)
            else -> block.withChildren(children)
        }
    }
    return Document(blocks.repair())
}

private fun Block.leaves(): List<Block> = when (this) {
    is ContainerBlock -> children.flatMap { it.leaves() }
    else -> listOf(this)
}

internal fun Document.nextId(): BlockId = BlockId((blocks.maxOfOrNull { it.maxId() } ?: 0L) + 1)

internal fun ContainerBlock.withChildren(children: List<Block>): ContainerBlock = when (this) {
    is Blockquote -> copy(children = children)
    is BulletList -> copy(children = children.map { it.asListItem() })
    is OrderedList -> copy(children = children.map { it.asListItem() })
    is TaskList -> copy(children = children.map { it.asTaskItem() })
    is ListItem -> copy(children = children)
    is TaskItem -> copy(children = children)
}

internal fun ContainerBlock.withId(id: BlockId): ContainerBlock = when (this) {
    is Blockquote -> copy(id = id)
    is BulletList -> copy(id = id)
    is OrderedList -> copy(id = id)
    is TaskList -> copy(id = id)
    is ListItem -> copy(id = id)
    is TaskItem -> copy(id = id)
}

internal val Block.listKind: ListKind?
    get() = when (this) {
        is BulletList -> ListKind.Bullet
        is OrderedList -> ListKind.Ordered
        is TaskList -> ListKind.Task
        else -> null
    }

internal val Block.isItem: Boolean get() = this is ListItem || this is TaskItem

internal fun Block.asListItem(): ListItem = when (this) {
    is ListItem -> this
    is TaskItem -> ListItem(id, children)
    else -> error("$this is not a list item")
}

internal fun Block.asTaskItem(): TaskItem = when (this) {
    is TaskItem -> this
    is ListItem -> TaskItem(id, children)
    else -> error("$this is not a list item")
}

internal fun TextBlock.withContent(content: InlineContent): TextBlock = when (this) {
    is Paragraph -> copy(content = content)
    is Heading -> copy(content = content)
    is CodeBlock -> copy(content = content)
}

internal fun TextBlock.withId(id: BlockId): TextBlock = when (this) {
    is Paragraph -> copy(id = id)
    is Heading -> copy(id = id)
    is CodeBlock -> copy(id = id)
}

internal val TextBlock.isStyled: Boolean get() = continuation(id = id, content = content) != this

internal fun TextBlock.continuation(id: BlockId, content: InlineContent): TextBlock = when (this) {
    is Paragraph -> Paragraph(id, content, align)
    is Heading -> Paragraph(id, content, align)
    is CodeBlock -> CodeBlock(id, content, language)
}

private fun List<Block>.blockAt(path: Path): Block {
    val block = this[path.first()]
    return if (path.size == 1) block else (block as ContainerBlock).children.blockAt(path.drop(1))
}

private fun List<Block>.pathOf(id: BlockId): Path? {
    forEachIndexed { index, block ->
        if (block.id == id) return listOf(index)
        if (block is ContainerBlock) block.children.pathOf(id)?.let { return listOf(index) + it }
    }
    return null
}

private fun List<Block>.replace(path: Path, replacement: (Block) -> List<Block>): List<Block> {
    val index = path.first()
    val updated = if (path.size == 1) {
        replacement(this[index])
    } else {
        val container = this[index] as ContainerBlock
        listOf(container.withChildren(container.children.replace(path.drop(1), replacement)))
    }
    return take(index) + updated + drop(index + 1)
}

private fun Block.textBlocks(): List<TextBlock> = when (this) {
    is TextBlock -> listOf(this)
    is ContainerBlock -> children.flatMap { it.textBlocks() }
    is HorizontalRule, is CustomBlock -> emptyList()
}

private fun Block.mapped(transform: (Block) -> Block): Block =
    transform(if (this is ContainerBlock) withChildren(children.map { it.mapped(transform) }) else this)

private fun Block.maxId(): Long =
    maxOf(id.value, (this as? ContainerBlock)?.children?.maxOfOrNull { it.maxId() } ?: 0L)
