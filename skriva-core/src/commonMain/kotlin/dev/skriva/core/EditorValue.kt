package dev.skriva.core

data class TextRegion(val start: Int, val end: Int) {
    val min: Int get() = minOf(start, end)
    val max: Int get() = maxOf(start, end)
    val collapsed: Boolean get() = start == end

    companion object {
        fun caret(offset: Int) = TextRegion(offset, offset)
    }
}

data class Position(val block: BlockId, val offset: Int)

data class EditorValue(
    val document: Document,
    val focus: BlockId,
    val selection: TextRegion,
    val composition: TextRegion? = null,
    val storedMarks: Set<Mark>? = null,
    val anchor: Position? = null,
)

fun EditorValue(document: Document): EditorValue {
    val typable = if (document.textBlocks().isEmpty()) Document(document.blocks + Paragraph(document.nextId())) else document
    return EditorValue(typable, typable.textBlocks().first().id, TextRegion.caret(0))
}
