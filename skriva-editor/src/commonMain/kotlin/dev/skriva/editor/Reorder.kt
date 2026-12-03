package dev.skriva.editor

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.HorizontalAlignmentLine
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import dev.skriva.core.BlockId
import dev.skriva.core.moveBlock
import kotlin.math.abs
import kotlin.reflect.KClass
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

internal class MovableUnit {
    var parent: BlockId? = null
    var container: KClass<*>? = null
    var index: Int = 0
    var ancestors: List<BlockId> = emptyList()
    var gap: Float = 0f
    var coordinates: LayoutCoordinates? = null
    val shift = Animatable(0f)
}

internal data class DropSlot(val parent: BlockId?, val index: Int, val y: Float, val left: Float, val level: Int, val container: KClass<*>? = null)

internal class PlacedUnit(
    val id: BlockId,
    val parent: BlockId?,
    val index: Int,
    val ancestors: List<BlockId>,
    val gap: Float,
    val bounds: Rect,
    val container: KClass<*>?,
)

@Stable
internal class ReorderState {
    val units = mutableMapOf<BlockId, MovableUnit>()
    var placed: Map<BlockId, PlacedUnit> = emptyMap()
    var dragging by mutableStateOf<BlockId?>(null)
    var dragOffset by mutableFloatStateOf(0f)
    var target by mutableStateOf<DropSlot?>(null)
    var shifts by mutableStateOf<Map<BlockId, Float>>(emptyMap())
    var start = Offset.Zero

    val slide: Float
        get() {
            val slot = target ?: return 0f
            val origin = dragging?.let { placed[it] } ?: return 0f
            return slot.left - origin.bounds.left
        }

    fun reset() {
        dragging = null
        dragOffset = 0f
        target = null
        shifts = emptyMap()
        placed = emptyMap()
    }
}

internal fun SkrivaEditorState.placeUnits(): Map<BlockId, PlacedUnit> {
    val editor = editorCoordinates?.takeIf { it.isAttached } ?: return emptyMap()
    return buildMap {
        reorder.units.forEach { (id, unit) ->
            val coordinates = unit.coordinates?.takeIf { it.isAttached } ?: return@forEach
            val bounds = editor.localBoundingBoxOf(coordinates, clipBounds = false)
            put(id, PlacedUnit(id, unit.parent, unit.index, unit.ancestors, unit.gap, bounds, unit.container))
        }
    }
}

internal fun ReorderState.dropSlotAt(finger: Offset, dragged: BlockId, levelStep: Float): DropSlot? {
    val origin = placed[dragged] ?: return null
    val offset = finger.y - start.y
    val leadingEdge = if (offset < 0) origin.bounds.top + offset else origin.bounds.bottom + offset
    val edges = placed.values.filter { dragged !in it.ancestors }.flatMap { unit ->
        listOf(
            DropSlot(unit.parent, unit.index, unit.bounds.top, unit.bounds.left, unit.ancestors.size, unit.container),
            DropSlot(unit.parent, unit.index + 1, unit.bounds.bottom, unit.bounds.left, unit.ancestors.size, unit.container),
        )
    }
    val nearest = edges.minOf { abs(it.y - leadingEdge) }
    val close = edges.filter { abs(it.y - leadingEdge) <= nearest + 1f }
    val spacing = placed.values.maxOf { it.gap }
    val sameKind = { edge: DropSlot ->
        edge.parent == origin.parent ||
            (origin.container != null && edge.container == origin.container && edge.level == origin.ancestors.size)
    }
    val sameBoundary = edges.filter { sameKind(it) && abs(it.y - leadingEdge) <= nearest + spacing + 1f }
    val edge = when {
        finger.x < start.x - levelStep -> close.minBy { it.level }
        finger.x > start.x + levelStep -> close.maxBy { it.level }
        else -> close.firstOrNull { it.parent == origin.parent }
            ?: sameBoundary.minByOrNull { abs(it.y - leadingEdge) }
            ?: close.minBy { it.level }
    }
    if (edge.parent == origin.parent && edge.index - origin.index in 0..1) return null
    val sameSlot = edges.filter { it.parent == edge.parent && it.index == edge.index }
    return edge.copy(y = (sameSlot.minOf { it.y } + sameSlot.maxOf { it.y }) / 2)
}

private class Room(val removed: Float, val inserted: Float)

private fun ReorderState.roomFor(origin: PlacedUnit, slot: DropSlot): Room {
    val hasSiblings = placed.values.any { it.parent == origin.parent && it.id != origin.id }
    val newSibling = placed.values.firstOrNull { it.parent == slot.parent && it.id != origin.id }
    return Room(
        removed = origin.bounds.height + if (hasSiblings) origin.gap else 0f,
        inserted = origin.bounds.height + (newSibling?.gap ?: 0f),
    )
}

internal fun ReorderState.shiftsFor(dragged: BlockId, slot: DropSlot): Map<BlockId, Float> {
    val origin = placed[dragged] ?: return emptyMap()
    val room = roomFor(origin, slot)
    val holdingSlot = placed.values.firstOrNull { it.parent == slot.parent }?.ancestors.orEmpty().toSet()
    return placed.values.filter { it.id != dragged && dragged !in it.ancestors }.associate { unit ->
        var shift = 0f
        if (unit.id !in origin.ancestors && unit.bounds.top >= origin.bounds.bottom) shift -= room.removed
        if (unit.id !in holdingSlot && unit.bounds.top >= slot.y) shift += room.inserted
        unit.id to shift
    }
}

internal fun ReorderState.landing(dragged: BlockId, slot: DropSlot): Float {
    val origin = placed[dragged] ?: return 0f
    val room = roomFor(origin, slot)
    val siblings = placed.values.filter { it.parent == slot.parent && it.id != dragged }
    val before = siblings.firstOrNull { it.index == slot.index - 1 }
    val top = if (before != null) {
        val emptied = if (before.id in origin.ancestors) room.removed else 0f
        before.bounds.bottom + (shifts[before.id] ?: 0f) - emptied + before.gap
    } else {
        val after = siblings.firstOrNull { it.index == slot.index } ?: return 0f
        after.bounds.top + (shifts[after.id] ?: 0f) - room.inserted
    }
    return top - origin.bounds.top
}

private fun SkrivaEditorState.settle(id: BlockId, scope: CoroutineScope) {
    val slot = reorder.target
    val goal = slot?.let { reorder.landing(id, it) } ?: 0f
    val dropped = value.document
    scope.launch {
        try {
            animate(reorder.dragOffset, goal, animationSpec = ShuffleSpec) { value, _ -> reorder.dragOffset = value }
        } finally {
            if (slot != null && value.document === dropped) {
                scroll?.let { it.requestScrollToItem(it.firstVisibleItemIndex, it.firstVisibleItemScrollOffset) }
                edit { it.moveBlock(id, slot.parent, slot.index) }
            }
            reorder.reset()
        }
    }
}

internal val GripLine = HorizontalAlignmentLine { a, b -> minOf(a, b) }

internal fun Modifier.gripLine(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, placeable.height, mapOf(GripLine to placeable.height / 2)) { placeable.place(0, 0) }
}

@Composable
internal fun Movable(
    state: SkrivaEditorState,
    id: BlockId,
    parent: BlockId?,
    index: Int,
    ancestors: List<BlockId>,
    gap: Dp,
    draggable: Boolean,
    gripOnLine: Boolean,
    style: SkrivaEditorStyle,
    gripLabel: String,
    container: KClass<*>?,
    content: @Composable () -> Unit,
) {
    if (!state.reorderMode) {
        content()
        return
    }
    val reorder = state.reorder
    val unit = remember(id) { MovableUnit() }
    unit.parent = parent
    unit.container = container
    unit.index = index
    unit.ancestors = ancestors
    unit.gap = with(LocalDensity.current) { gap.toPx() }
    DisposableEffect(state, id, unit) {
        reorder.units[id] = unit
        onDispose { if (reorder.units[id] === unit) reorder.units.remove(id) }
    }
    LaunchedEffect(state, unit) {
        snapshotFlow { if (reorder.dragging == null) null else reorder.shifts[id] ?: 0f }
            .collectLatest { goal -> if (goal == null) unit.shift.snapTo(0f) else unit.shift.animateTo(goal, ShuffleSpec) }
    }
    val lifted = reorder.dragging == id
    val carrying = reorder.dragging?.let { reorder.units[it] }?.ancestors?.contains(id) == true
    val slide by animateFloatAsState(if (lifted) reorder.slide else 0f, ShuffleSpec)
    Layout(
        content = {
            if (draggable) Grip(state, id, gripLabel, style.handleColor)
            Box { content() }
        },
        modifier = Modifier
            .onGloballyPositioned { unit.coordinates = it }
            .zIndex(if (lifted || carrying) 1f else 0f)
            .graphicsLayer {
                val dragging = reorder.dragging
                val carried = ancestors.lastOrNull { it in reorder.units }?.let { reorder.units[it]?.shift?.value } ?: 0f
                translationY = when (dragging) {
                    null -> 0f
                    id -> reorder.dragOffset - carried
                    else -> unit.shift.value - carried
                }
                translationX = if (dragging == id) slide else 0f
                shadowElevation = if (dragging == id) 6.dp.toPx() else 0f
                shape = LiftShape
            }
            .background(if (lifted) style.codeBackground else Color.Transparent, LiftShape),
    ) { measurables, constraints ->
        val grip = if (draggable) measurables.first().measure(Constraints.fixed(GripWidth.roundToPx(), GripHeight.roundToPx())) else null
        val gripWidth = grip?.width ?: 0
        val gripHeight = grip?.height ?: 0
        val bodyWidth = if (constraints.hasBoundedWidth) (constraints.maxWidth - gripWidth).coerceAtLeast(0) else Constraints.Infinity
        val body = measurables.last().measure(
            Constraints(
                minWidth = if (constraints.hasBoundedWidth) bodyWidth else 0,
                maxWidth = bodyWidth,
                maxHeight = constraints.maxHeight,
            ),
        )
        val line = body[GripLine].takeIf { gripOnLine && it != AlignmentLine.Unspecified } ?: (body.height / 2)
        layout(gripWidth + body.width, body.height) {
            grip?.place(0, line - gripHeight / 2)
            body.place(gripWidth, 0)
        }
    }
}

@Composable
private fun Grip(state: SkrivaEditorState, id: BlockId, label: String, color: Color) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val coordinates = remember { mutableStateOf<LayoutCoordinates?>(null) }
    val levelStep = with(LocalDensity.current) { ReorderLevelStep.toPx() }
    DisposableEffect(state, id) {
        onDispose { if (state.reorder.dragging == id) state.reorder.reset() }
    }
    Box(
        Modifier
            .width(GripWidth)
            .height(GripHeight)
            .onGloballyPositioned { coordinates.value = it }
            .semantics { contentDescription = label }
            .pointerInput(state, id) {
                fun fingerInEditor(position: Offset): Offset? {
                    val editor = state.editorCoordinates?.takeIf { it.isAttached } ?: return null
                    val grip = coordinates.value?.takeIf { it.isAttached } ?: return null
                    return editor.localPositionOf(grip, position)
                }
                var holding = false
                detectDragGestures(
                    orientationLock = null,
                    onDragStart = { down, _, _ ->
                        val reorder = state.reorder
                        holding = reorder.dragging == null
                        if (!holding) return@detectDragGestures
                        reorder.placed = state.placeUnits()
                        reorder.start = fingerInEditor(down.position) ?: Offset.Zero
                        reorder.dragOffset = 0f
                        reorder.dragging = id
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onDrag = { change, _ ->
                        if (!holding) return@detectDragGestures
                        change.consume()
                        val finger = fingerInEditor(change.position) ?: return@detectDragGestures
                        val reorder = state.reorder
                        reorder.dragOffset = finger.y - reorder.start.y
                        val slot = reorder.dropSlotAt(finger, id, levelStep)
                        if (slot != reorder.target) {
                            reorder.target = slot
                            reorder.shifts = slot?.let { reorder.shiftsFor(id, it) } ?: emptyMap()
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDragEnd = {
                        if (!holding) return@detectDragGestures
                        holding = false
                        state.settle(id, scope)
                    },
                    onDragCancel = {
                        if (!holding) return@detectDragGestures
                        holding = false
                        state.reorder.target = null
                        state.reorder.shifts = emptyMap()
                        state.settle(id, scope)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        ToolbarIcon(SkrivaIcons.DragHandle, color)
    }
}

private val ShuffleSpec = spring<Float>(stiffness = Spring.StiffnessMediumLow)
private val GripWidth = 24.dp
private val GripHeight = 24.dp
private val ReorderLevelStep = 24.dp
private val LiftShape = RoundedCornerShape(6.dp)
