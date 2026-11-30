package dev.skriva.core

class History private constructor(
    private val undoStack: List<EditorValue>,
    private val redoStack: List<EditorValue>,
    private val typed: Typed?,
    private val beforeSelectingBack: EditorValue? = null,
) {
    constructor() : this(emptyList(), emptyList(), null)

    val canUndo: Boolean get() = undoStack.isNotEmpty()

    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun record(before: EditorValue, after: EditorValue, at: Long, typing: Boolean): History {
        if (after.document == before.document) {
            val selectingBack = before.takeIf { typing && it.selectsBackTo(after) }
            return if (selectingBack == null && beforeSelectingBack == null) this else History(undoStack, redoStack, typed, selectingBack)
        }
        val start = beforeSelectingBack?.takeIf { typing && it.deletedBackBy(before, after) } ?: before
        val change = if (typing) TypedChange.between(start.document, after.document) else null
        val continuesTyping = typed != null && change != null && typed.continuedBy(start, change, at)
        val undo = if (continuesTyping) undoStack else (undoStack + start.settled()).takeLast(Depth)
        val kind = change?.kind ?: typed?.kind?.takeIf { continuesTyping }
        return History(undo, emptyList(), change?.let { Typed(after, kind, at) })
    }

    fun rewrite(transform: (EditorValue) -> EditorValue): History =
        History(undoStack.map(transform), redoStack.map(transform), null)

    fun undo(current: EditorValue): Pair<History, EditorValue>? {
        val previous = undoStack.lastOrNull() ?: return null
        return History(undoStack.dropLast(1), redoStack + current.settled(), null) to previous
    }

    fun redo(current: EditorValue): Pair<History, EditorValue>? {
        val next = redoStack.lastOrNull() ?: return null
        return History(undoStack + current.settled(), redoStack.dropLast(1), null) to next
    }
}

private class Typed(val value: EditorValue, val kind: TypedKind?, val at: Long) {
    fun continuedBy(before: EditorValue, change: TypedChange, now: Long): Boolean =
        before.document === value.document &&
            before.selection == value.selection &&
            before.focus == value.focus &&
            now - at <= TypingGroupMillis &&
            (!change.reshapes || change.keepsText && kind == TypedKind.Delete) &&
            !change.startsWord &&
            (kind == null || change.kind == null || kind == change.kind)
}

private enum class TypedKind { Insert, Delete }

private class TypedChange(val kind: TypedKind?, val reshapes: Boolean, val startsWord: Boolean, val keepsText: Boolean = false) {
    companion object {
        fun between(before: Document, after: Document): TypedChange {
            val old = before.textBlocks()
            val new = after.textBlocks()
            val index = if (old.size == new.size) old.indices.singleOrNull { old[it] != new[it] } else null
            if (index == null || !sameShape(before, after, old[index], new[index])) {
                val kind = when {
                    new.size > old.size -> TypedKind.Insert
                    new.size < old.size -> TypedKind.Delete
                    else -> null
                }
                val keepsText = old.map { it.content.text } == new.map { it.content.text } && before.leaves().size == after.leaves().size
                return TypedChange(kind, reshapes = true, startsWord = false, keepsText = keepsText)
            }
            return textChange(old[index].content.text, new[index].content.text)
        }

        private fun sameShape(before: Document, after: Document, old: TextBlock, new: TextBlock): Boolean {
            if (old.id != new.id || old.withContent(new.content) != new) return false
            val path = before.pathOf(old.id) ?: return false
            return before.replace(path) { listOf(new) } == after
        }

        private fun textChange(old: String, new: String): TypedChange {
            val prefix = old.commonPrefixWith(new).length
            val suffix = old.drop(prefix).commonSuffixWith(new.drop(prefix)).length
            val inserted = new.substring(prefix, new.length - suffix)
            if (inserted.isEmpty()) return TypedChange(TypedKind.Delete, reshapes = false, startsWord = false)
            val context = old.getOrNull(prefix - 1)?.toString().orEmpty() + inserted
            val startsWord = context.zipWithNext().any { (a, b) -> a.isWhitespace() && !b.isWhitespace() }
            return TypedChange(TypedKind.Insert, reshapes = false, startsWord = startsWord)
        }
    }
}

private fun EditorValue.settled(): EditorValue = copy(composition = null, storedMarks = null)

private fun EditorValue.selectsBackTo(after: EditorValue): Boolean =
    selection.collapsed && after.selection.start < selection.end && after == copy(selection = TextRegion(after.selection.start, selection.end))

private fun EditorValue.deletedBackBy(before: EditorValue, after: EditorValue): Boolean =
    before == copy(selection = before.selection) && after.focus == focus && after.selection == TextRegion.caret(before.selection.start)

private const val TypingGroupMillis = 1000L
private const val Depth = 100
