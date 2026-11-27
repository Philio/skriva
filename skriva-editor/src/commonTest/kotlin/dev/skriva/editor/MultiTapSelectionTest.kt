package dev.skriva.editor

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class MultiTapSelectionTest {

    @Test
    fun GIVEN_a_paragraph_WHEN_it_is_triple_tapped_THEN_the_whole_paragraph_is_selected() = runComposeUiTest {
        val state = editorShowing("Hello brave world")
        val text = onNodeWithText("Hello brave world")
        val point = text.layout().inside(8)

        text.performTouchInput {
            repeat(3) {
                down(point)
                advanceEventTime(30)
                up()
                advanceEventTime(60)
            }
        }

        runOnIdle { assertEquals(0 to 17, state.value.selection.min to state.value.selection.max) }
    }

    @Test
    fun GIVEN_a_double_tap_held_WHEN_it_drags_into_the_next_word_THEN_the_selection_grows_by_whole_words() = runComposeUiTest {
        val state = editorShowing("Hello world")
        val text = onNodeWithText("Hello world")
        val layout = text.layout()

        text.performTouchInput {
            down(layout.inside(1))
            advanceEventTime(30)
            up()
            advanceEventTime(60)
            down(layout.inside(1))
            moveTo(layout.inside(4))
            moveTo(layout.inside(8))
            up()
        }

        runOnIdle { assertEquals(0 to 11, state.value.selection.min to state.value.selection.max) }
    }

    @Test
    fun GIVEN_two_slow_taps_WHEN_they_land_THEN_only_the_caret_moves() = runComposeUiTest {
        val state = editorShowing("Hello world")
        val text = onNodeWithText("Hello world")
        val point = text.layout().inside(8)

        text.performTouchInput {
            down(point)
            advanceEventTime(30)
            up()
            advanceEventTime(viewConfiguration.doubleTapTimeoutMillis + 200)
            down(point)
            advanceEventTime(30)
            up()
        }

        runOnIdle { assertEquals(8 to 8, state.value.selection.min to state.value.selection.max) }
    }

    private fun ComposeUiTest.editorShowing(text: String): SkrivaEditorState {
        val state = SkrivaEditorState(valueOf(paragraph(1, text)))
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) }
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
