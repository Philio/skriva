package dev.skriva.editor

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.skriva.core.Block
import dev.skriva.core.BlockId
import dev.skriva.core.EditorValue
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ReorderModeTest {

    private val threeParagraphs = valueOf(paragraph(1, "One"), paragraph(2, "Two"), paragraph(3, "Three"))

    @Test
    fun GIVEN_reorder_mode_is_off_WHEN_the_editor_shows_THEN_there_are_no_grips() = runComposeUiTest {
        editorShowing(threeParagraphs, reorder = false)

        onAllNodesWithContentDescription("Drag to move").assertCountEquals(0)
    }

    @Test
    fun GIVEN_reorder_mode_is_on_WHEN_the_editor_shows_THEN_each_paragraph_and_list_item_has_a_grip() = runComposeUiTest {
        val list: Block = bullets(10, item(11, paragraph(12, "A")), item(13, paragraph(14, "B")))
        editorShowing(valueOf(paragraph(1, "One"), list, paragraph(2, "Two")), reorder = true)

        onAllNodesWithContentDescription("Drag to move").assertCountEquals(4)
    }

    @Test
    fun GIVEN_reorder_mode_is_on_WHEN_the_first_paragraph_is_dragged_below_the_last_THEN_it_moves_to_the_end() = runComposeUiTest {
        val state = editorShowing(threeParagraphs, reorder = true)

        dragGrip(0, below = "Three")

        runOnIdle { assertEquals(listOf("Two", "Three", "One"), state.value.texts) }
    }

    @Test
    fun GIVEN_a_block_moved_by_dragging_WHEN_it_is_undone_THEN_the_order_is_restored() = runComposeUiTest {
        val state = editorShowing(threeParagraphs, reorder = true)
        dragGrip(0, below = "Three")

        runOnIdle { state.undo() }

        runOnIdle { assertEquals(listOf("One", "Two", "Three"), state.value.texts) }
    }

    @Test
    fun GIVEN_reorder_mode_is_on_WHEN_a_paragraph_is_tapped_THEN_the_caret_does_not_move() = runComposeUiTest {
        val state = editorShowing(threeParagraphs, reorder = true)

        onNodeWithText("Three").performTouchInput { click(center) }

        runOnIdle { assertEquals(BlockId(1), state.value.focus) }
    }

    private fun ComposeUiTest.editorShowing(value: EditorValue, reorder: Boolean): SkrivaEditorState {
        val state = SkrivaEditorState(value)
        state.reorderMode = reorder
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) }
        return state
    }

    private fun ComposeUiTest.dragGrip(index: Int, below: String) {
        val grip = onAllNodesWithContentDescription("Drag to move")[index]
        val start = grip.getBoundsInRoot()
        val target = onNodeWithText(below).getBoundsInRoot()
        val distance = target.bottom - (start.top + start.bottom) / 2f + 8.dp
        grip.performTouchInput {
            val step = distance.toPx() / 8f
            down(center)
            repeat(8) { moveBy(Offset(0f, step)) }
            up()
        }
    }
}
