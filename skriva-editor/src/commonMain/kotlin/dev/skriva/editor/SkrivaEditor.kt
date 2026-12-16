package dev.skriva.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.HorizontalAlignmentLine
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.LocalPinnableContainer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.insertTextAtCursor
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setSelection
import androidx.compose.ui.semantics.setText
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import dev.skriva.core.Block
import dev.skriva.core.BlockId
import dev.skriva.core.Blockquote
import dev.skriva.core.BulletList
import dev.skriva.core.CodeBlock
import dev.skriva.core.ContainerBlock
import dev.skriva.core.CustomBlock
import dev.skriva.core.Document
import dev.skriva.core.EditorValue
import dev.skriva.core.Heading
import dev.skriva.core.HorizontalRule
import dev.skriva.core.ListItem
import dev.skriva.core.Mark
import dev.skriva.core.OrderedList
import dev.skriva.core.Paragraph
import dev.skriva.core.Position
import dev.skriva.core.TaskItem
import dev.skriva.core.TaskList
import dev.skriva.core.TextBlock
import dev.skriva.core.commitText
import dev.skriva.core.focusAt
import dev.skriva.core.focusedBlock
import dev.skriva.core.indentListItem
import dev.skriva.core.isBefore
import dev.skriva.core.listKind
import dev.skriva.core.moveCaretLeft
import dev.skriva.core.moveCaretRight
import dev.skriva.core.outdentListItem
import dev.skriva.core.selectRange
import dev.skriva.core.selectionEnds
import dev.skriva.core.setSelection
import dev.skriva.core.toggleMark
import dev.skriva.core.toggleTask
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

@Composable
fun SkrivaEditor(
    state: SkrivaEditorState,
    colors: SkrivaEditorColors,
    modifier: Modifier = Modifier,
    config: SkrivaConfig = SkrivaConfig.Default,
    typography: SkrivaTypography = SkrivaTypography.Default,
    scrollState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    checkbox: @Composable (checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?) -> Unit = { checked, onCheckedChange -> SkrivaEditorDefaults.Checkbox(checked, onCheckedChange, colors) },
) {
    config.extensions.forEach { extension -> extension.Effects(state) }
    EditorSurface(state, colors, modifier, config, typography, scrollState, contentPadding, checkbox, editable = true, selectable = true)
}

@Composable
internal fun EditorSurface(
    state: SkrivaEditorState,
    colors: SkrivaEditorColors,
    modifier: Modifier,
    config: SkrivaConfig,
    typography: SkrivaTypography,
    scrollState: LazyListState,
    contentPadding: PaddingValues,
    checkbox: @Composable (checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?) -> Unit,
    editable: Boolean,
    selectable: Boolean,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard by rememberUpdatedState(LocalSoftwareKeyboardController.current)
    val haptics = LocalHapticFeedback.current
    val look = LocalSelectionLook.current
    val systemClipboard = LocalClipboard.current
    val clipboardScope = rememberCoroutineScope()
    val fontKeys = remember(config.fonts) { config.fontKeys }
    val blockTypes = remember(config.extensions) { config.blockTypes }
    val htmlRules = remember(config.extensions) { config.htmlRules }
    val pastedContentReader = rememberPastedContentReader()
    val pasteActions = if (editable) rememberPasteActions(state, config.extensions) else emptyList()
    val currentPasteActions by rememberUpdatedState(pasteActions)
    DisposableEffect(state, systemClipboard, clipboardScope, fontKeys, htmlRules, config.linkSchemes, pastedContentReader) {
        state.clipboard = EditorClipboard(
            clipboard = systemClipboard,
            scope = clipboardScope,
            fonts = fontKeys,
            rules = htmlRules,
            linkSchemes = config.linkSchemes,
            reader = pastedContentReader,
            pastes = { currentPasteActions },
        )
        onDispose { state.clipboard = null }
    }
    var editorFocused by remember { mutableStateOf(false) }
    val resolvedStyle = remember(config, colors, typography) { config.editorStyle(colors, typography) }
    val caretAlpha = remember(editable) { mutableFloatStateOf(if (editable) 1f else 0f) }
    val selectInBlock: (BlockId, Int, Int) -> Unit = remember(state, focusRequester, editable) {
        { id, start, end ->
            state.edit { it.focusAt(id, start).setSelection(start, end) }
            if (editable) {
                if (start == end) state.showCaretHandle() else state.caretHandleVisible = false
                focusRequester.requestFocus()
                keyboard?.show()
            } else if (start != end) {
                focusRequester.requestFocus()
            }
        }
    }
    val focusBlock: (BlockId, Int) -> Unit = remember(selectInBlock) { { id, offset -> selectInBlock(id, offset, offset) } }
    val moveBlockLabel = config.labels.moveBlockLabel()
    val context = remember(state, editorFocused, resolvedStyle, caretAlpha, focusBlock, selectInBlock, moveBlockLabel, blockTypes, checkbox, editable, selectable) {
        BlockContext(state, editorFocused, resolvedStyle, caretAlpha, focusBlock, selectInBlock, moveBlockLabel, blockTypes, checkbox, editable, selectable)
    }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(state.reorderMode) {
        if (state.reorderMode) focusManager.clearFocus()
    }
    DisposableEffect(state, scrollState) {
        state.scroll = scrollState
        onDispose { if (state.scroll === scrollState) state.scroll = null }
    }
    LaunchedEffect(state, state.reorderMode) {
        withFrameNanos { }
        state.keepAnchor()
    }
    val blocks by remember(state) { derivedStateOf { state.value.document.blocks } }
    val keyboardInsets = WindowInsets.ime
    val density = LocalDensity.current

    LaunchedEffect(state, editorFocused, scrollState, editable) {
        if (!editorFocused || !editable) return@LaunchedEffect
        var caretWasInView = true
        val firstItem = { scrollState.layoutInfo.visibleItemsInfo.firstOrNull()?.let { it.index to it.offset } }
        var revealedAt: Pair<Int, Int>? = null
        launch {
            snapshotFlow { firstItem() }
                .drop(1)
                .collect {
                    val revealed = it == revealedAt
                    revealedAt = null
                    if (revealed) return@collect
                    caretWasInView = state.visibleCaret(position = Position(state.value.focus, state.value.selection.end)) != null
                }
        }
        var previous: CaretPlace? = null
        snapshotFlow {
            val value = state.value
            CaretPlace(value.focus, value.selection.end, value.document.leafIndexOf(value.focus), keyboardInsets.getBottom(density))
        }
            .collectLatest { place ->
                val keyboardOnly = previous?.copy(keyboard = place.keyboard) == place
                previous = place
                if (keyboardOnly && !caretWasInView) {
                    if (place.keyboard == 0) {
                        withFrameNanos { }
                        caretWasInView = state.visibleCaret(position = Position(state.value.focus, state.value.selection.end)) != null
                    }
                    return@collectLatest
                }
                withFrameNanos { }
                if (state.edgeDrag == null) {
                    state.revealCaret(scroll = scrollState, margin = with(density) { CaretRevealMargin.toPx() }, onScroll = { revealedAt = firstItem() })
                    caretWasInView = true
                }
            }
    }

    LaunchedEffect(state, scrollState, density) {
        state.scrollAtEdges(scrollState, EdgeScrollPerSecond, with(density) { FastestEdgeScroll.toPx() })
    }

    LaunchedEffect(state, editorFocused, editable) {
        if (!editorFocused || !editable) return@LaunchedEffect
        snapshotFlow { Triple(state.value.focus, state.value.selection, state.value.anchor) }.collectLatest { (_, selection, anchor) ->
            caretAlpha.floatValue = 1f
            if (anchor != null || !selection.collapsed) return@collectLatest
            while (true) {
                delay(500)
                caretAlpha.floatValue = 0f
                delay(500)
                caretAlpha.floatValue = 1f
            }
        }
    }

    Box(
        modifier
            .then(if (editable) Modifier.editorInput(state) else Modifier)
            .onFocusChanged {
                editorFocused = it.isFocused
                if (!it.isFocused) state.closeEndSlot()
            }
            .then(if (selectable) Modifier.focusRequester(focusRequester).onKeyEvent { event -> state.onKey(event, editable) } else Modifier)
            .then(
                if (editable) {
                    Modifier.semantics {
                        setText { text ->
                            state.edit { it.setSelection(0, it.focusedBlock.content.length).commitText(text.text) }
                            true
                        }
                        insertTextAtCursor { text ->
                            state.edit { it.commitText(text.text) }
                            true
                        }
                        setSelection { start, end, _ ->
                            state.edit { it.setSelection(start, end) }
                            true
                        }
                    }
                } else {
                    Modifier
                },
            )
            .then(if (selectable) Modifier.focusable() else Modifier)
            .onGloballyPositioned { state.editorPositioned(it) }
            .then(
                if (selectable) {
                    Modifier
                        .textMagnifier { state.magnifierCenter }
                        .selectionGestures(state, look, editable, haptics, focusRequester, focusBlock)
                } else {
                    Modifier
                },
            ),
    ) {
        LazyColumn(Modifier.fillMaxWidth().onGloballyPositioned { state.listCoordinates = it }, state = scrollState, contentPadding = contentPadding) {
            itemsIndexed(blocks, key = { _, block -> block.id.value }) { index, block ->
                val lifted = state.reorder.dragging?.let { it == block.id || state.reorder.units[it]?.ancestors?.firstOrNull() == block.id } == true
                DisposableEffect(state, block.id) {
                    onDispose { state.itemCoordinates.remove(block.id) }
                }
                Column(Modifier.zIndex(if (lifted) 1f else 0f).onGloballyPositioned { state.itemCoordinates[block.id] = it }) {
                    BlockEntry(block, index, index == blocks.lastIndex, context, depth = 0, parent = null, ancestors = emptyList(), movable = editable, gap = resolvedStyle.spacing.blocks)
                }
            }
            if (editable && !state.reorderMode && blocks.endsWithoutText()) item(key = EndSlotKey) { EndSlotLine(state, resolvedStyle) }
        }
        if (selectable) {
            SelectionHandles(state, resolvedStyle, editorFocused, look)
            TextMenu(state, scrollState, editorFocused, editable, look)
        }
        if (editable && look == SelectionLook.Android) CaretHandle(state, resolvedStyle, editorFocused)
    }
}

private fun Modifier.selectionGestures(
    state: SkrivaEditorState,
    look: SelectionLook,
    editable: Boolean,
    haptics: HapticFeedback,
    focusRequester: FocusRequester,
    focusBlock: (BlockId, Int) -> Unit,
): Modifier = this
    .pointerInput(state) {
        detectTapGestures { offset ->
            if (state.reorderMode) return@detectTapGestures
            val target = if (state.tapsEndSlot(offset)) state.openEndSlot()?.let { Position(it, 0) } else state.tapTarget(offset)
            target?.let { focusBlock(it.block, it.offset) }
        }
    }
    .pointerInput(state) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (state.reorderMode || down.type != PointerType.Mouse || !currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture
            val anchor = state.positionAt(down.position) ?: return@awaitEachGesture
            val edge = EdgeDrag(state, DragEdge.toPx()) { point ->
                state.positionAt(point)?.let { head ->
                    state.edit { it.selectRange(anchor, head) }
                    focusRequester.requestFocus()
                }
            }
            try {
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) break
                    if (!change.positionChanged()) continue
                    change.consume()
                    state.edgeDrag = edge
                    edge.moveTo(change.position)
                }
            } finally {
                if (state.edgeDrag === edge) state.edgeDrag = null
            }
        }
    }
    .pointerInput(state, look, editable) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (down.isConsumed) return@awaitEachGesture
            val longPress = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
            if (state.reorderMode) return@awaitEachGesture
            val pressed = state.positionAt(longPress.position) ?: return@awaitEachGesture
            val pressedWord = if (look == SelectionLook.Apple && editable) {
                state.edit { it.focusAt(pressed.block, pressed.offset) }
                null
            } else {
                val word = state.wordAt(pressed)
                val start = Position(pressed.block, word.start)
                val end = Position(pressed.block, word.end)
                state.edit { it.selectRange(start, end) }
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                start to end
            }
            focusRequester.requestFocus()
            state.magnifierCenter = state.caretRectInEditor(pressed)?.center ?: Offset.Unspecified
            val edge = EdgeDrag(state, DragEdge.toPx()) { point ->
                state.positionAt(point)?.let { head ->
                    if (pressedWord == null) {
                        state.edit { it.focusAt(head.block, head.offset) }
                    } else {
                        state.extendByWords(pressedWord.first, pressedWord.second, head, haptics)
                    }
                    state.magnifierCenter = state.caretRectInEditor(head)?.center ?: Offset.Unspecified
                }
            }
            state.edgeDrag = edge
            try {
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == longPress.id } ?: return@awaitEachGesture
                    if (!change.pressed) {
                        change.consume()
                        break
                    }
                    if (!change.positionChanged()) continue
                    change.consume()
                    edge.moveTo(change.position)
                }
            } finally {
                if (state.edgeDrag === edge) state.edgeDrag = null
                state.magnifierCenter = Offset.Unspecified
            }
            state.showMenu()
        }
    }

@Composable
private fun Modifier.handleDrag(
    state: SkrivaEditorState,
    onGrab: () -> Offset,
    onMove: (tip: Offset) -> Unit,
    onRelease: (moved: Boolean) -> Unit,
    onPress: () -> Unit = {},
): Modifier {
    val handleCoordinates = remember { mutableStateOf<LayoutCoordinates?>(null) }
    val currentGrab by rememberUpdatedState(onGrab)
    val currentMove by rememberUpdatedState(onMove)
    val currentRelease by rememberUpdatedState(onRelease)
    val currentPress by rememberUpdatedState(onPress)
    return onGloballyPositioned { handleCoordinates.value = it }.pointerInput(state) {
        awaitEachGesture {
            val down = awaitFirstDown()
            val editor = state.editorCoordinates ?: return@awaitEachGesture
            val handle = handleCoordinates.value ?: return@awaitEachGesture
            val grabOffset = currentGrab() - handle.pointerIn(editor, down.position)
            state.magnifierCenter = handle.pointerIn(editor, down.position) + grabOffset
            down.consume()
            currentPress()
            var moved = false
            val edge = EdgeDrag(state, DragEdge.toPx()) { tip -> currentMove(tip) }
            state.edgeDrag = edge
            try {
                drag(down.id) { change ->
                    change.consume()
                    moved = true
                    edge.moveTo(handle.pointerIn(editor, change.position) + grabOffset)
                }
            } finally {
                if (state.edgeDrag === edge) state.edgeDrag = null
            }
            state.magnifierCenter = Offset.Unspecified
            currentRelease(moved)
        }
    }
}

private fun LayoutCoordinates.pointerIn(editor: LayoutCoordinates, position: Offset): Offset =
    editor.screenToLocal(localToScreen(position))

private fun SkrivaEditorState.extendByWords(wordStart: Position, wordEnd: Position, head: Position, haptics: HapticFeedback) {
    val document = value.document
    moveSelection(haptics) {
        when {
            document.isBefore(head, wordStart) -> it.selectRange(wordEnd, Position(head.block, wordAt(head).start))
            document.isBefore(wordEnd, head) -> it.selectRange(wordStart, Position(head.block, wordAt(head).end))
            else -> it.selectRange(wordStart, wordEnd)
        }
    }
}

private fun SkrivaEditorState.wordAcceleratedHead(touched: Position, lastTouched: Position, lastHead: Position, otherEnd: Position): Position {
    if (touched == lastTouched) return lastHead
    if (touched.block != lastTouched.block || lineAt(touched) != lineAt(lastTouched)) return wordEdge(touched, otherEnd)
    val document = value.document
    val growing = if (document.isBefore(touched, otherEnd)) document.isBefore(touched, lastTouched) else document.isBefore(lastTouched, touched)
    if (!growing) return touched
    val word = wordAt(lastHead)
    return if (lastHead.offset == word.start || lastHead.offset == word.end) wordEdge(touched, otherEnd) else touched
}

private fun SkrivaEditorState.moveSelection(haptics: HapticFeedback, transform: (EditorValue) -> EditorValue) {
    val before = value
    edit(transform)
    val after = value
    if (after.selection != before.selection || after.focus != before.focus || after.anchor != before.anchor) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
}

@Composable
private fun CaretHandle(state: SkrivaEditorState, style: SkrivaEditorStyle, editorFocused: Boolean) {
    val value = state.value
    if (!editorFocused || !state.caretHandleVisible || value.anchor != null || !value.selection.collapsed) return
    val caret = state.caretRectInEditor(Position(value.focus, value.selection.start)) ?: return
    val currentCaret by rememberUpdatedState(caret)
    val haptics = LocalHapticFeedback.current
    var held by remember { mutableStateOf(false) }
    LaunchedEffect(state.caretHandleShows, held) {
        if (held) return@LaunchedEffect
        delay(CaretHandleTimeoutMillis)
        state.caretHandleVisible = false
    }
    val position = Position(value.focus, value.selection.start)
    HandleWindow(state, position, at = { now ->
        val caretCentre = now.left + CaretWidth.toPx() / 2
        IntOffset((caretCentre - HandleTouchSize.toPx() / 2).roundToInt(), now.bottom.roundToInt())
    }) {
    Box(
        Modifier
            .size(HandleTouchSize)
            .excludeSystemGestures()
            .testTag(CaretHandleTag)
            .handleDrag(
                state,
                onGrab = {
                    val now = state.caretRectInView(position) ?: currentCaret
                    Offset(now.left, now.center.y)
                },
                onMove = { tip ->
                    state.positionAt(tip)?.let { target ->
                        state.moveSelection(haptics) { it.focusAt(target.block, target.offset) }
                        state.magnifierCenter = state.caretRectInEditor(target)?.center ?: tip
                    }
                },
                onRelease = { moved ->
                    held = false
                    state.showCaretHandle()
                    if (!moved) {
                        if (state.menuFor === state.value) state.hideMenu() else state.showMenu()
                    }
                },
                onPress = { held = true },
            )
            .drawBehind {
                val radius = CaretHandleWidth.toPx() / 2
                translate(left = size.width / 2) {
                    rotate(45f, pivot = Offset.Zero) {
                        drawCircle(style.handleColor, radius, Offset(radius, radius))
                        drawRect(style.handleColor, Offset.Zero, Size(radius, radius))
                    }
                }
            },
    )
    }
}

@Composable
private fun SelectionHandles(state: SkrivaEditorState, style: SkrivaEditorStyle, editorFocused: Boolean, look: SelectionLook) {
    val value = state.value
    if (!editorFocused || (value.anchor == null && value.selection.collapsed)) return
    val (start, end) = value.selectionEnds()
    SelectionHandle(state, start, end, isStart = true, style, look, SelectionStartHandleTag)
    SelectionHandle(state, end, start, isStart = false, style, look, SelectionEndHandleTag)
}

@Composable
private fun SelectionHandle(
    state: SkrivaEditorState,
    position: Position,
    otherEnd: Position,
    isStart: Boolean,
    style: SkrivaEditorStyle,
    look: SelectionLook,
    tag: String,
) {
    val caret = state.caretRectInEditor(position)
    val currentCaret by rememberUpdatedState(caret)
    val currentOtherEnd by rememberUpdatedState(otherEnd)
    val fixedEnd = remember { mutableStateOf(otherEnd) }
    val lastTouched = remember { mutableStateOf(position) }
    val lastHead = remember { mutableStateOf(position) }
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val grip = Modifier
        .excludeSystemGestures()
        .testTag(tag)
        .handleDrag(
            state,
            onGrab = {
                fixedEnd.value = currentOtherEnd
                lastTouched.value = position
                lastHead.value = position
                val now = state.caretRectInView(position) ?: currentCaret ?: Rect.Zero
                Offset(now.left, now.center.y)
            },
            onMove = { tip ->
                state.positionAt(tip)?.let { touched ->
                    val head = if (look == SelectionLook.Android) {
                        state.wordAcceleratedHead(touched = touched, lastTouched = lastTouched.value, lastHead = lastHead.value, otherEnd = fixedEnd.value)
                    } else {
                        touched
                    }
                    lastTouched.value = touched
                    lastHead.value = head
                    state.moveSelection(haptics) { it.selectRange(fixedEnd.value, head) }
                    state.magnifierCenter = state.caretRectInEditor(touched)?.center ?: tip
                }
            },
            onRelease = { state.showMenu() },
        )
    when (look) {
        SelectionLook.Android -> HandleWindow(state, position, at = { now ->
            val left = if (isStart) now.left - HandleTouchSize.toPx() else now.left
            IntOffset(left.roundToInt(), now.bottom.roundToInt())
        }) {
            Box(
                Modifier.size(HandleTouchSize).then(grip).drawBehind {
                    val drawn = SelectionHandleSize.toPx()
                    val radius = drawn / 2
                    translate(left = if (isStart) size.width - drawn else 0f) {
                        drawCircle(style.handleColor, radius, Offset(radius, radius))
                        drawRect(style.handleColor, if (isStart) Offset(radius, 0f) else Offset.Zero, Size(radius, radius))
                    }
                },
            )
        }
        SelectionLook.Apple -> {
            Box(
                Modifier
                    .followCaret(state, position) { now -> IntOffset(now.left.roundToInt(), now.top.roundToInt()) }
                    .size(CaretWidth, with(density) { (caret?.height ?: 0f).toDp() })
                    .drawBehind { drawRect(style.handleColor) },
            )
            HandleWindow(state, position, at = { now ->
                val left = now.left + CaretWidth.toPx() / 2 - AppleHandleTouchWidth.toPx() / 2
                val top = if (isStart) now.top - AppleKnobDiameter.toPx() - AppleHandleReach.toPx() else now.bottom
                IntOffset(left.roundToInt(), top.roundToInt())
            }) {
                Box(
                    Modifier.size(AppleHandleTouchWidth, AppleKnobDiameter + AppleHandleReach).then(grip).drawBehind {
                        val knob = AppleKnobDiameter.toPx()
                        drawCircle(style.handleColor, knob / 2, Offset(size.width / 2, if (isStart) size.height - knob / 2 else knob / 2))
                    },
                )
            }
        }
    }
}

@Composable
private fun HandleWindow(state: SkrivaEditorState, position: Position, at: Density.(caret: Rect) -> IntOffset, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val currentPosition by rememberUpdatedState(position)
    val currentAt by rememberUpdatedState(at)
    val placement = remember(state, density) {
        object : PopupPositionProvider {
            override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
                val caret = state.visibleCaret(currentPosition) ?: return OutOfSight
                return anchorBounds.topLeft + density.currentAt(caret)
            }
        }
    }
    Popup(popupPositionProvider = placement, properties = PopupProperties(focusable = false, clippingEnabled = false), content = content)
}

@Composable
private fun TextMenu(state: SkrivaEditorState, scroll: LazyListState, editorFocused: Boolean, editable: Boolean, look: SelectionLook) {
    val toolbar = LocalTextToolbar.current
    val value = state.value
    val visible = editorFocused && state.menuFor === value
    val shown = remember { mutableStateOf(false) }
    val density = LocalDensity.current
    LaunchedEffect(visible, value, toolbar, scroll, editable, look, density) {
        val hide = {
            if (shown.value) {
                toolbar.hide()
                shown.value = false
            }
        }
        if (!visible) {
            hide()
            return@LaunchedEffect
        }
        val hasSelection = value.anchor != null || !value.selection.collapsed
        snapshotFlow { if (scroll.isScrollInProgress) null else scroll.firstVisibleItemIndex to scroll.firstVisibleItemScrollOffset }
            .collect { place ->
                val rect = place?.let { state.selectionRectInRoot() }?.roomForHandles(look, hasSelection, density)
                if (rect == null) {
                    hide()
                    return@collect
                }
                toolbar.showMenu(
                    rect = rect,
                    onCopyRequested = if (hasSelection) ({ state.copy(); state.hideMenu() }) else null,
                    onPasteRequested = if (editable) ({ state.paste(); state.hideMenu() }) else null,
                    onCutRequested = if (editable && hasSelection) ({ state.cut() }) else null,
                    onSelectAllRequested = { state.selectAll(); state.showMenu() },
                )
                shown.value = true
            }
    }
    DisposableEffect(toolbar) {
        onDispose { if (shown.value) toolbar.hide() }
    }
}

private fun Modifier.followCaret(state: SkrivaEditorState, position: Position, at: Density.(caret: Rect) -> IntOffset): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val density: Density = this
        layout(placeable.width, placeable.height) {
            val caret = state.visibleCaret(position)
            placeable.place(if (caret == null) OutOfSight else density.at(caret))
        }
    }

private val FirstLineMiddle = HorizontalAlignmentLine { a, b -> minOf(a, b) }

private class MeasuredText {
    var layout: TextLayoutResult? = null
}

private fun Modifier.firstLineMiddle(text: () -> TextLayoutResult?): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val middle = text()?.takeIf { it.lineCount > 0 }?.let { (it.getLineTop(0) + it.getLineBottom(0)) / 2 } ?: (placeable.height / 2f)
    layout(placeable.width, placeable.height, mapOf(FirstLineMiddle to middle.roundToInt())) { placeable.place(0, 0) }
}

private fun Rect.roomForHandles(look: SelectionLook, hasSelection: Boolean, density: Density): Rect = with(density) {
    when (look) {
        SelectionLook.Android -> copy(bottom = bottom + (if (hasSelection) SelectionHandleSize else CaretHandleHeight).toPx())
        SelectionLook.Apple -> if (hasSelection) copy(top = top - (AppleKnobDiameter + AppleHandleReach).toPx(), bottom = bottom + (AppleKnobDiameter + AppleHandleReach).toPx()) else this@roomForHandles
    }
}

private fun SkrivaEditorState.visibleCaret(position: Position): Rect? {
    val view = listView() ?: return null
    return caretRectInView(position)?.takeIf { it.within(view) }
}

private suspend fun SkrivaEditorState.revealCaret(scroll: LazyListState, margin: Float, onScroll: () -> Unit) {
    val caret = Position(value.focus, value.selection.end)
    val index = value.document.blocks.indexOfFirst { it.holds(caret.block) }
    if (index < 0) return
    val before = scroll.layoutInfo
    if (before.visibleItemsInfo.none { it.index == index }) {
        val below = before.visibleItemsInfo.lastOrNull()?.let { index > it.index } == true
        val height = before.viewportSize.height - before.beforeContentPadding - before.afterContentPadding
        val offset = if (below) -(height - margin.roundToInt()).coerceAtLeast(0) else 0
        scroll.scrollToItem(index = index, scrollOffset = offset)
        onScroll()
    }
    var rect = caretRectInView(caret)
    var frames = 0
    while (rect == null && frames < CaretLayoutFrames) {
        withFrameNanos { }
        frames++
        rect = caretRectInView(caret)
    }
    if (rect == null) return
    val info = scroll.layoutInfo
    val top = info.beforeContentPadding.toFloat()
    val bottom = (info.viewportSize.height - info.afterContentPadding).toFloat()
    val room = minOf(margin, ((bottom - top - rect.height) / 2f).coerceAtLeast(0f))
    val delta = when {
        rect.top - room < top -> rect.top - room - top
        rect.bottom + room > bottom -> rect.bottom + room - bottom
        else -> return
    }
    if (if (delta < 0f) scroll.canScrollBackward else scroll.canScrollForward) {
        scroll.scrollBy(delta)
        onScroll()
    }
}

private data class CaretPlace(val block: BlockId, val offset: Int, val leafIndex: Int, val keyboard: Int)

private fun Document.leafIndexOf(id: BlockId): Int = blocks.flatMap { it.leaves() }.indexOfFirst { it.id == id }

private fun Block.leaves(): List<Block> = if (this is ContainerBlock) children.flatMap { it.leaves() } else listOf(this)

internal class BlockContext(
    val state: SkrivaEditorState,
    val editorFocused: Boolean,
    val style: SkrivaEditorStyle,
    val caretAlpha: State<Float>,
    val onTap: (BlockId, Int) -> Unit,
    val onSelect: (BlockId, Int, Int) -> Unit,
    val moveBlockLabel: String,
    val blockTypes: Map<String, SkrivaBlockType>,
    val checkbox: @Composable (checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?) -> Unit,
    val editable: Boolean,
    val selectable: Boolean,
) {
    val blockColors = SkrivaBlockColors(
        content = style.text.color,
        accent = style.handleColor,
        surface = style.codeBackground,
        border = style.dividerColor,
    )
}

@Composable
internal fun Blocks(
    blocks: List<Block>,
    context: BlockContext,
    depth: Int,
    parent: BlockId?,
    ancestors: List<BlockId>,
    movable: Boolean,
    gap: Dp,
) {
    blocks.forEachIndexed { index, block ->
        key(block.id) { BlockEntry(block, index, index == blocks.lastIndex, context, depth, parent, ancestors, movable, gap) }
    }
}

@Composable
private fun BlockEntry(
    block: Block,
    index: Int,
    last: Boolean,
    context: BlockContext,
    depth: Int,
    parent: BlockId?,
    ancestors: List<BlockId>,
    movable: Boolean,
    gap: Dp,
) {
    val state = context.state
    val heading = (block as? Heading)?.let { context.style.typography.headingStyle(it.level) }
    val around = PaddingValues(
        top = if (index > 0) heading?.spaceAbove ?: 0.dp else 0.dp,
        bottom = if (last) 0.dp else heading?.spaceBelow ?: 0.dp,
    )
    if (index > 0) Spacer(Modifier.height(gap))
    if (movable) {
        val draggable = block !is BulletList && block !is OrderedList && block !is TaskList
        Movable(state, block.id, parent, index, ancestors, gap, draggable, block is Heading, context.style, context.moveBlockLabel, null) {
            BlockView(block, context, depth, ancestors, around)
        }
    } else {
        BlockView(block, context, depth, ancestors, around)
    }
}

@Composable
private fun ListItems(
    list: ContainerBlock,
    context: BlockContext,
    depth: Int,
    ancestors: List<BlockId>,
    marker: @Composable (index: Int, item: Block) -> Unit,
) {
    val itemAncestors = remember(ancestors, list.id) { ancestors + list.id }
    val state = context.state
    Column {
        list.children.forEachIndexed { index, item ->
            key(item.id) {
                if (index > 0) Spacer(Modifier.height(context.style.spacing.listItems))
                val rowAncestors = remember(itemAncestors, item.id) { itemAncestors + item.id }
                val row = @Composable {
                    ItemRow((item as ContainerBlock).children, context, depth, rowAncestors) { marker(index, item) }
                }
                if (context.editable) {
                    Movable(state, item.id, list.id, index, itemAncestors, context.style.spacing.listItems, true, true, context.style, context.moveBlockLabel, list::class) { row() }
                } else {
                    row()
                }
            }
        }
    }
}

@Composable
private fun BlockView(block: Block, context: BlockContext, depth: Int, ancestors: List<BlockId>, around: PaddingValues = PaddingValues(0.dp)) {
    val style = context.style
    when (block) {
        is Paragraph -> BlockText(block, style.paragraph(block.style).aligned(block.align), context)
        is Heading -> BlockText(block, style.heading(block.level).aligned(block.align), context, Modifier.padding(around).gripLine())
        is CodeBlock -> Box(
            Modifier.fillMaxWidth()
                .background(style.codeBackground, RoundedCornerShape(8.dp))
                .padding(12.dp),
        ) {
            BlockText(block, style.code, context)
        }
        is HorizontalRule -> Box(
            Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp).background(style.dividerColor),
        )
        is CustomBlock -> CustomBlockView(block, context)
        is Blockquote -> Row(Modifier.height(IntrinsicSize.Min)) {
            val quoteAncestors = remember(ancestors, block.id) { ancestors + block.id }
            Box(Modifier.width(3.dp).fillMaxHeight().background(style.quoteBarColor))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Blocks(block.children, context, depth, parent = block.id, ancestors = quoteAncestors, movable = true, gap = style.spacing.blocks)
            }
        }
        is BulletList -> ListItems(block, context, depth, ancestors) { _, _ -> BasicText(bulletFor(depth), style = style.text) }
        is OrderedList -> {
            val start = block.start
            val type = block.type
            ListItems(block, context, depth, ancestors) { index, _ -> BasicText("${ordinal(start + index, type)}.", style = style.text) }
        }
        is TaskList -> ListItems(block, context, depth, ancestors) { _, item -> TaskCheckbox(item as TaskItem, context) }
        is ListItem -> Column { Blocks(block.children, context, depth, block.id, remember(ancestors, block.id) { ancestors + block.id }, movable = false, gap = style.spacing.listItems) }
        is TaskItem -> Column { Blocks(block.children, context, depth, block.id, remember(ancestors, block.id) { ancestors + block.id }, movable = false, gap = style.spacing.listItems) }
    }
}

@Composable
private fun EndSlotLine(state: SkrivaEditorState, style: SkrivaEditorStyle) {
    Column(Modifier.fillMaxWidth().onGloballyPositioned { state.endSlotCoordinates = it }) {
        Spacer(Modifier.height(style.spacing.blocks))
        BasicText("", style = style.text)
    }
}

@Composable
private fun CustomBlockView(block: CustomBlock, context: BlockContext) {
    val state = context.state
    DisposableEffect(state, block.id) { onDispose { state.coordinates.remove(block.id) } }
    Column(Modifier.onGloballyPositioned { state.blockPositioned(block.id, it) }) {
        val type = context.blockTypes[block.type]
        if (type == null) {
            Box(
                Modifier.fillMaxWidth()
                    .border(1.dp, context.style.dividerColor, RoundedCornerShape(8.dp))
                    .padding(12.dp),
            ) {
                BasicText(block.type, style = context.style.text.copy(color = context.style.text.color.copy(alpha = 0.6f)))
            }
        } else {
            val scope = remember(block, context) { SkrivaBlockScope(block, state.takeIf { context.editable }, context.blockColors, context.style.text) }
            type.content(scope)
        }
    }
}

private const val EndSlotKey = "end-slot"

@Composable
private fun ItemRow(
    children: List<Block>,
    context: BlockContext,
    depth: Int,
    ancestors: List<BlockId>,
    marker: @Composable () -> Unit,
) {
    Row {
        Box(Modifier.width(28.dp).alignBy { it.measuredHeight / 2 }.gripLine(), contentAlignment = Alignment.Center) { marker() }
        Column(Modifier.weight(1f).alignBy(FirstLineMiddle)) {
            Blocks(children, context, depth + 1, ancestors.last(), ancestors, movable = false, gap = context.style.spacing.listItems)
        }
    }
}

@Composable
private fun TaskCheckbox(item: TaskItem, context: BlockContext) {
    val state = context.state
    val onCheckedChange: ((Boolean) -> Unit)? = remember(state, item.id, context.editable) {
        if (context.editable) { _: Boolean -> state.edit { it.toggleTask(item.id) } } else null
    }
    val label = item.children.firstNotNullOfOrNull { child -> (child as? TextBlock)?.content?.text?.takeIf { it.isNotBlank() } }.orEmpty()
    val stateLabel = checkboxStateDescription(item.checked)
    Box(
        modifier = Modifier.clearAndSetSemantics {
            role = Role.Checkbox
            toggleableState = ToggleableState(item.checked)
            if (label.isNotBlank()) contentDescription = label
            if (stateLabel != null) stateDescription = stateLabel
            if (onCheckedChange != null) {
                onClick {
                    onCheckedChange(!item.checked)
                    true
                }
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        context.checkbox(item.checked, onCheckedChange)
    }
}

@Composable
private fun BlockText(
    block: TextBlock,
    textStyle: TextStyle,
    context: BlockContext,
    modifier: Modifier = Modifier,
) {
    val state = context.state
    val marks = remember(state, block.id) { mutableStateOf(state.marksOf(block.id)) }
    DisposableEffect(state, block.id, marks) {
        state.watchMarks(block.id, marks)
        onDispose { state.stopWatchingMarks(block.id, marks) }
    }
    val composition = marks.value?.composition
    val text = remember(block.content, composition, context.style, context.editable) { block.content.annotated(context.style, composition, links = !context.editable) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val measured = remember { MeasuredText() }
    val onTap by rememberUpdatedState(context.onTap)
    val onSelect by rememberUpdatedState(context.onSelect)
    val haptics = LocalHapticFeedback.current
    val pinnable = LocalPinnableContainer.current
    val selectable = context.selectable

    DisposableEffect(block.id) {
        onDispose {
            state.layouts.remove(block.id)
            state.coordinates.remove(block.id)
        }
    }

    BasicText(
        text = text,
        style = textStyle,
        onTextLayout = {
            layout = it
            measured.layout = it
            state.layouts[block.id] = it
        },
        modifier = modifier
            .firstLineMiddle { measured.layout }
            .fillMaxWidth()
            .graphicsLayer()
            .then(if (context.editable && context.editorFocused && marks.value?.focused == true) Modifier.editingText(text) else Modifier)
            .onGloballyPositioned { state.blockPositioned(block.id, it) }
            .pointerInput(block.id) {
                var previousTapUp: Long? = null
                var taps = 0
                awaitEachGesture {
                    val down = awaitFirstDown()
                    if (state.reorderMode || !selectable) return@awaitEachGesture
                    val current = layout ?: return@awaitEachGesture
                    val quick = previousTapUp?.let { down.uptimeMillis - it <= viewConfiguration.doubleTapTimeoutMillis } == true
                    taps = if (quick) taps + 1 else 1
                    if (taps == 2) {
                        down.consume()
                        val word = current.getWordBoundary(current.getOffsetForPosition(down.position))
                        onSelect(block.id, word.start, word.end)
                        val wordStart = Position(block.id, word.start)
                        val wordEnd = Position(block.id, word.end)
                        var lastUp = down.uptimeMillis
                        val edge = EdgeDrag(state, DragEdge.toPx()) { point ->
                            state.positionAt(point)?.let { head -> state.extendByWords(wordStart, wordEnd, head, haptics) }
                        }
                        val pin = pinnable?.pin()
                        state.edgeDrag = edge
                        try {
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    lastUp = change.uptimeMillis
                                    break
                                }
                                if (change.positionChanged()) {
                                    change.consume()
                                    state.positionInEditor(block.id, change.position)?.let(edge::moveTo)
                                }
                            }
                        } finally {
                            if (state.edgeDrag === edge) state.edgeDrag = null
                            pin?.release()
                        }
                        state.showMenu()
                        previousTapUp = lastUp
                        return@awaitEachGesture
                    }
                    val up = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) { waitForUpOrCancellation() }
                    if (up == null) {
                        taps = 0
                        previousTapUp = null
                        return@awaitEachGesture
                    }
                    up.consume()
                    if (taps >= 3) {
                        onSelect(block.id, 0, current.layoutInput.text.length)
                        state.showMenu()
                        taps = 0
                        previousTapUp = null
                    } else {
                        onTap(block.id, current.getOffsetForPosition(up.position))
                        previousTapUp = up.uptimeMillis
                    }
                }
            }
            .drawWithContent {
                val current = layout
                val selection = if (context.editorFocused) marks.value?.selection else null
                if (current != null && selection != null) {
                    drawSelectionAndCaret(current, selection, context.style, if (selection.caret) context.caretAlpha.value else 0f)
                } else {
                    drawContent()
                }
            },
    )
}

private fun ContentDrawScope.drawSelectionAndCaret(
    layout: TextLayoutResult,
    selection: DrawnSelection,
    style: SkrivaEditorStyle,
    caretAlpha: Float,
) {
    val length = layout.layoutInput.text.length
    val selected = selection.region
    if (!selected.collapsed) {
        drawPath(layout.getPathForRange(selected.min.coerceIn(0, length), selected.max.coerceIn(0, length)), style.selectionColor)
    }
    drawContent()
    if (caretAlpha > 0f && selection.caret) {
        val caret = layout.getCursorRect(selected.start.coerceIn(0, length))
        drawRect(style.caretColor, Offset(caret.left, caret.top), Size(CaretWidth.toPx(), caret.height), alpha = caretAlpha)
    }
}

private fun bulletFor(depth: Int) = when (depth % 3) {
    0 -> "•"
    1 -> "◦"
    else -> "▪"
}

private fun ordinal(number: Int, type: String?): String = when (type) {
    "a" -> letters(number)
    "A" -> letters(number).uppercase()
    "i" -> roman(number)
    "I" -> roman(number).uppercase()
    else -> number.toString()
}

private fun letters(number: Int): String {
    if (number < 1) return number.toString()
    var remaining = number
    val result = StringBuilder()
    while (remaining > 0) {
        remaining--
        result.insert(0, 'a' + remaining % 26)
        remaining /= 26
    }
    return result.toString()
}

private fun roman(number: Int): String {
    if (number !in 1..3999) return number.toString()
    val numerals = listOf(1000 to "m", 900 to "cm", 500 to "d", 400 to "cd", 100 to "c", 90 to "xc", 50 to "l", 40 to "xl", 10 to "x", 9 to "ix", 5 to "v", 4 to "iv", 1 to "i")
    var remaining = number
    return buildString {
        numerals.forEach { (value, numeral) ->
            while (remaining >= value) {
                append(numeral)
                remaining -= value
            }
        }
    }
}

private fun SkrivaEditorState.onKey(event: KeyEvent, editable: Boolean): Boolean {
    if (event.type != KeyEventType.KeyDown || reorderMode) return false
    if (event.isCtrlPressed || event.isMetaPressed) return shortcut(event, editable)
    if (!editable) return false
    if (event.key == Key.Tab) {
        if (value.listKind == null) return false
        edit(if (event.isShiftPressed) EditorValue::outdentListItem else EditorValue::indentListItem)
        return true
    }
    val transform = textKeyEdit(event) ?: return false
    edit(transform, typing = true)
    return true
}

private fun SkrivaEditorState.shortcut(event: KeyEvent, editable: Boolean): Boolean {
    if (!editable && event.key != Key.C && event.key != Key.A) return false
    when (event.key) {
        Key.Z -> if (event.isShiftPressed) redo() else undo()
        Key.C -> copy()
        Key.X -> cut()
        Key.V -> paste()
        Key.A -> selectAll()
        Key.Y -> redo()
        Key.B -> edit { it.toggleMark(Mark.Bold) }
        Key.I -> edit { it.toggleMark(Mark.Italic) }
        Key.U -> edit { it.toggleMark(Mark.Underline) }
        else -> return false
    }
    return true
}

private fun textKeyEdit(event: KeyEvent): ((EditorValue) -> EditorValue)? = when (event.key) {
    Key.Backspace -> EditorValue::backspace
    Key.Delete -> EditorValue::forwardDelete
    Key.Enter, Key.NumPadEnter -> { value -> value.commitText("\n") }
    Key.DirectionLeft -> EditorValue::moveCaretLeft
    Key.DirectionRight -> EditorValue::moveCaretRight
    else -> event.typedText()?.let { typed -> { value: EditorValue -> value.commitText(typed) } }
}

private fun KeyEvent.typedText(): String? {
    if (!isTypedEvent || isCtrlPressed || isMetaPressed) return null
    val codePoint = utf16CodePoint
    if (codePoint < 0x10000) return codePoint.toChar().toString()
    val offset = codePoint - 0x10000
    return charArrayOf((0xD800 + (offset shr 10)).toChar(), (0xDC00 + (offset and 0x3FF)).toChar()).concatToString()
}

internal const val SelectionStartHandleTag = "skriva:selection-start"
internal const val SelectionEndHandleTag = "skriva:selection-end"
internal const val CaretHandleTag = "skriva:caret-handle"

private val OutOfSight = IntOffset(-100_000, -100_000)
private val CaretWidth = 2.dp
private val CaretRevealMargin = 24.dp
private val DragEdge = 32.dp
private val FastestEdgeScroll = 1500.dp
private const val EdgeScrollPerSecond = 8f
private const val CaretLayoutFrames = 3
private val CaretHandleWidth = 20.dp
private val CaretHandleHeight = CaretHandleWidth * (1 + sqrt(2f)) / 2f
private val HandleTouchSize = 40.dp
private const val CaretHandleTimeoutMillis = 4000L
private val SelectionHandleSize = 22.dp
private val AppleKnobDiameter = 19.dp
private val AppleHandleTouchWidth = 44.dp
private val AppleHandleReach = 12.dp
