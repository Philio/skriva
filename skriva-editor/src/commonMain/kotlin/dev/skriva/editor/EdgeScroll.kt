package dev.skriva.editor

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first

internal class EdgeDrag(private val state: SkrivaEditorState, private val edge: Float, private val follow: (Offset) -> Unit) {
    var pointer by mutableStateOf(Offset.Unspecified)
        private set

    fun moveTo(to: Offset) {
        pointer = to
        val content = state.contentView()
        follow(if (content == null) to else Offset(to.x, to.y.coerceIn(content.top, maxOf(content.top, content.bottom - 1f))))
    }

    fun overshoot(): Float {
        if (!pointer.isSpecified) return 0f
        val view = state.listView() ?: return 0f
        val content = state.contentView() ?: return 0f
        val top = maxOf(content.top, view.top + edge)
        val bottom = minOf(content.bottom, view.bottom - edge)
        return when {
            pointer.y < top -> pointer.y - top
            pointer.y > bottom -> pointer.y - bottom
            else -> 0f
        }
    }
}

internal suspend fun SkrivaEditorState.scrollAtEdges(scroll: LazyListState, perSecond: Float, fastest: Float) {
    snapshotFlow { edgeDrag }.collectLatest { drag ->
        if (drag == null) return@collectLatest
        while (true) {
            snapshotFlow { scroll.canScrollToward(drag.overshoot()) }.first { it }
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val over = drag.overshoot()
                if (!scroll.canScrollToward(over)) break
                scroll.scrollBy((over * perSecond).coerceIn(-fastest, fastest) * (now - last) / 1_000_000_000f)
                last = now
                drag.moveTo(drag.pointer)
            }
        }
    }
}

private fun LazyListState.canScrollToward(overshoot: Float): Boolean =
    overshoot < 0f && canScrollBackward || overshoot > 0f && canScrollForward
