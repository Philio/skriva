package dev.skriva.editor

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.toSize
import dev.skriva.core.Block
import dev.skriva.core.BlockId
import dev.skriva.core.ContainerBlock
import dev.skriva.core.CustomBlock
import dev.skriva.core.Document
import dev.skriva.core.EditorValue
import dev.skriva.core.History
import dev.skriva.core.HorizontalRule
import dev.skriva.core.InlineContent
import dev.skriva.core.Paragraph
import dev.skriva.core.copySelection
import dev.skriva.core.deleteSelection
import dev.skriva.core.isBefore
import dev.skriva.core.mapBlocks
import dev.skriva.core.paste
import dev.skriva.core.selectAll
import dev.skriva.core.selectionEnds
import dev.skriva.core.Position
import dev.skriva.core.TextRegion
import dev.skriva.core.textBlocks
import kotlin.math.abs
import kotlin.time.TimeSource

@Stable
class SkrivaEditorState(initialValue: EditorValue) {
    constructor(document: Document) : this(EditorValue(document))

    private var current by mutableStateOf(initialValue)

    var value: EditorValue
        get() = current
        private set(next) {
            current = next
            refreshMarks(next)
        }

    private var marked: Map<BlockId, BlockMarks> = initialValue.marks()

    private val markStates = mutableMapOf<BlockId, MutableState<BlockMarks?>>()

    internal fun marksOf(id: BlockId): BlockMarks? = marked[id]

    internal fun selectionDrawnIn(id: BlockId): DrawnSelection? = marked[id]?.selection

    internal fun watchMarks(id: BlockId, marks: MutableState<BlockMarks?>) {
        markStates[id] = marks
        marks.value = marked[id]
    }

    internal fun stopWatchingMarks(id: BlockId, marks: MutableState<BlockMarks?>) {
        if (markStates[id] === marks) markStates.remove(id)
    }

    private fun refreshMarks(next: EditorValue) {
        val before = marked
        marked = next.marks()
        for (id in before.keys + marked.keys) markStates[id]?.value = marked[id]
    }

    internal var externalEdits by mutableIntStateOf(0)
        private set

    internal val layouts = mutableStateMapOf<BlockId, TextLayoutResult>()

    internal val coordinates = mutableStateMapOf<BlockId, LayoutCoordinates>()

    internal val itemCoordinates = mutableStateMapOf<BlockId, LayoutCoordinates>()

    internal var listCoordinates: LayoutCoordinates? by mutableStateOf(null)

    internal var edgeDrag: EdgeDrag? by mutableStateOf(null)

    internal var caretHandleVisible by mutableStateOf(false)

    internal var caretHandleShows by mutableIntStateOf(0)
        private set

    internal fun showCaretHandle() {
        caretHandleVisible = true
        caretHandleShows++
    }

    private var history by mutableStateOf(History())

    private val started = TimeSource.Monotonic.markNow()

    val canUndo: Boolean get() = history.canUndo

    val canRedo: Boolean get() = history.canRedo

    fun edit(transform: (EditorValue) -> EditorValue) = edit(transform, typing = false)

    internal fun edit(transform: (EditorValue) -> EditorValue, typing: Boolean) {
        apply(transform, typing)
        externalEdits++
    }

    internal fun editFromInput(transform: (EditorValue) -> EditorValue) = apply(transform, typing = true)

    internal var clipboard: EditorClipboard? = null

    private var reorderModeOn by mutableStateOf(false)

    var reorderMode: Boolean
        get() = reorderModeOn
        set(on) {
            if (on) closeEndSlot()
            if (on != reorderModeOn) scrollAnchor = topVisibleBlock()
            reorderModeOn = on
        }

    private var scrollAnchor: ScrollAnchor? = null

    private fun topVisibleBlock(): ScrollAnchor? {
        val editor = editorCoordinates?.takeIf { it.isAttached } ?: return null
        val visibleTop = editor.boundsInRoot().top
        return coordinates.mapNotNull { (id, block) ->
            if (!block.isAttached) return@mapNotNull null
            val top = block.positionInRoot().y
            if (top + block.size.height <= visibleTop) null else ScrollAnchor(id, top)
        }.minByOrNull { it.top }
    }

    internal var scroll: LazyListState? = null

    internal fun editorPositioned(editor: LayoutCoordinates) {
        editorCoordinates = editor
    }

    internal fun blockPositioned(id: BlockId, block: LayoutCoordinates) {
        coordinates[id] = block
        if (scrollAnchor?.block == id) keepAnchor()
    }

    internal fun keepAnchor() {
        val anchor = scrollAnchor ?: return
        scrollAnchor = null
        val block = coordinates[anchor.block]?.takeIf { it.isAttached } ?: return
        val shift = block.positionInRoot().y - anchor.top
        if (shift != 0f) scroll?.dispatchRawDelta(shift)
    }

    internal val reorder = ReorderState()

    internal var menuFor: EditorValue? by mutableStateOf(null)
        private set

    internal fun showMenu() {
        menuFor = value
    }

    internal fun hideMenu() {
        menuFor = null
    }

    internal fun selectionRectInRoot(): Rect? {
        val editor = editorCoordinates?.takeIf { it.isAttached } ?: return null
        val view = listView() ?: return null
        val (start, end) = value.selectionEnds()
        val first = caretRectInView(start)?.takeIf { it.within(view) }
        val last = caretRectInView(end)?.takeIf { it.within(view) }
        val rect = when {
            first != null && last != null -> Rect(
                minOf(first.left, last.left),
                minOf(first.top, last.top),
                maxOf(first.right, last.right),
                maxOf(first.bottom, last.bottom),
            )
            last != null -> Rect(view.left, view.top, view.right, last.bottom)
            first != null -> Rect(view.left, first.top, view.right, view.bottom)
            spansView(start, end) -> view
            else -> return null
        }
        return rect.translate(editor.positionInRoot())
    }

    private fun spansView(start: Position, end: Position): Boolean {
        val visible = scroll?.layoutInfo?.visibleItemsInfo?.map { it.index } ?: return false
        if (visible.isEmpty()) return false
        val blocks = value.document.blocks
        return blocks.indexOfFirst { it.holds(start.block) } <= visible.last() && blocks.indexOfFirst { it.holds(end.block) } >= visible.first()
    }

    internal fun listView(): Rect? {
        val list = scroll ?: return null
        val editor = editorCoordinates?.takeIf { it.isAttached } ?: return null
        val box = listCoordinates?.takeIf { it.isAttached } ?: return null
        val topLeft = editor.localPositionOf(box, Offset.Zero)
        return Rect(topLeft.x, topLeft.y, topLeft.x + box.size.width, topLeft.y + list.layoutInfo.viewportSize.height)
    }

    internal fun contentView(): Rect? {
        val view = listView() ?: return null
        val info = scroll?.layoutInfo ?: return null
        return Rect(view.left, view.top + info.beforeContentPadding, view.right, view.bottom - info.afterContentPadding)
    }

    internal fun caretRectInView(position: Position): Rect? {
        val list = scroll ?: return null
        val top = value.document.blocks.firstOrNull { it.holds(position.block) } ?: return null
        val info = list.layoutInfo
        val item = info.visibleItemsInfo.firstOrNull { it.key == top.id.value } ?: return null
        val editor = editorCoordinates?.takeIf { it.isAttached } ?: return null
        val box = listCoordinates?.takeIf { it.isAttached } ?: return null
        val itemBox = itemCoordinates[top.id]?.takeIf { it.isAttached } ?: return null
        val block = coordinates[position.block]?.takeIf { it.isAttached } ?: return null
        val layout = layouts[position.block] ?: return null
        val listTopLeft = editor.localPositionOf(box, Offset.Zero)
        val itemTopLeft = Offset(listTopLeft.x + box.localPositionOf(itemBox, Offset.Zero).x, listTopLeft.y + item.offset - info.viewportStartOffset)
        val caret = layout.getCursorRect(position.offset.coerceIn(0, layout.layoutInput.text.length))
        return caret.translate(itemTopLeft + itemBox.localPositionOf(block, Offset.Zero))
    }

    fun copy() {
        val fragment = value.copySelection() ?: return
        clipboard?.write(fragment)
    }

    fun cut() {
        val fragment = value.copySelection() ?: return
        val board = clipboard ?: return
        board.write(fragment)
        edit { it.deleteSelection() }
    }

    fun paste() {
        clipboard?.read { fragment -> edit { it.paste(fragment) } }
    }

    fun selectAll() = edit { it.selectAll() }

    fun rewriteBlocks(transform: (Block) -> Block) {
        val rewrite: (EditorValue) -> EditorValue = { it.copy(document = it.document.mapBlocks(transform)) }
        value = rewrite(value)
        history = history.rewrite(rewrite)
        endSlot = endSlot?.let { EndSlot(it.id, rewrite(it.before)) }
    }

    fun undo() {
        closeEndSlot()
        val (rest, previous) = history.undo(value) ?: return
        restore(rest, previous)
    }

    fun redo() {
        closeEndSlot()
        val (rest, next) = history.redo(value) ?: return
        restore(rest, next)
    }

    private var endSlot: EndSlot? = null

    internal var endSlotCoordinates: LayoutCoordinates? = null

    internal fun tapsEndSlot(inEditor: Offset): Boolean {
        val editor = editorCoordinates?.takeIf { it.isAttached } ?: return false
        val slot = endSlotCoordinates?.takeIf { it.isAttached } ?: return false
        return inEditor.y >= editor.localPositionOf(slot, Offset.Zero).y
    }

    internal fun openEndSlot(): BlockId? {
        val blocks = value.document.blocks
        if (reorderMode || endSlot != null || !blocks.endsWithoutText()) return null
        val id = BlockId(blocks.maxOf { it.maxId() } + 1)
        endSlot = EndSlot(id, value)
        value = EditorValue(Document(blocks + Paragraph(id, InlineContent(""))), id, TextRegion.caret(0))
        externalEdits++
        return id
    }

    internal fun closeEndSlot() {
        val slot = endSlot ?: return
        endSlot = null
        value = slot.before
        externalEdits++
    }

    private fun apply(transform: (EditorValue) -> EditorValue, typing: Boolean) {
        val before = value
        val after = transform(before)
        val slot = endSlot
        if (slot != null && after.document == before.document) {
            val left = after.focus != slot.id && after.anchor?.block != slot.id
            if (left) endSlot = null
            value = if (left) after.copy(document = slot.before.document) else after
            return
        }
        endSlot = null
        keepPlaceForInserts(before = before.document, after = after.document)
        value = after
        history = history.record(slot?.before ?: before, after, started.elapsedNow().inWholeMilliseconds, typing)
        if (after.document !== before.document) caretHandleVisible = false
    }

    private fun keepPlaceForInserts(before: Document, after: Document) {
        val list = scroll ?: return
        val first = list.firstVisibleItemIndex
        val top = before.blocks.getOrNull(first)?.id ?: return
        val above = before.blocks.take(first).map { it.id }
        if (after.blocks.take(first).map { it.id } == above && after.blocks.indexOfFirst { it.id == top } > first) {
            list.requestScrollToItem(index = first, scrollOffset = list.firstVisibleItemScrollOffset)
        }
    }

    private fun restore(rest: History, restored: EditorValue) {
        keepPlaceForInserts(before = value.document, after = restored.document)
        history = rest
        value = restored
        externalEdits++
        caretHandleVisible = false
    }

    companion object {
        val Saver: Saver<SkrivaEditorState, *> = Saver<SkrivaEditorState, List<Any?>>(
            save = { listOf((it.endSlot?.before ?: it.value).saved(), it.reorderMode) },
            restore = { saved ->
                SkrivaEditorState(restoreValue(saved[0] as List<*>)).apply { reorderMode = saved[1] as Boolean }
            },
        )
    }

    internal val focusedLayout: TextLayoutResult?
        get() = layouts[value.focus]

    internal fun focusedTextOffsetInRoot(): Offset? =
        coordinates[value.focus]?.takeIf { it.isAttached }?.positionInRoot()

    internal fun focusedBoundsInRoot(): Rect? =
        coordinates[value.focus]?.takeIf { it.isAttached }?.boundsInRoot()

    internal var editorCoordinates: LayoutCoordinates? = null

    internal var magnifierCenter by mutableStateOf(Offset.Unspecified)

    internal fun positionAt(inEditor: Offset): Position? {
        val editor = editorCoordinates?.takeIf { it.isAttached } ?: return null
        val candidates = value.document.textBlocks().mapNotNull { block ->
            val blockCoordinates = coordinates[block.id]?.takeIf { it.isAttached } ?: return@mapNotNull null
            val layout = layouts[block.id] ?: return@mapNotNull null
            val bounds = Rect(editor.localPositionOf(blockCoordinates, Offset.Zero), blockCoordinates.size.toSize())
            Triple(block.id, bounds, layout)
        }
        val (id, bounds, layout) = candidates.firstOrNull { inEditor.y >= it.second.top && inEditor.y <= it.second.bottom }
            ?: candidates.minByOrNull { minOf(abs(inEditor.y - it.second.top), abs(inEditor.y - it.second.bottom)) }
            ?: return null
        return Position(id, layout.getOffsetForPosition(inEditor - bounds.topLeft))
    }

    internal fun tapTarget(inEditor: Offset): Position? {
        val last = value.document.textBlocks().lastOrNull() ?: return null
        val end = Position(last.id, last.content.length)
        val lastBottom = positionInEditor(last.id, Offset.Zero)?.y?.plus(coordinates[last.id]?.size?.height ?: 0)
        return if (lastBottom != null && inEditor.y > lastBottom) end else positionAt(inEditor)
    }

    internal fun positionInEditor(block: BlockId, local: Offset): Offset? {
        val editor = editorCoordinates?.takeIf { it.isAttached } ?: return null
        val blockCoordinates = coordinates[block]?.takeIf { it.isAttached } ?: return null
        return editor.localPositionOf(blockCoordinates, local)
    }

    internal fun wordAt(position: Position): TextRange =
        layouts[position.block]?.getWordBoundary(position.offset) ?: TextRange(position.offset)

    internal fun lineAt(position: Position): Int? = layouts[position.block]?.getLineForOffset(position.offset)

    internal fun wordEdge(position: Position, otherEnd: Position): Position {
        val layout = layouts[position.block] ?: return position
        val word = layout.getWordBoundary(position.offset)
        val line = layout.getLineForOffset(position.offset)
        val start = if (layout.getLineForOffset(word.start) == line) word.start else layout.getLineStart(line)
        val end = if (layout.getLineForOffset(word.end) == line) word.end else layout.getLineEnd(line)
        val offset = when {
            otherEnd.block == position.block && start == otherEnd.offset -> end
            otherEnd.block == position.block && end == otherEnd.offset -> start
            value.document.isBefore(position, otherEnd) -> start
            else -> end
        }
        return Position(position.block, offset)
    }

    internal fun caretRectInEditor(position: Position): Rect? {
        val editor = editorCoordinates?.takeIf { it.isAttached } ?: return null
        val blockCoordinates = coordinates[position.block]?.takeIf { it.isAttached } ?: return null
        val layout = layouts[position.block] ?: return null
        val caret = layout.getCursorRect(position.offset.coerceIn(0, layout.layoutInput.text.length))
        return caret.translate(editor.localPositionOf(blockCoordinates, Offset.Zero))
    }

    internal fun caretRectInRoot(): Rect? {
        val layout = focusedLayout ?: return null
        val origin = focusedTextOffsetInRoot() ?: return null
        val offset = value.selection.max.coerceIn(0, layout.layoutInput.text.length)
        return layout.getCursorRect(offset).translate(origin)
    }
}

private class ScrollAnchor(val block: BlockId, val top: Float)

private class EndSlot(val id: BlockId, val before: EditorValue)

internal fun List<Block>.endsWithoutText(): Boolean = lastOrNull().let { it is CustomBlock || it is HorizontalRule }

private fun Block.maxId(): Long = maxOf(id.value, (this as? ContainerBlock)?.children?.maxOfOrNull { it.maxId() } ?: 0L)

internal data class DrawnSelection(val region: TextRegion, val caret: Boolean)

internal data class BlockMarks(val selection: DrawnSelection?, val composition: TextRegion?, val focused: Boolean)

private fun EditorValue.marks(): Map<BlockId, BlockMarks> {
    val drawn = drawnSelections()
    val composing = composition?.let { mapOf(focus to it) }.orEmpty()
    return (drawn.keys + composing.keys).associateWith { BlockMarks(drawn[it], composing[it], it == focus) }
}

private fun EditorValue.drawnSelections(): Map<BlockId, DrawnSelection> {
    if (anchor == null) return mapOf(focus to DrawnSelection(selection, caret = selection.collapsed))
    val (from, to) = selectionEnds()
    val drawn = mutableMapOf<BlockId, DrawnSelection>()
    for (block in document.textBlocks().dropWhile { it.id != from.block }) {
        val start = if (block.id == from.block) from.offset else 0
        val end = if (block.id == to.block) to.offset else block.content.length
        drawn[block.id] = DrawnSelection(TextRegion(start, end), caret = false)
        if (block.id == to.block) break
    }
    return drawn
}

internal fun Rect.within(view: Rect): Boolean = bottom > view.top && top < view.bottom

internal fun Block.holds(id: BlockId): Boolean = this.id == id || (this is ContainerBlock && children.any { it.holds(id) })
