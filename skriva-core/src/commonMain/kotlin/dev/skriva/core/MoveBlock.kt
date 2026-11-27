package dev.skriva.core

fun EditorValue.moveBlock(id: BlockId, parent: BlockId?, index: Int): EditorValue {
    val fromPath = document.pathOf(id) ?: return this
    val parentPath = if (parent == null) emptyList() else document.pathOf(parent) ?: return this
    if (parentPath.size >= fromPath.size && parentPath.take(fromPath.size) == fromPath) return this
    val target = if (parent == null) null else document.blockAt(parentPath) as? ContainerBlock ?: return this
    val fromIndex = fromPath.last()
    val sameParent = fromPath.dropLast(1) == parentPath
    if (sameParent && (index == fromIndex || index == fromIndex + 1)) return this
    val moved = document.blockAt(fromPath)
    val pieces = when {
        target?.listKind != null -> listOf(if (moved.isItem) moved else ListItem(document.nextId(), listOf(moved)))
        moved.isItem -> (moved as ContainerBlock).children
        else -> listOf(moved)
    }
    val position = if (sameParent && fromIndex < index) index - 1 else index
    val removed = document.replace(fromPath) { emptyList() }
    val insertAt = parentPath.afterRemoving(fromPath)
    val inserted = if (insertAt.isEmpty()) {
        Document(removed.blocks.take(position) + pieces + removed.blocks.drop(position))
    } else {
        removed.replace(insertAt) { container ->
            val children = (container as ContainerBlock).children
            listOf(container.withChildren(children.take(position) + pieces + children.drop(position)))
        }
    }
    return copy(document = inserted.repaired())
}

private fun Path.afterRemoving(removed: Path): Path {
    val depth = removed.size - 1
    if (size <= depth || take(depth) != removed.take(depth)) return this
    return if (this[depth] > removed[depth]) take(depth) + (this[depth] - 1) + drop(depth + 1) else this
}
