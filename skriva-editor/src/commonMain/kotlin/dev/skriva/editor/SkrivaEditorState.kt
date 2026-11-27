package dev.skriva.editor

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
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
import dev.skriva.core.EditorValue
import dev.skriva.core.History
import dev.skriva.core.copySelection
import dev.skriva.core.deleteSelection
import dev.skriva.core.mapBlocks
import dev.skriva.core.paste
import dev.skriva.core.selectAll
import dev.skriva.core.selectionEnds
import dev.skriva.core.Position
import dev.skriva.core.textBlocks
import kotlin.math.abs
import kotlin.time.TimeSource

@Stable
class SkrivaEditorState(initialValue: EditorValue) {
    var value: EditorValue by mutableStateOf(initialValue)
        private set

    internal var externalEdits by mutableIntStateOf(0)
        private set

    internal val layouts = mutableStateMapOf<BlockId, TextLayoutResult>()

    internal val coordinates = mutableMapOf<BlockId, LayoutCoordinates>()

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

    var reorderMode by mutableStateOf(false)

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
        val (start, end) = value.selectionEnds()
        val first = caretRectInEditor(start) ?: return null
        val last = caretRectInEditor(end) ?: return null
        val union = Rect(
            minOf(first.left, last.left),
            minOf(first.top, last.top),
            maxOf(first.right, last.right),
            maxOf(first.bottom, last.bottom),
        )
        return union.translate(editor.positionInRoot())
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
    }

    fun undo() {
        val (rest, previous) = history.undo(value) ?: return
        restore(rest, previous)
    }

    fun redo() {
        val (rest, next) = history.redo(value) ?: return
        restore(rest, next)
    }

    private fun apply(transform: (EditorValue) -> EditorValue, typing: Boolean) {
        val before = value
        value = transform(before)
        history = history.record(before, value, started.elapsedNow().inWholeMilliseconds, typing)
        if (value.document !== before.document) caretHandleVisible = false
    }

    private fun restore(rest: History, restored: EditorValue) {
        history = rest
        value = restored
        externalEdits++
        caretHandleVisible = false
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
        return if (lastBottom == null || inEditor.y > lastBottom) end else positionAt(inEditor) ?: end
    }

    internal fun positionInEditor(block: BlockId, local: Offset): Offset? {
        val editor = editorCoordinates?.takeIf { it.isAttached } ?: return null
        val blockCoordinates = coordinates[block]?.takeIf { it.isAttached } ?: return null
        return editor.localPositionOf(blockCoordinates, local)
    }

    internal fun wordAt(position: Position): TextRange =
        layouts[position.block]?.getWordBoundary(position.offset) ?: TextRange(position.offset)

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
