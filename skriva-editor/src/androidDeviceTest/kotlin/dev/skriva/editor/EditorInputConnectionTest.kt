package dev.skriva.editor

import android.content.ClipDescription
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputContentInfo
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.skriva.core.BlockId
import dev.skriva.core.CodeBlock
import dev.skriva.core.InlineContent
import dev.skriva.core.Position
import dev.skriva.core.TextRegion
import dev.skriva.core.focusAt
import dev.skriva.core.selectRange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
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
    fun GIVEN_a_caret_at_the_start_of_the_second_paragraph_WHEN_the_keyboard_deletes_into_the_first_THEN_the_keyboard_keeps_going_without_a_restart() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello"), paragraph(2, "world"), focus = 2))
        val connection = focusedConnection(state)
        val keyboard = runOnIdle { KeyboardView(state) }

        runOnIdle { connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL)) }

        runOnIdle { assertFalse(keyboard.needsRestart()) }
    }

    @Test
    fun GIVEN_a_caret_in_the_second_paragraph_WHEN_a_tap_moves_it_into_the_first_THEN_the_keyboard_restarts() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello"), paragraph(2, "world"), focus = 2))
        focusedConnection(state)
        val keyboard = runOnIdle { KeyboardView(state) }

        runOnIdle { state.edit { it.focusAt(BlockId(1), 2) } }

        runOnIdle { assertTrue(keyboard.needsRestart()) }
    }

    @Test
    fun GIVEN_a_paragraph_after_a_code_block_WHEN_the_keyboard_deletes_into_the_code_THEN_it_keeps_going_and_switches_to_code_settings_once_let_go() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(CodeBlock(BlockId(1), InlineContent("val x")), paragraph(2, "y"), focus = 2))
        val connection = focusedConnection(state)
        val keyboard = runOnIdle { KeyboardView(state) }

        runOnIdle { connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL)) }

        runOnIdle {
            assertFalse(keyboard.needsRestart())
            assertTrue(keyboard.settingsOutdated)
        }
    }

    @Test
    fun GIVEN_a_caret_in_a_paragraph_WHEN_a_tap_moves_it_into_a_code_block_THEN_the_keyboard_restarts_with_code_settings() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(CodeBlock(BlockId(1), InlineContent("val x")), paragraph(2, "y"), focus = 2))
        focusedConnection(state)
        val keyboard = runOnIdle { KeyboardView(state) }

        runOnIdle { state.edit { it.focusAt(BlockId(1), 2) } }

        runOnIdle {
            assertTrue(keyboard.needsRestart())
            assertFalse(keyboard.settingsOutdated)
        }
    }

    @Test
    fun GIVEN_a_selection_across_two_paragraphs_WHEN_the_keyboard_connects_THEN_it_sees_a_caret_where_the_selection_ends() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello"), paragraph(2, "world")).selectRange(Position(BlockId(1), 2), Position(BlockId(2), 3)))
        val info = EditorInfo()
        val connection = focusedConnection(state, info)

        val seen = runOnIdle {
            listOf(connection.getSelectedText(0), connection.getTextBeforeCursor(100, 0), connection.getTextAfterCursor(100, 0))
        }

        assertEquals(listOf(null, "\nwor", "ld"), seen.map { it?.toString() })
        assertEquals(4 to 4, info.initialSelStart to info.initialSelEnd)
    }

    @Test
    fun GIVEN_a_selection_across_two_paragraphs_WHEN_the_keyboard_deletes_THEN_the_whole_selection_goes() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello"), paragraph(2, "world")).selectRange(Position(BlockId(1), 2), Position(BlockId(2), 3)))
        val connection = focusedConnection(state)

        runOnIdle { connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL)) }

        runOnIdle { assertEquals(listOf("Held"), state.value.texts) }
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
    fun GIVEN_two_paragraphs_WHEN_the_keyboard_reads_around_the_cursor_THEN_it_sees_the_focused_block_after_a_line_break() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "First"), paragraph(2, "Second"), focus = 2, caret = 3))
        val connection = focusedConnection(state)

        val around = runOnIdle { connection.getTextBeforeCursor(100, 0).toString() to connection.getTextAfterCursor(100, 0).toString() }

        assertEquals("\nSec" to "ond", around)
    }

    @Test
    fun GIVEN_an_emptied_last_paragraph_WHEN_the_keyboard_reads_before_the_cursor_THEN_it_sees_a_line_break_to_delete() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello world"), paragraph(2, "This is the second one"), paragraph(3, ""), focus = 3))
        val connection = focusedConnection(state)

        val seen = runOnIdle { connection.getTextBeforeCursor(100, 0).toString() to connection.getExtractedText(ExtractedTextRequest(), 0) }

        assertEquals("\n", seen.first)
        assertEquals("\n", seen.second.text.toString())
        assertEquals(1 to 1, seen.second.selectionStart to seen.second.selectionEnd)
    }

    @Test
    fun GIVEN_a_caret_after_two_letters_of_the_second_paragraph_WHEN_the_keyboard_deletes_them_and_the_line_break_THEN_the_paragraphs_join() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello"), paragraph(2, "ab"), focus = 2, caret = 2))
        val connection = focusedConnection(state)

        runOnIdle { connection.deleteSurroundingText(3, 0) }

        runOnIdle {
            assertEquals(listOf("Hello"), state.value.texts)
            assertEquals(BlockId(1), state.value.focus)
        }
    }

    @Test
    fun GIVEN_the_second_paragraph_WHEN_the_keyboard_sets_a_composing_region_and_a_selection_THEN_they_count_from_after_the_line_break() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello"), paragraph(2, "world"), focus = 2))
        val connection = focusedConnection(state)

        val composition = runOnIdle {
            connection.setComposingRegion(1, 4)
            state.value.composition
        }
        val selection = runOnIdle {
            connection.setSelection(3, 3)
            state.value.selection
        }

        assertEquals(TextRegion(0, 3), composition)
        assertEquals(TextRegion.caret(2), selection)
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

    @Test
    fun GIVEN_an_extension_that_takes_images_WHEN_the_keyboard_connects_THEN_it_is_told_images_are_welcome() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello")))
        val info = EditorInfo()

        focusedConnection(state = state, info = info, extensions = listOf(takingImages { }))

        assertEquals(listOf("image/*"), info.contentMimeTypes?.toList())
    }

    @Test
    fun GIVEN_no_extension_takes_content_WHEN_the_keyboard_connects_THEN_it_is_told_only_text_is_welcome() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello")))
        val info = EditorInfo()

        focusedConnection(state, info)

        assertNull(info.contentMimeTypes)
    }

    @Test
    fun GIVEN_an_extension_that_takes_images_WHEN_the_keyboard_commits_a_GIF_THEN_the_extension_gets_it() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello")))
        val gif = TestImage(mimeType = "image/gif", bytes = byteArrayOf(4, 5, 6))
        val received = mutableListOf<Pair<String, List<Byte>>>()
        val connection = focusedConnection(state = state, extensions = listOf(takingImages { content -> received += content.mimeType to content.bytes()?.toList().orEmpty() }))

        val committed = runOnIdle { connection.commitContent(gif.contentInfo(), InputConnection.INPUT_CONTENT_GRANT_READ_URI_PERMISSION, null) }

        assertTrue(committed)
        waitUntil(timeoutMillis = 3_000) { runOnIdle { received.isNotEmpty() } }
        runOnIdle { assertEquals(listOf("image/gif" to gif.bytes.toList()), received) }
    }

    @Test
    fun GIVEN_no_extension_takes_GIFs_WHEN_the_keyboard_commits_one_THEN_it_is_refused() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello")))
        val gif = TestImage(mimeType = "image/gif", bytes = byteArrayOf(4, 5, 6))
        var received = false
        val connection = focusedConnection(state = state, extensions = listOf(takingImages("image/png") { received = true }))

        val committed = runOnIdle { connection.commitContent(gif.contentInfo(), 0, null) }

        assertFalse(committed)
        runOnIdle { assertFalse(received) }
    }

    private fun TestImage.contentInfo() = InputContentInfo(TestImageProvider.add(this), ClipDescription("keyboard", arrayOf(mimeType)))

    private fun ComposeUiTest.focusedConnection(
        state: SkrivaEditorState,
        info: EditorInfo = EditorInfo(),
        extensions: List<SkrivaExtension> = emptyList(),
    ): InputConnection {
        lateinit var view: View
        setContent {
            view = LocalView.current
            SkrivaEditor(state = state, colors = TestEditorColors, modifier = Modifier.testTag(EDITOR), config = TestConfig.copy(extensions = extensions))
        }
        onNodeWithTag(EDITOR).requestFocus()
        return runOnIdle { requireNotNull(view.onCreateInputConnection(info)) }
    }
}
