package dev.skriva.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.text.TextRange
import dev.skriva.core.BlockId
import dev.skriva.core.BulletList
import dev.skriva.core.Document
import dev.skriva.core.Mark
import dev.skriva.core.MarkRange
import dev.skriva.core.Paragraph
import dev.skriva.core.TaskList
import dev.skriva.core.TextRegion
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class SkrivaEditorTest {

    @Test
    fun GIVEN_an_empty_paragraph_WHEN_text_is_typed_THEN_the_paragraph_shows_it() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "")))
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) }

        onNodeWithTag(EDITOR).performTextInput("Hello")

        onNodeWithText("Hello").assertIsDisplayed()
    }

    @Test
    fun GIVEN_a_state_made_from_a_document_WHEN_text_is_typed_THEN_it_goes_at_the_start_of_the_first_paragraph() = runComposeUiTest {
        val state = SkrivaEditorState(Document(listOf(paragraph(1, "world"), paragraph(2, "again"))))
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) }

        onNodeWithTag(EDITOR).performTextInput("Hello ")

        onNodeWithText("Hello world").assertIsDisplayed()
    }

    @Test
    fun GIVEN_a_paragraph_WHEN_enter_is_pressed_THEN_the_caret_moves_to_a_new_block() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello"), caret = 5))
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) }
        onNodeWithTag(EDITOR).requestFocus()

        onNodeWithTag(EDITOR).performKeyInput { pressKey(Key.Enter) }

        runOnIdle {
            assertEquals(listOf("Hello", ""), state.value.texts)
            assertEquals(BlockId(2), state.value.focus)
        }
    }

    @Test
    fun GIVEN_two_paragraphs_WHEN_backspace_is_pressed_at_the_start_of_the_second_THEN_they_join() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello"), paragraph(2, "world"), focus = 2))
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) }
        onNodeWithTag(EDITOR).requestFocus()

        onNodeWithTag(EDITOR).performKeyInput { pressKey(Key.Backspace) }

        onNodeWithText("Helloworld").assertIsDisplayed()
    }

    @Test
    fun GIVEN_a_paragraph_WHEN_a_character_key_is_pressed_THEN_it_is_inserted_at_the_caret() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "ab"), caret = 2))
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) }
        onNodeWithTag(EDITOR).requestFocus()

        onNodeWithTag(EDITOR).performKeyInput { pressKey(Key.C) }

        onNodeWithText("abc").assertIsDisplayed()
    }

    @Test
    fun GIVEN_two_paragraphs_WHEN_the_second_is_tapped_THEN_it_receives_the_caret() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "First"), paragraph(2, "Second")))
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) }

        onNodeWithText("Second").performClick()

        runOnIdle { assertEquals(BlockId(2), state.value.focus) }
    }

    @Test
    fun GIVEN_a_divider_between_paragraphs_WHEN_the_editor_is_shown_THEN_both_paragraphs_are_displayed() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Above"), divider(2), paragraph(3, "Below")))

        setContent { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) }

        onNodeWithText("Above").assertIsDisplayed()
        onNodeWithText("Below").assertIsDisplayed()
    }

    @Test
    fun GIVEN_a_caret_at_the_end_of_a_list_item_WHEN_enter_is_pressed_THEN_a_new_item_follows() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(bullets(1, item(2, paragraph(3, "One"))), focus = 3, caret = 3))
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) }
        onNodeWithTag(EDITOR).requestFocus()

        onNodeWithTag(EDITOR).performKeyInput { pressKey(Key.Enter) }

        runOnIdle { assertEquals(2, (state.value.document.blocks.single() as BulletList).children.size) }
    }

    @Test
    fun GIVEN_an_unchecked_task_WHEN_its_checkbox_is_tapped_THEN_it_is_checked() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(tasks(1, task(2, paragraph(3, "To do"))), focus = 3))
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) }

        onNode(isToggleable()).performClick()

        runOnIdle { assertTrue((state.value.document.blocks.single() as TaskList).children.single().checked) }
    }

    @Test
    fun GIVEN_a_custom_checkbox_WHEN_its_task_is_tapped_THEN_it_draws_the_task_and_ticks_it() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(tasks(1, task(2, paragraph(3, "To do"))), focus = 3))
        setContent {
            SkrivaEditor(state, TestEditorColors, checkbox = { checked, onCheckedChange ->
                BasicText(if (checked) "Done" else "Open", Modifier.clickable { onCheckedChange?.invoke(!checked) })
            })
        }

        onNodeWithText("Open").performClick()

        onNodeWithText("Done").assertExists()
        runOnIdle { assertTrue((state.value.document.blocks.single() as TaskList).children.single().checked) }
    }

    @Test
    fun GIVEN_a_selected_word_WHEN_control_B_is_pressed_THEN_it_becomes_bold() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello world")))
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) }
        onNodeWithTag(EDITOR).requestFocus()
        onNodeWithTag(EDITOR).performTextInputSelection(TextRange(0, 5))

        onNodeWithTag(EDITOR).performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.B) } }

        runOnIdle {
            assertEquals(listOf(MarkRange(0, 5, Mark.Bold)), (state.value.document.blocks.single() as Paragraph).content.marks)
        }
    }

    @Test
    fun GIVEN_a_second_list_item_WHEN_tab_is_pressed_THEN_it_nests_under_the_first() = runComposeUiTest {
        val state = SkrivaEditorState(
            valueOf(bullets(1, item(2, paragraph(3, "One")), item(4, paragraph(5, "Two"))), focus = 5),
        )
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) }
        onNodeWithTag(EDITOR).requestFocus()

        onNodeWithTag(EDITOR).performKeyInput { pressKey(Key.Tab) }

        runOnIdle {
            val list = state.value.document.blocks.single() as BulletList
            assertEquals(1, list.children.size)
            assertEquals(2, list.children.single().children.size)
        }
    }

    @Test
    fun GIVEN_a_paragraph_WHEN_a_word_is_double_tapped_THEN_the_word_is_selected() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello world")))
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) }

        onNodeWithText("Hello world").performTouchInput { doubleClick(Offset(10f, centerY)) }

        runOnIdle { assertEquals(TextRegion(0, 5), state.value.selection) }
    }

    @Test
    fun GIVEN_a_task_WHEN_shown_THEN_its_checkbox_is_centred_on_the_first_line_of_its_text() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(tasks(1, task(2, paragraph(3, "Buy milk")))))
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) }

        val box = onNode(isToggleable()).getBoundsInRoot()
        val text = onNodeWithText("Buy milk").getBoundsInRoot()

        assertEquals(((text.top + text.bottom) / 2).value, ((box.top + box.bottom) / 2).value, 0.5f)
    }
}
