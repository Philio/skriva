package dev.skriva.editor

import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.skriva.core.BlockId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class EditorInputConnectionTest {

    @Test
    fun GIVEN_a_focused_editor_WHEN_the_keyboard_composes_then_commits_THEN_the_word_is_in_the_block() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hi "), caret = 3))
        val connection = focusedConnection(state)

        runOnIdle {
            connection.setComposingText("wor", 1)
            connection.setComposingText("world", 1)
            connection.commitText("world", 1)
        }

        runOnIdle { assertEquals(listOf("Hi world"), state.value.texts) }
    }

    @Test
    fun GIVEN_a_caret_at_the_start_of_the_second_paragraph_WHEN_the_keyboard_deletes_before_it_THEN_the_paragraphs_join() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello"), paragraph(2, "world"), focus = 2))
        val connection = focusedConnection(state)

        runOnIdle { connection.deleteSurroundingText(1, 0) }

        runOnIdle { assertEquals(listOf("Helloworld"), state.value.texts) }
    }

    @Test
    fun GIVEN_a_caret_at_the_start_of_the_second_paragraph_WHEN_the_keyboard_sends_a_delete_key_THEN_the_paragraphs_join() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello"), paragraph(2, "world"), focus = 2))
        val connection = focusedConnection(state)

        runOnIdle { connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL)) }

        runOnIdle { assertEquals(listOf("Helloworld"), state.value.texts) }
    }

    @Test
    fun GIVEN_a_paragraph_WHEN_the_keyboard_sends_an_enter_key_THEN_it_splits() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello"), caret = 2))
        val connection = focusedConnection(state)

        runOnIdle { connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER)) }

        runOnIdle {
            assertEquals(listOf("He", "llo"), state.value.texts)
            assertEquals(BlockId(2), state.value.focus)
        }
    }

    @Test
    fun GIVEN_two_paragraphs_WHEN_the_keyboard_reads_around_the_cursor_THEN_it_only_sees_the_focused_block() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "First"), paragraph(2, "Second"), focus = 2, caret = 3))
        val connection = focusedConnection(state)

        val around = runOnIdle { connection.getTextBeforeCursor(100, 0).toString() to connection.getTextAfterCursor(100, 0).toString() }

        assertEquals("Sec" to "ond", around)
    }

    @Test
    fun GIVEN_a_focused_block_WHEN_the_keyboard_connects_THEN_it_is_told_the_selection_and_that_text_is_multi_line() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello"), caret = 4))
        val info = EditorInfo()

        focusedConnection(state, info)

        assertEquals(4, info.initialSelStart)
        assertEquals(4, info.initialSelEnd)
        assertTrue(info.inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE != 0)
    }

    private fun ComposeUiTest.focusedConnection(
        state: SkrivaEditorState,
        info: EditorInfo = EditorInfo(),
    ): InputConnection {
        lateinit var view: View
        setContent {
            view = LocalView.current
            SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR))
        }
        onNodeWithTag(EDITOR).requestFocus()
        return runOnIdle { requireNotNull(view.onCreateInputConnection(info)) }
    }
}
