package dev.skriva.editor

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.skriva.core.BlockId
import dev.skriva.core.Position
import dev.skriva.core.TextRegion
import dev.skriva.core.selectRange
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class SelectionGestureTest {

    @Test
    fun GIVEN_two_paragraphs_WHEN_a_long_press_drags_from_the_first_into_the_second_THEN_the_selection_spans_both() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "First line"), paragraph(2, "Second line")))
        setContent { AndroidLook { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) } }
        val first = onNodeWithText("First line").fetchSemanticsNode().boundsInRoot
        val second = onNodeWithText("Second line").fetchSemanticsNode().boundsInRoot

        onNodeWithText("First line").performTouchInput {
            down(Offset(5f, centerY))
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            moveTo(Offset(second.center.x - first.left, second.center.y - first.top))
            up()
        }

        runOnIdle {
            assertEquals(BlockId(1), state.value.anchor?.block)
            assertEquals(BlockId(2), state.value.focus)
        }
    }

    @Test
    fun GIVEN_a_paragraph_WHEN_a_word_is_long_pressed_and_released_THEN_the_word_stays_selected() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello world")))
        setContent { AndroidLook { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) } }

        onNodeWithText("Hello world").performTouchInput { longClick(Offset(10f, centerY)) }

        runOnIdle { assertEquals(TextRegion(0, 5), state.value.selection) }
    }

    @Test
    fun GIVEN_a_selected_word_WHEN_its_end_handle_is_dragged_into_the_next_paragraph_THEN_the_selection_spans_both() = runComposeUiTest {
        val value = valueOf(paragraph(1, "First line"), paragraph(2, "Second line"))
            .selectRange(Position(BlockId(1), 0), Position(BlockId(1), 5))
        val state = SkrivaEditorState(value)
        setContent { AndroidLook { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) } }
        onNodeWithTag(EDITOR).requestFocus()
        val first = onNodeWithText("First line").fetchSemanticsNode().boundsInRoot
        val second = onNodeWithText("Second line").fetchSemanticsNode().boundsInRoot

        onNodeWithTag(SelectionEndHandleTag).performTouchInput {
            down(center)
            moveBy(Offset(0f, (second.center.y - first.center.y) / 2))
            moveBy(Offset(0f, (second.center.y - first.center.y) / 2))
            up()
        }

        runOnIdle {
            assertEquals(BlockId(1), state.value.anchor?.block)
            assertEquals(BlockId(2), state.value.focus)
        }
    }

    @Test
    fun GIVEN_a_selection_WHEN_its_end_handle_is_held_still_and_then_dragged_THEN_the_selection_follows_the_handle() = runComposeUiTest {
        val value = valueOf(paragraph(1, "First line"), paragraph(2, "Second line"), paragraph(3, "Third line"))
            .selectRange(Position(BlockId(1), 1), Position(BlockId(1), 4))
        val state = SkrivaEditorState(value)
        setContent { AndroidLook { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) } }
        onNodeWithTag(EDITOR).requestFocus()
        val first = onNodeWithText("First line").fetchSemanticsNode().boundsInRoot
        val third = onNodeWithText("Third line").fetchSemanticsNode().boundsInRoot

        onNodeWithTag(SelectionEndHandleTag).performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            moveBy(Offset(0f, (third.center.y - first.center.y) / 2))
            moveBy(Offset(0f, (third.center.y - first.center.y) / 2))
            up()
        }

        runOnIdle {
            assertEquals(Position(BlockId(1), 1), state.value.anchor)
            assertEquals(BlockId(3), state.value.focus)
        }
    }

    @Test
    fun GIVEN_a_selected_word_WHEN_its_end_handle_is_dragged_from_just_below_the_drawn_handle_THEN_the_selection_follows() = runComposeUiTest {
        val value = valueOf(paragraph(1, "First line"), paragraph(2, "Second line"), paragraph(3, "Third line"))
            .selectRange(Position(BlockId(1), 0), Position(BlockId(1), 5))
        val state = SkrivaEditorState(value)
        setContent { AndroidLook { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) } }
        onNodeWithTag(EDITOR).requestFocus()
        val pitch = onNodeWithText("Third line").getBoundsInRoot().top - onNodeWithText("First line").getBoundsInRoot().top

        onNodeWithTag(SelectionEndHandleTag).performTouchInput {
            down(Offset(11.dp.toPx(), 32.dp.toPx()))
            moveBy(Offset(0f, pitch.toPx() / 2))
            moveBy(Offset(0f, pitch.toPx() / 2))
            up()
        }

        runOnIdle {
            assertEquals(Position(BlockId(1), 0), state.value.anchor)
            assertEquals(BlockId(3), state.value.focus)
        }
    }

    @Test
    fun GIVEN_a_selected_word_WHEN_its_start_handle_is_dragged_from_just_below_the_drawn_handle_THEN_the_selection_follows() = runComposeUiTest {
        val value = valueOf(paragraph(1, "First line"), paragraph(2, "Second line"), paragraph(3, "Third line"))
            .selectRange(Position(BlockId(1), 6), Position(BlockId(1), 10))
        val state = SkrivaEditorState(value)
        setContent { AndroidLook { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) } }
        onNodeWithTag(EDITOR).requestFocus()
        val pitch = onNodeWithText("Third line").getBoundsInRoot().top - onNodeWithText("First line").getBoundsInRoot().top

        onNodeWithTag(SelectionStartHandleTag).performTouchInput {
            down(Offset(width - 11.dp.toPx(), 32.dp.toPx()))
            moveBy(Offset(0f, pitch.toPx() / 2))
            moveBy(Offset(0f, pitch.toPx() / 2))
            up()
        }

        runOnIdle {
            assertEquals(Position(BlockId(1), 10), state.value.anchor)
            assertEquals(BlockId(3), state.value.focus)
        }
    }

    @Test
    fun GIVEN_a_selected_word_WHEN_its_end_handle_is_dragged_into_the_middle_of_the_next_word_THEN_the_selection_grows_to_the_end_of_that_word() = runComposeUiTest {
        val state = wordsSelected(look = SelectionLook.Android, end = 5)

        dragEndHandle(state = state, from = 5, to = listOf(9))

        runOnIdle { assertEquals(TextRegion(0, 15), state.value.selection) }
    }

    @Test
    fun GIVEN_two_selected_words_WHEN_the_end_handle_is_dragged_back_into_the_second_THEN_the_selection_shrinks_by_character() = runComposeUiTest {
        val state = wordsSelected(look = SelectionLook.Android, end = 15)

        dragEndHandle(state = state, from = 15, to = listOf(12))

        runOnIdle { assertEquals(TextRegion(0, 12), state.value.selection) }
    }

    @Test
    fun GIVEN_a_selection_shrunk_into_a_word_WHEN_the_end_handle_grows_it_within_that_word_THEN_it_grows_by_character() = runComposeUiTest {
        val state = wordsSelected(look = SelectionLook.Android, end = 15)

        dragEndHandle(state = state, from = 15, to = listOf(12, 14))

        runOnIdle { assertEquals(TextRegion(0, 14), state.value.selection) }
    }

    @Test
    fun GIVEN_the_apple_look_WHEN_the_end_handle_is_dragged_into_the_middle_of_the_next_word_THEN_the_selection_grows_by_character() = runComposeUiTest {
        val state = wordsSelected(look = SelectionLook.Apple, end = 5)

        dragEndHandle(state = state, from = 5, to = listOf(9))

        runOnIdle { assertEquals(TextRegion(0, 9), state.value.selection) }
    }

    private fun ComposeUiTest.wordsSelected(look: SelectionLook, end: Int): SkrivaEditorState {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello wonderful world")).selectRange(Position(BlockId(1), 0), Position(BlockId(1), end)))
        setContent {
            CompositionLocalProvider(LocalSelectionLook provides look) { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) }
        }
        onNodeWithTag(EDITOR).requestFocus()
        return state
    }

    private fun ComposeUiTest.dragEndHandle(state: SkrivaEditorState, from: Int, to: List<Int>) {
        val x = runOnIdle { (0..21).associateWith { offset -> state.caretRectInEditor(Position(BlockId(1), offset))!!.left } }
        onNodeWithTag(SelectionEndHandleTag).performTouchInput {
            down(center)
            to.fold(from) { at, next ->
                moveBy(Offset(x.getValue(next) - x.getValue(at), 0f))
                next
            }
            up()
        }
    }
}
