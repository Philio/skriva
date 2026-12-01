package dev.skriva.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import dev.skriva.core.ListKind
import dev.skriva.core.TextRegion
import dev.skriva.core.commitText
import dev.skriva.core.listKind
import dev.skriva.core.setSelection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class UndoRedoTest {

    @Test
    fun GIVEN_no_edits_WHEN_the_editor_shows_THEN_there_is_nothing_to_undo_or_redo() = runComposeUiTest {
        val state = editorWithToolbar()

        runOnIdle {
            assertFalse(state.canUndo)
            assertFalse(state.canRedo)
        }
    }

    @Test
    fun GIVEN_a_list_made_from_the_toolbar_WHEN_undone_then_redone_THEN_the_list_goes_and_comes_back() = runComposeUiTest {
        val state = editorWithToolbar()
        onNodeWithContentDescription("Bulleted list").performScrollTo().performClick()

        runOnIdle { state.undo() }

        runOnIdle { assertNull(state.value.listKind) }
        runOnIdle {
            assertTrue(state.canRedo)
            state.redo()
        }
        runOnIdle { assertEquals(ListKind.Bullet, state.value.listKind) }
    }

    @Test
    fun GIVEN_typed_text_WHEN_ctrl_z_then_ctrl_shift_z_are_pressed_THEN_the_text_goes_and_comes_back() = runComposeUiTest {
        val state = editorWithToolbar()
        val editor = onNodeWithTag(EDITOR)
        editor.requestFocus()
        editor.performTextInput("x")

        editor.performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.Z) } }

        runOnIdle { assertEquals(listOf("Hello world"), state.value.texts) }
        editor.performKeyInput { withKeyDown(Key.CtrlLeft) { withKeyDown(Key.ShiftLeft) { pressKey(Key.Z) } } }
        runOnIdle { assertEquals(listOf("xHello world"), state.value.texts) }
    }

    @Test
    fun GIVEN_input_backspaces_that_select_the_letter_before_the_caret_then_delete_it_WHEN_undone_THEN_the_letters_come_back_with_the_caret_after_them() {
        val state = SkrivaEditorState(valueOf(paragraph(1, "abc"), caret = 3))
        repeat(2) {
            state.editFromInput { it.setSelection(it.selection.start - 1, it.selection.start) }
            state.editFromInput { it.commitText("") }
        }

        state.undo()

        assertEquals(listOf("abc"), state.value.texts)
        assertEquals(TextRegion.caret(3), state.value.selection)
        assertFalse(state.canUndo)
    }

    private fun ComposeUiTest.editorWithToolbar(): SkrivaEditorState {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello world")))
        setContent {
            Column {
                SkrivaToolbar(state, TestToolbarColors, config = TestConfig)
                SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR))
            }
        }
        return state
    }
}
