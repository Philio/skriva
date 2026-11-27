package dev.skriva.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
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
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.insertTextAtCursor
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setSelection
import androidx.compose.ui.semantics.setText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.skriva.core.Block
import dev.skriva.core.BlockId
import dev.skriva.core.ContainerBlock
import dev.skriva.core.Blockquote
import dev.skriva.core.BulletList
import dev.skriva.core.CodeBlock
import dev.skriva.core.EditorValue
import dev.skriva.core.Heading
import dev.skriva.core.CustomBlock
import dev.skriva.core.Document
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
import dev.skriva.core.selectionIn
import dev.skriva.core.setSelection
import dev.skriva.core.toggleMark
import dev.skriva.core.toggleTask
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.roundToInt
import kotlin.math.sqrt

@Composable
fun SkrivaEditor(
    state: SkrivaEditorState,
    colors: SkrivaEditorColors,
    modifier: Modifier = Modifier,
    config: SkrivaConfig = SkrivaConfig.Default,
    typography: SkrivaTypography = SkrivaTypography.Default,
    checkbox: @Composable (checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?) -> Unit = { checked, onCheckedChange -> SkrivaEditorDefaults.Checkbox(checked, onCheckedChange, colors) },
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
    DisposableEffect(state, systemClipboard, clipboardScope, fontKeys, htmlRules) {
        state.clipboard = EditorClipboard(systemClipboard, clipboardScope, fontKeys, htmlRules)
        onDispose { state.clipboard = null }
    }
    var editorFocused by remember { mutableStateOf(false) }
    val resolvedStyle = remember(config, colors, typography) { config.editorStyle(colors, typography) }
    val caretAlpha = remember { mutableFloatStateOf(1f) }
    val selectInBlock: (BlockId, Int, Int) -> Unit = remember(state, focusRequester) {
        { id, start, end ->
            state.edit { it.focusAt(id, start).setSelection(start, end) }
            if (start == end) state.showCaretHandle() else state.caretHandleVisible = false
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }
    val focusBlock: (BlockId, Int) -> Unit = remember(selectInBlock) { { id, offset -> selectInBlock(id, offset, offset) } }
    val context = remember(state, editorFocused, resolvedStyle, caretAlpha, focusBlock, selectInBlock, config.labels, blockTypes, checkbox) {
        BlockContext(state, editorFocused, resolvedStyle, caretAlpha, focusBlock, selectInBlock, config.labels, blockTypes, checkbox)
    }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(state.reorderMode) {
        if (state.reorderMode) focusManager.clearFocus()
    }
    val blocks by remember(state) { derivedStateOf { state.value.document.blocks } }
    val caretRevealer = remember { BringIntoViewRequester() }
    val keyboardInsets = WindowInsets.ime
    val density = LocalDensity.current

    LaunchedEffect(state, editorFocused) {
        if (!editorFocused) return@LaunchedEffect
        snapshotFlow {
            val value = state.value
            CaretPlace(value.focus, value.selection.end, value.document.leafIndexOf(value.focus), keyboardInsets.getBottom(density))
        }
            .collectLatest {
                withFrameNanos { }
                val caret = state.caretRectInEditor(Position(state.value.focus, state.value.selection.end))
                    ?: return@collectLatest
                caretRevealer.bringIntoView(caret.inflate(with(density) { CaretRevealMargin.toPx() }))
            }
    }

    LaunchedEffect(state, editorFocused) {
        if (!editorFocused) return@LaunchedEffect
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
            .editorInput(state)
            .onFocusChanged { editorFocused = it.isFocused }
            .focusRequester(focusRequester)
            .onKeyEvent { event -> state.onKey(event) }
            .semantics {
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
            .focusable()
            .onGloballyPositioned { state.editorCoordinates = it }
            .bringIntoViewRequester(caretRevealer)
            .textMagnifier({ state.magnifierCenter }, resolvedStyle.loupeBackground, resolvedStyle.loupeBorder)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (state.reorderMode) return@detectTapGestures
                    state.tapTarget(offset)?.let { target -> focusBlock(target.block, target.offset) }
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (state.reorderMode || down.type != PointerType.Mouse || !currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture
                    val anchor = state.positionAt(down.position) ?: return@awaitEachGesture
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        if (!change.positionChanged()) continue
                        val head = state.positionAt(change.position) ?: continue
                        change.consume()
                        state.edit { it.selectRange(anchor, head) }
                        focusRequester.requestFocus()
                    }
                }
            }
            .pointerInput(look) {
                var pressedWord: Pair<Position, Position>? = null
                detectDragGesturesAfterLongPress(
                    onDragStart = { offset ->
                        if (state.reorderMode) return@detectDragGesturesAfterLongPress
                        val pressed = state.positionAt(offset) ?: return@detectDragGesturesAfterLongPress
                        if (look == SelectionLook.Apple) {
                            state.edit { it.focusAt(pressed.block, pressed.offset) }
                            focusRequester.requestFocus()
                            state.magnifierCenter = state.caretRectInEditor(pressed)?.center ?: Offset.Unspecified
                            return@detectDragGesturesAfterLongPress
                        }
                        val word = state.wordAt(pressed)
                        pressedWord = Position(pressed.block, word.start) to Position(pressed.block, word.end)
                        state.edit { it.selectRange(Position(pressed.block, word.start), Position(pressed.block, word.end)) }
                        focusRequester.requestFocus()
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        state.magnifierCenter = state.caretRectInEditor(pressed)?.center ?: Offset.Unspecified
                    },
                    onDrag = { change, _ ->
                        if (state.reorderMode) return@detectDragGesturesAfterLongPress
                        val head = state.positionAt(change.position) ?: return@detectDragGesturesAfterLongPress
                        if (look == SelectionLook.Apple) {
                            change.consume()
                            state.edit { it.focusAt(head.block, head.offset) }
                            state.magnifierCenter = state.caretRectInEditor(head)?.center ?: Offset.Unspecified
                            return@detectDragGesturesAfterLongPress
                        }
                        val (wordStart, wordEnd) = pressedWord ?: return@detectDragGesturesAfterLongPress
                        change.consume()
                        state.extendByWords(wordStart, wordEnd, head, haptics)
                        state.magnifierCenter = state.caretRectInEditor(head)?.center ?: Offset.Unspecified
                    },
                    onDragEnd = {
                        pressedWord = null
                        state.magnifierCenter = Offset.Unspecified
                        state.showMenu()
                    },
                    onDragCancel = {
                        pressedWord = null
                        state.magnifierCenter = Offset.Unspecified
                    },
                )
            },
    ) {
        Column(Modifier.fillMaxWidth()) {
            Blocks(blocks, context, depth = 0, parent = null, ancestors = emptyList(), movable = true, gap = resolvedStyle.spacing.blocks)
        }
        ReorderIndicator(state, resolvedStyle.handleColor)
        SelectionHandles(state, resolvedStyle, editorFocused, look)
        TextMenu(state, editorFocused)
        if (look == SelectionLook.Android) CaretHandle(state, resolvedStyle, editorFocused)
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
            val grabOffset = currentGrab() - editor.localPositionOf(handle, down.position)
            state.magnifierCenter = editor.localPositionOf(handle, down.position) + grabOffset
            down.consume()
            currentPress()
            var moved = false
            drag(down.id) { change ->
                change.consume()
                moved = true
                currentMove(editor.localPositionOf(handle, change.position) + grabOffset)
            }
            state.magnifierCenter = Offset.Unspecified
            currentRelease(moved)
        }
    }
}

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
    Box(
        Modifier
            .offset {
                val caretCentre = caret.left + CaretWidth.toPx() / 2
                IntOffset((caretCentre - CaretHandleWidth.toPx() / 2).roundToInt(), caret.bottom.roundToInt())
            }
            .size(CaretHandleWidth, CaretHandleHeight)
            .testTag(CaretHandleTag)
            .handleDrag(
                state,
                onGrab = { Offset(currentCaret.left, currentCaret.center.y) },
                onMove = { tip ->
                    state.positionAt(tip)?.let { target ->
                        state.moveSelection(haptics) { it.focusAt(target.block, target.offset) }
                        state.magnifierCenter = state.caretRectInEditor(target)?.center ?: tip
                    }
                },
                onRelease = { moved ->
                    held = false
                    if (!moved) {
                        if (state.menuFor === state.value) state.hideMenu() else state.showMenu()
                    }
                },
                onPress = { held = true },
            )
            .drawBehind {
                val radius = size.width / 2
                translate(left = radius) {
                    rotate(45f, pivot = Offset.Zero) {
                        drawCircle(style.handleColor, radius, Offset(radius, radius))
                        drawRect(style.handleColor, Offset.Zero, Size(radius, radius))
                    }
                }
            },
    )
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
    val caret = state.caretRectInEditor(position) ?: return
    val density = LocalDensity.current
    val currentCaret by rememberUpdatedState(caret)
    val currentOtherEnd by rememberUpdatedState(otherEnd)
    val fixedEnd = remember { mutableStateOf(otherEnd) }
    val haptics = LocalHapticFeedback.current
    Box(
        Modifier
            .then(
                when (look) {
                    SelectionLook.Android -> Modifier
                        .offset {
                            val left = if (isStart) caret.left - SelectionHandleSize.toPx() else caret.left
                            IntOffset(left.roundToInt(), caret.bottom.roundToInt())
                        }
                        .size(SelectionHandleSize)
                    SelectionLook.Apple -> Modifier
                        .offset {
                            val left = caret.left + CaretWidth.toPx() / 2 - AppleHandleTouchWidth.toPx() / 2
                            val top = if (isStart) caret.top - AppleKnobDiameter.toPx() else caret.top
                            IntOffset(left.roundToInt(), top.roundToInt())
                        }
                        .size(AppleHandleTouchWidth, with(density) { caret.height.toDp() } + AppleKnobDiameter)
                },
            )
            .testTag(tag)
            .handleDrag(
                state,
                onGrab = {
                    fixedEnd.value = currentOtherEnd
                    Offset(currentCaret.left, currentCaret.center.y)
                },
                onMove = { tip ->
                    state.positionAt(tip)?.let { head ->
                        state.moveSelection(haptics) { it.selectRange(fixedEnd.value, head) }
                        state.magnifierCenter = state.caretRectInEditor(head)?.center ?: tip
                    }
                },
                onRelease = { state.showMenu() },
            )
            .drawBehind {
                when (look) {
                    SelectionLook.Android -> {
                        val radius = size.width / 2
                        drawCircle(style.handleColor, radius, Offset(radius, radius))
                        drawRect(style.handleColor, if (isStart) Offset(radius, 0f) else Offset.Zero, Size(radius, radius))
                    }
                    SelectionLook.Apple -> {
                        val knob = AppleKnobDiameter.toPx()
                        val bar = CaretWidth.toPx()
                        val centreX = size.width / 2
                        val barTop = if (isStart) knob else 0f
                        drawRect(style.handleColor, Offset(centreX - bar / 2, barTop), Size(bar, size.height - knob))
                        drawCircle(style.handleColor, knob / 2, Offset(centreX, if (isStart) knob / 2 else size.height - knob / 2))
                    }
                }
            },
    )
}

@Composable
private fun TextMenu(state: SkrivaEditorState, editorFocused: Boolean) {
    val toolbar = LocalTextToolbar.current
    val value = state.value
    val visible = editorFocused && state.menuFor === value
    val shown = remember { mutableStateOf(false) }
    LaunchedEffect(visible, value, toolbar) {
        if (visible) {
            val rect = state.selectionRectInRoot() ?: return@LaunchedEffect
            val hasSelection = value.anchor != null || !value.selection.collapsed
            toolbar.showMenu(
                rect = rect,
                onCopyRequested = if (hasSelection) ({ state.copy(); state.hideMenu() }) else null,
                onPasteRequested = { state.paste(); state.hideMenu() },
                onCutRequested = if (hasSelection) ({ state.cut() }) else null,
                onSelectAllRequested = { state.selectAll(); state.showMenu() },
            )
            shown.value = true
        } else if (shown.value) {
            toolbar.hide()
            shown.value = false
        }
    }
    DisposableEffect(toolbar) {
        onDispose { if (shown.value) toolbar.hide() }
    }
}

private data class CaretPlace(val block: BlockId, val offset: Int, val leafIndex: Int, val keyboard: Int)

private fun Document.leafIndexOf(id: BlockId): Int = blocks.flatMap { it.leaves() }.indexOfFirst { it.id == id }

private fun Block.leaves(): List<Block> = if (this is ContainerBlock) children.flatMap { it.leaves() } else listOf(this)

internal class BlockContext(
    val state: SkrivaEditorState?,
    val editorFocused: Boolean,
    val style: SkrivaEditorStyle,
    val caretAlpha: State<Float>,
    val onTap: (BlockId, Int) -> Unit,
    val onSelect: (BlockId, Int, Int) -> Unit,
    val labels: SkrivaLabels,
    val blockTypes: Map<String, SkrivaBlockType>,
    val checkbox: @Composable (checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?) -> Unit,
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
    val state = context.state
    blocks.forEachIndexed { index, block ->
        key(block.id) {
            if (index > 0) Spacer(Modifier.height(gap))
            if (movable && state != null) {
                val draggable = block !is BulletList && block !is OrderedList && block !is TaskList
                Movable(state, block.id, parent, index, ancestors, draggable, context.style, context.labels.moveBlock) {
                    BlockView(block, context, depth, ancestors)
                }
            } else {
                BlockView(block, context, depth, ancestors)
            }
        }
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
    val itemAncestors = ancestors + list.id
    val state = context.state
    Column {
        list.children.forEachIndexed { index, item ->
            key(item.id) {
                if (index > 0) Spacer(Modifier.height(context.style.spacing.listItems))
                val row = @Composable {
                    ItemRow((item as ContainerBlock).children, context, depth, itemAncestors + item.id) { marker(index, item) }
                }
                if (state != null) {
                    Movable(state, item.id, list.id, index, itemAncestors, true, context.style, context.labels.moveBlock) { row() }
                } else {
                    row()
                }
            }
        }
    }
}

@Composable
private fun BlockView(block: Block, context: BlockContext, depth: Int, ancestors: List<BlockId>) {
    val style = context.style
    when (block) {
        is Paragraph -> BlockText(block, style.paragraph(block.style).aligned(block.align), context)
        is Heading -> BlockText(block, style.heading(block.level).aligned(block.align), context, Modifier.padding(top = 8.dp))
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
            Box(Modifier.width(3.dp).fillMaxHeight().background(style.quoteBarColor))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Blocks(block.children, context, depth, parent = block.id, ancestors = ancestors + block.id, movable = true, gap = style.spacing.blocks)
            }
        }
        is BulletList -> ListItems(block, context, depth, ancestors) { _, _ -> BasicText(bulletFor(depth), style = style.text) }
        is OrderedList -> ListItems(block, context, depth, ancestors) { index, _ ->
            BasicText("${ordinal(block.start + index, block.type)}.", style = style.text)
        }
        is TaskList -> ListItems(block, context, depth, ancestors) { _, item -> TaskCheckbox(item as TaskItem, context) }
        is ListItem -> Column { Blocks(block.children, context, depth, block.id, ancestors + block.id, movable = false, gap = style.spacing.listItems) }
        is TaskItem -> Column { Blocks(block.children, context, depth, block.id, ancestors + block.id, movable = false, gap = style.spacing.listItems) }
    }
}

@Composable
private fun CustomBlockView(block: CustomBlock, context: BlockContext) {
    val type = context.blockTypes[block.type]
    if (type == null) {
        Box(
            Modifier.fillMaxWidth()
                .border(1.dp, context.style.dividerColor, RoundedCornerShape(8.dp))
                .padding(12.dp),
        ) {
            BasicText(block.type, style = context.style.text.copy(color = context.style.text.color.copy(alpha = 0.6f)))
        }
        return
    }
    val scope = remember(block, context) { SkrivaBlockScope(block, context.state, context.blockColors, context.style.text) }
    type.content(scope)
}

@Composable
private fun ItemRow(
    children: List<Block>,
    context: BlockContext,
    depth: Int,
    ancestors: List<BlockId>,
    marker: @Composable () -> Unit,
) {
    Row {
        Box(Modifier.width(28.dp), contentAlignment = Alignment.TopCenter) { marker() }
        Column(Modifier.weight(1f)) {
            Blocks(children, context, depth + 1, ancestors.last(), ancestors, movable = false, gap = context.style.spacing.listItems)
        }
    }
}

@Composable
private fun TaskCheckbox(item: TaskItem, context: BlockContext) {
    val state = context.state
    val onCheckedChange: ((Boolean) -> Unit)? = remember(state, item.id) {
        state?.let { editor -> { _: Boolean -> editor.edit { it.toggleTask(item.id) } } }
    }
    context.checkbox(item.checked, onCheckedChange)
}

@Composable
private fun BlockText(
    block: TextBlock,
    textStyle: TextStyle,
    context: BlockContext,
    modifier: Modifier = Modifier,
) {
    val state = context.state
    if (state == null) {
        val text = remember(block.content, context.style) { block.content.annotated(context.style, composition = null, links = true) }
        BasicText(text, modifier.fillMaxWidth(), style = textStyle)
        return
    }
    val composition by remember(state, block.id) {
        derivedStateOf { state.value.composition.takeIf { state.value.focus == block.id } }
    }
    val text = remember(block.content, composition, context.style) { block.content.annotated(context.style, composition) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val onTap by rememberUpdatedState(context.onTap)
    val onSelect by rememberUpdatedState(context.onSelect)
    val haptics = LocalHapticFeedback.current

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
            state.layouts[block.id] = it
        },
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { state.coordinates[block.id] = it }
            .pointerInput(block.id) {
                var previousTapUp: Long? = null
                var taps = 0
                awaitEachGesture {
                    val down = awaitFirstDown()
                    if (state.reorderMode) return@awaitEachGesture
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
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                lastUp = change.uptimeMillis
                                break
                            }
                            if (change.positionChanged()) {
                                change.consume()
                                val head = state.positionInEditor(block.id, change.position)?.let(state::positionAt) ?: continue
                                state.extendByWords(wordStart, wordEnd, head, haptics)
                            }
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
                if (context.editorFocused && current != null) {
                    val value = state.value
                    val showsCaret = value.focus == block.id && value.anchor == null && value.selection.collapsed
                    drawSelectionAndCaret(current, value, block.id, context.style, if (showsCaret) context.caretAlpha.value else 0f)
                } else {
                    drawContent()
                }
            },
    )
}

private fun ContentDrawScope.drawSelectionAndCaret(
    layout: TextLayoutResult,
    value: EditorValue,
    block: BlockId,
    style: SkrivaEditorStyle,
    caretAlpha: Float,
) {
    val length = layout.layoutInput.text.length
    val selected = value.selectionIn(block)
    if (selected != null && !selected.collapsed) {
        drawPath(layout.getPathForRange(selected.min.coerceIn(0, length), selected.max.coerceIn(0, length)), style.selectionColor)
    }
    drawContent()
    if (caretAlpha > 0f && value.focus == block && value.anchor == null && value.selection.collapsed) {
        val caret = layout.getCursorRect(value.selection.start.coerceIn(0, length))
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

private fun SkrivaEditorState.onKey(event: KeyEvent): Boolean {
    if (event.type != KeyEventType.KeyDown || reorderMode) return false
    if (event.isCtrlPressed || event.isMetaPressed) return shortcut(event)
    if (event.key == Key.Tab) {
        if (value.listKind == null) return false
        edit(if (event.isShiftPressed) EditorValue::outdentListItem else EditorValue::indentListItem)
        return true
    }
    val transform = textKeyEdit(event) ?: return false
    edit(transform, typing = true)
    return true
}

private fun SkrivaEditorState.shortcut(event: KeyEvent): Boolean {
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
    val codePoint = utf16CodePoint
    if (codePoint == 0 || isCtrlPressed || isMetaPressed) return null
    if (codePoint < 0x10000) {
        val char = codePoint.toChar()
        return if (char.isISOControl()) null else char.toString()
    }
    val offset = codePoint - 0x10000
    return charArrayOf((0xD800 + (offset shr 10)).toChar(), (0xDC00 + (offset and 0x3FF)).toChar()).concatToString()
}

internal const val SelectionStartHandleTag = "skriva:selection-start"
internal const val SelectionEndHandleTag = "skriva:selection-end"
internal const val CaretHandleTag = "skriva:caret-handle"

private val CaretWidth = 2.dp
private val CaretRevealMargin = 24.dp
private val CaretHandleWidth = 20.dp
private val CaretHandleHeight = CaretHandleWidth * (1 + sqrt(2f)) / 2f
private const val CaretHandleTimeoutMillis = 4000L
private val SelectionHandleSize = 22.dp
private val AppleKnobDiameter = 10.dp
private val AppleHandleTouchWidth = 28.dp
