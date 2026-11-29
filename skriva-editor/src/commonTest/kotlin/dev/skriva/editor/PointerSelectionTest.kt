package dev.skriva.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import dev.skriva.core.BlockId
import dev.skriva.core.TextRegion
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class PointerSelectionTest {

    @Test
    fun GIVEN_a_long_pressed_word_WHEN_the_drag_goes_backwards_THEN_the_pressed_word_stays_selected_and_whole_words_are_added() = runComposeUiTest {
        val state = editorShowing("Hello world")
        val text = onNodeWithText("Hello world")
        val layout = text.layout()

        text.performTouchInput {
            down(layout.inside(8))
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            moveTo(layout.inside(1))
            up()
        }

        runOnIdle { assertEquals(0 to 11, state.value.selection.min to state.value.selection.max) }
    }

    @Test
    fun GIVEN_a_long_pressed_word_WHEN_the_finger_wobbles_inside_it_THEN_the_whole_word_stays_selected() = runComposeUiTest {
        val state = editorShowing("Hello world")
        val text = onNodeWithText("Hello world")
        val layout = text.layout()

        text.performTouchInput {
            down(layout.inside(8))
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            moveTo(layout.inside(9))
            moveTo(layout.inside(7))
            up()
        }

        runOnIdle { assertEquals(6 to 11, state.value.selection.min to state.value.selection.max) }
    }

    @Test
    fun GIVEN_a_long_pressed_word_WHEN_the_drag_goes_forwards_into_the_next_word_THEN_the_whole_next_word_is_added() = runComposeUiTest {
        val state = editorShowing("Hello world")
        val text = onNodeWithText("Hello world")
        val layout = text.layout()

        text.performTouchInput {
            down(layout.inside(1))
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            moveTo(layout.inside(8))
            up()
        }

        runOnIdle { assertEquals(0 to 11, state.value.selection.min to state.value.selection.max) }
    }

    @Test
    fun GIVEN_a_paragraph_WHEN_the_mouse_drags_across_it_THEN_the_selection_runs_from_the_pressed_character() = runComposeUiTest {
        val state = editorShowing("Hello world")
        val text = onNodeWithText("Hello world")
        val layout = text.layout()

        text.performMouseInput {
            moveTo(layout.inside(2))
            press()
            moveTo(layout.inside(5))
            moveTo(layout.inside(8))
            release()
        }

        runOnIdle { assertEquals(2 to 8, state.value.selection.start to state.value.selection.end) }
    }

    @Test
    fun GIVEN_a_paragraph_WHEN_the_mouse_clicks_inside_a_word_THEN_the_caret_goes_exactly_there() = runComposeUiTest {
        val state = editorShowing("Hello world")
        val text = onNodeWithText("Hello world")
        val layout = text.layout()

        text.performMouseInput { click(layout.inside(3)) }

        runOnIdle { assertEquals(3 to 3, state.value.selection.start to state.value.selection.end) }
    }

    @Test
    fun GIVEN_a_tapped_paragraph_WHEN_the_caret_handle_is_dragged_THEN_the_caret_moves_to_where_it_is_dropped() = runComposeUiTest {
        val state = editorShowing("Hello world")
        val text = onNodeWithText("Hello world")
        val layout = text.layout()
        text.performTouchInput { click(layout.inside(1)) }

        onNodeWithTag(CaretHandleTag).performTouchInput {
            down(center)
            moveBy(Offset((layout.inside(8).x - layout.inside(1).x) / 2, 0f))
            moveBy(Offset((layout.inside(8).x - layout.inside(1).x) / 2, 0f))
            up()
        }

        runOnIdle { assertEquals(8 to 8, state.value.selection.start to state.value.selection.end) }
    }

    @Test
    fun GIVEN_a_tapped_paragraph_WHEN_text_is_typed_THEN_the_caret_handle_hides() = runComposeUiTest {
        editorShowing("Hello world")
        val text = onNodeWithText("Hello world")
        text.performTouchInput { click(text.layout().inside(1)) }
        onNodeWithTag(CaretHandleTag).assertExists()

        onNodeWithTag(EDITOR).performTextInput("x")

        onNodeWithTag(CaretHandleTag).assertDoesNotExist()
    }

    @Test
    fun GIVEN_a_tapped_paragraph_WHEN_four_seconds_pass_THEN_the_caret_handle_hides() = runComposeUiTest {
        editorShowing("Hello world")
        val text = onNodeWithText("Hello world")
        text.performTouchInput { click(text.layout().inside(1)) }

        mainClock.advanceTimeBy(3500)
        onNodeWithTag(CaretHandleTag).assertExists()
        mainClock.advanceTimeBy(600)

        onNodeWithTag(CaretHandleTag).assertDoesNotExist()
    }

    @Test
    fun GIVEN_a_caret_handle_about_to_hide_WHEN_the_text_is_tapped_again_THEN_it_stays_another_four_seconds() = runComposeUiTest {
        editorShowing("Hello world")
        val text = onNodeWithText("Hello world")
        text.performTouchInput { click(text.layout().inside(1)) }
        mainClock.advanceTimeBy(3000)

        text.performTouchInput { click(text.layout().inside(1)) }
        mainClock.advanceTimeBy(3000)
        onNodeWithTag(CaretHandleTag).assertExists()
        mainClock.advanceTimeBy(1100)

        onNodeWithTag(CaretHandleTag).assertDoesNotExist()
    }

    @Test
    fun GIVEN_a_caret_handle_about_to_hide_WHEN_it_is_tapped_THEN_it_stays_another_four_seconds() = runComposeUiTest {
        editorShowing("Hello world")
        val text = onNodeWithText("Hello world")
        text.performTouchInput { click(text.layout().inside(1)) }
        mainClock.advanceTimeBy(3000)

        onNodeWithTag(CaretHandleTag).performTouchInput { click(center) }
        mainClock.advanceTimeBy(3000)
        onNodeWithTag(CaretHandleTag).assertExists()
        mainClock.advanceTimeBy(1100)

        onNodeWithTag(CaretHandleTag).assertDoesNotExist()
    }

    @Test
    fun GIVEN_the_caret_handle_being_dragged_WHEN_four_seconds_pass_THEN_it_stays_until_four_seconds_after_release() = runComposeUiTest {
        editorShowing("Hello world")
        val text = onNodeWithText("Hello world")
        val layout = text.layout()
        text.performTouchInput { click(layout.inside(1)) }
        val step = Offset(layout.inside(8).x - layout.inside(1).x, 0f)

        onNodeWithTag(CaretHandleTag).performTouchInput {
            down(center)
            moveBy(step)
        }
        mainClock.advanceTimeBy(5000)
        onNodeWithTag(CaretHandleTag).assertExists()
        onNodeWithTag(CaretHandleTag).performTouchInput { up() }
        mainClock.advanceTimeBy(3500)
        onNodeWithTag(CaretHandleTag).assertExists()
        mainClock.advanceTimeBy(600)

        onNodeWithTag(CaretHandleTag).assertDoesNotExist()
    }

    @Test
    fun GIVEN_a_long_press_WHEN_it_drags_into_the_next_word_THEN_a_long_press_tick_is_followed_by_handle_move_ticks() = runComposeUiTest {
        val haptics = RecordingHaptics()
        editorShowing("Hello world", haptics)
        val text = onNodeWithText("Hello world")
        val layout = text.layout()

        text.performTouchInput {
            down(layout.inside(1))
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            moveTo(layout.inside(8))
            up()
        }

        runOnIdle {
            assertEquals(HapticFeedbackType.LongPress, haptics.performed.first())
            assertTrue(HapticFeedbackType.TextHandleMove in haptics.performed.drop(1))
        }
    }

    @Test
    fun GIVEN_a_tapped_paragraph_WHEN_the_caret_handle_moves_to_another_character_THEN_it_ticks() = runComposeUiTest {
        val haptics = RecordingHaptics()
        editorShowing("Hello world", haptics)
        val text = onNodeWithText("Hello world")
        val layout = text.layout()
        text.performTouchInput { click(layout.inside(1)) }

        onNodeWithTag(CaretHandleTag).performTouchInput {
            down(center)
            moveBy(Offset(layout.inside(8).x - layout.inside(1).x, 0f))
            up()
        }

        runOnIdle { assertEquals(listOf(HapticFeedbackType.TextHandleMove), haptics.performed.distinct()) }
    }

    @Test
    fun GIVEN_a_tapped_paragraph_WHEN_the_caret_handle_is_dragged_from_just_below_the_drawn_handle_THEN_the_caret_follows() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello world"), paragraph(2, "Second line")))
        setContent { AndroidLook { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) } }
        val text = onNodeWithText("Hello world")
        val layout = text.layout()
        text.performTouchInput { click(layout.inside(1)) }
        val handle = onNodeWithTag(CaretHandleTag).boundsOnScreen()
        val second = onNodeWithText("Second line").boundsOnScreen()

        onNodeWithTag(CaretHandleTag).performTouchInput {
            down(Offset(centerX + 15.dp.toPx(), second.center.y - handle.top))
            moveBy(Offset(layout.inside(8).x - layout.inside(1).x, 0f))
            up()
        }

        runOnIdle {
            assertEquals(BlockId(1), state.value.focus)
            assertEquals(TextRegion.caret(8), state.value.selection)
        }
    }

    @Test
    fun GIVEN_a_bar_laid_over_the_editor_below_the_caret_line_WHEN_the_caret_droplet_is_dragged_THEN_the_caret_moves() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello world")))
        var pressed = false
        setContent {
            AndroidLook {
                Box(Modifier.fillMaxSize()) {
                    SkrivaEditor(state, TestEditorColors, Modifier.fillMaxSize().testTag(EDITOR))
                    Box(Modifier.padding(top = 24.dp).fillMaxWidth().height(80.dp).clickable { pressed = true })
                }
            }
        }
        val text = onNodeWithText("Hello world")
        val layout = text.layout()
        text.performTouchInput { click(layout.inside(1)) }

        onNodeWithTag(CaretHandleTag).performTouchInput {
            down(center)
            moveBy(Offset(layout.inside(8).x - layout.inside(1).x, 0f))
            up()
        }

        runOnIdle {
            assertEquals(TextRegion.caret(8), state.value.selection)
            assertEquals(false, pressed)
        }
    }

    private class RecordingHaptics : HapticFeedback {
        val performed = mutableListOf<HapticFeedbackType>()

        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            performed += hapticFeedbackType
        }
    }

    private fun ComposeUiTest.editorShowing(text: String, haptics: HapticFeedback? = null): SkrivaEditorState {
        val state = SkrivaEditorState(valueOf(paragraph(1, text)))
        setContent {
            AndroidLook {
            if (haptics == null) {
                SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR))
            } else {
                CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                    SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR))
                }
            }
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
