package dev.skriva.editor

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import dev.skriva.core.BlockId
import dev.skriva.core.moveBlock
import kotlin.math.abs

internal class MovableUnit {
    var parent: BlockId? = null
    var index: Int = 0
    var ancestors: List<BlockId> = emptyList()
    var coordinates: LayoutCoordinates? = null
}

internal data class DropSlot(val parent: BlockId?, val index: Int, val y: Float, val left: Float, val level: Int)

@Stable
internal class ReorderState {
    val units = mutableMapOf<BlockId, MovableUnit>()
    var dragging by mutableStateOf<BlockId?>(null)
    var dragOffset by mutableFloatStateOf(0f)
    var target by mutableStateOf<DropSlot?>(null)
    var start = Offset.Zero

    fun reset() {
        dragging = null
        dragOffset = 0f
        target = null
    }
}

internal fun SkrivaEditorState.dropSlotAt(finger: Offset, dragged: BlockId, levelStep: Float): DropSlot? {
    val editor = editorCoordinates?.takeIf { it.isAttached } ?: return null
    val draggedParent = reorder.units[dragged]?.parent
    val slots = reorder.units.flatMap { (id, unit) ->
        val coordinates = unit.coordinates?.takeIf { it.isAttached }
        if (coordinates == null || id == dragged || dragged in unit.ancestors) return@flatMap emptyList()
        val bounds = editor.localBoundingBoxOf(coordinates)
        listOf(
            DropSlot(unit.parent, unit.index, bounds.top, bounds.left, unit.ancestors.size),
            DropSlot(unit.parent, unit.index + 1, bounds.bottom, bounds.left, unit.ancestors.size),
        )
    }
    val nearest = slots.minOfOrNull { abs(it.y - finger.y) } ?: return null
    val close = slots.filter { abs(it.y - finger.y) <= nearest + 1f }
    return when {
        finger.x < reorder.start.x - levelStep -> close.minBy { it.level }
        finger.x > reorder.start.x + levelStep -> close.maxBy { it.level }
        else -> close.firstOrNull { it.parent == draggedParent } ?: close.minBy { it.level }
    }
}

@Composable
internal fun Movable(
    state: SkrivaEditorState,
    id: BlockId,
    parent: BlockId?,
    index: Int,
    ancestors: List<BlockId>,
    draggable: Boolean,
    style: SkrivaEditorStyle,
    gripLabel: String,
    content: @Composable () -> Unit,
) {
    if (!state.reorderMode) {
        content()
        return
    }
    val unit = remember(id) { MovableUnit() }
    unit.parent = parent
    unit.index = index
    unit.ancestors = ancestors
    DisposableEffect(state, id, unit) {
        state.reorder.units[id] = unit
        onDispose { if (state.reorder.units[id] === unit) state.reorder.units.remove(id) }
    }
    val lifted = state.reorder.dragging == id
    Row(
        Modifier
            .onGloballyPositioned { unit.coordinates = it }
            .zIndex(if (lifted) 1f else 0f)
            .graphicsLayer {
                translationY = if (lifted) state.reorder.dragOffset else 0f
                shadowElevation = if (lifted) 6.dp.toPx() else 0f
                shape = LiftShape
            }
            .background(if (lifted) style.codeBackground else Color.Transparent, LiftShape),
    ) {
        if (draggable) Grip(state, id, gripLabel, style.handleColor)
        Box(Modifier.weight(1f)) { content() }
    }
}

@Composable
private fun Grip(state: SkrivaEditorState, id: BlockId, label: String, color: Color) {
    val haptics = LocalHapticFeedback.current
    val coordinates = remember { mutableStateOf<LayoutCoordinates?>(null) }
    val levelStep = with(LocalDensity.current) { ReorderLevelStep.toPx() }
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
                detectDragGestures(
                    onDragStart = { start ->
                        state.reorder.start = fingerInEditor(start) ?: Offset.Zero
                        state.reorder.dragOffset = 0f
                        state.reorder.dragging = id
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val finger = fingerInEditor(change.position) ?: return@detectDragGestures
                        state.reorder.dragOffset = finger.y - state.reorder.start.y
                        val slot = state.dropSlotAt(finger, id, levelStep)
                        if (slot != state.reorder.target) {
                            state.reorder.target = slot
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDragEnd = {
                        val slot = state.reorder.target
                        state.reorder.reset()
                        if (slot != null) state.edit { it.moveBlock(id, slot.parent, slot.index) }
                    },
                    onDragCancel = { state.reorder.reset() },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Image(SkrivaIcons.DragHandle, contentDescription = null, modifier = Modifier.size(20.dp), colorFilter = ColorFilter.tint(color))
    }
}

@Composable
internal fun BoxScope.ReorderIndicator(state: SkrivaEditorState, color: Color) {
    if (!state.reorderMode || state.reorder.dragging == null) return
    Box(
        Modifier.matchParentSize().drawBehind {
            val slot = state.reorder.target ?: return@drawBehind
            val thickness = 2.dp.toPx()
            drawRect(color, Offset(slot.left, slot.y - thickness / 2), Size(size.width - slot.left, thickness))
        },
    )
}

private val GripWidth = 24.dp
private val GripHeight = 24.dp
private val ReorderLevelStep = 24.dp
private val LiftShape = RoundedCornerShape(6.dp)
