package dev.skriva.editor

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import dev.skriva.core.BlockId
import dev.skriva.core.Position
import dev.skriva.core.selectRange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class AppleSelectionTest {

    @Test
    fun GIVEN_the_apple_look_WHEN_a_paragraph_is_tapped_THEN_no_caret_handle_shows() = runComposeUiTest {
        appleEditorShowing("Hello world")
        val text = onNodeWithText("Hello world")

        text.performTouchInput { click(text.layout().inside(1)) }

        onNodeWithTag(CaretHandleTag).assertDoesNotExist()
    }

    @Test
    fun GIVEN_the_apple_look_WHEN_a_word_is_long_pressed_THEN_the_caret_goes_there_without_selecting() = runComposeUiTest {
        val state = appleEditorShowing("Hello world")
        val text = onNodeWithText("Hello world")
        val layout = text.layout()

        text.performTouchInput {
            down(layout.inside(8))
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            up()
        }

        runOnIdle { assertEquals(8 to 8, state.value.selection.start to state.value.selection.end) }
    }

    @Test
    fun GIVEN_the_apple_look_WHEN_a_long_press_drags_THEN_the_caret_follows_the_finger() = runComposeUiTest {
        val state = appleEditorShowing("Hello world")
        val text = onNodeWithText("Hello world")
        val layout = text.layout()

        text.performTouchInput {
            down(layout.inside(1))
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            moveTo(layout.inside(8))
            up()
        }

        runOnIdle { assertEquals(8 to 8, state.value.selection.start to state.value.selection.end) }
    }

    @Test
    fun GIVEN_the_apple_look_WHEN_a_word_is_double_tapped_THEN_the_start_knob_is_above_the_line_and_the_end_knob_below() = runComposeUiTest {
        appleEditorShowing("Hello world")
        val text = onNodeWithText("Hello world")
        text.performTouchInput { doubleClick(text.layout().inside(8)) }

        val line = text.boundsOnScreen()
        val start = onNodeWithTag(SelectionStartHandleTag).boundsOnScreen()
        val end = onNodeWithTag(SelectionEndHandleTag).boundsOnScreen()

        assertTrue(start.top < line.top, "start handle top ${start.top} should be above the line top ${line.top}")
        assertTrue(end.bottom > line.bottom, "end handle bottom ${end.bottom} should be below the line bottom ${line.bottom}")
    }

    @Test
    fun GIVEN_the_apple_look_and_a_selected_word_WHEN_its_end_knob_is_dragged_from_just_below_it_THEN_the_selection_follows() = runComposeUiTest {
        val value = valueOf(paragraph(1, "First line"), paragraph(2, "Second line"), paragraph(3, "Third line"))
            .selectRange(Position(BlockId(1), 0), Position(BlockId(1), 5))
        val state = SkrivaEditorState(value)
        setContent {
            CompositionLocalProvider(LocalSelectionLook provides SelectionLook.Apple) {
                SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR))
            }
        }
        onNodeWithTag(EDITOR).requestFocus()
        val pitch = onNodeWithText("Third line").getBoundsInRoot().top - onNodeWithText("First line").getBoundsInRoot().top

        onNodeWithTag(SelectionEndHandleTag).performTouchInput {
            down(Offset(centerX, 18.dp.toPx()))
            moveBy(Offset(0f, pitch.toPx() / 2))
            moveBy(Offset(0f, pitch.toPx() / 2))
            up()
        }

        runOnIdle {
            assertEquals(Position(BlockId(1), 0), state.value.anchor)
            assertEquals(BlockId(3), state.value.focus)
        }
    }

    private fun ComposeUiTest.appleEditorShowing(text: String): SkrivaEditorState {
        val state = SkrivaEditorState(valueOf(paragraph(1, text)))
        setContent {
            CompositionLocalProvider(LocalSelectionLook provides SelectionLook.Apple) {
                SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR))
            }
        }
        return state
    }

    private fun SemanticsNodeInteraction.layout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        fetchSemanticsNode().config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        return results.single()
    }

    private fun TextLayoutResult.inside(offset: Int): Offset {
        val box = getBoundingBox(offset)
        return Offset(box.left + 1f, box.center.y)
    }
}
