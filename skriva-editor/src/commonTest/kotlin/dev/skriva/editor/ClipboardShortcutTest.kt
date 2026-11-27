package dev.skriva.editor

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import dev.skriva.core.BlockId
import dev.skriva.core.InlineContent
import dev.skriva.core.Mark
import dev.skriva.core.MarkRange
import dev.skriva.core.Paragraph
import dev.skriva.core.selectedText
import dev.skriva.core.setSelection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ClipboardShortcutTest {

    @Test
    fun GIVEN_a_selected_bold_word_WHEN_it_is_copied_and_pasted_at_the_end_THEN_it_arrives_bold() = runComposeUiTest {
        val bold = Paragraph(BlockId(1), InlineContent("Hello world", listOf(MarkRange(6, 11, Mark.Bold))))
        val state = SkrivaEditorState(valueOf(bold))
        val editor = editorShowing(state)
        runOnIdle { state.edit { it.setSelection(6, 11) } }

        editor.shortcut(Key.C)
        runOnIdle { state.edit { it.setSelection(11, 11) } }
        editor.shortcut(Key.V)

        waitUntil(timeoutMillis = 3_000) { state.value.texts == listOf("Hello worldworld") }
        runOnIdle { assertTrue(state.value.document.blocks.single().let { it as Paragraph }.content.hasMark(6, 16, Mark.Bold)) }
    }

    @Test
    fun GIVEN_a_selection_WHEN_it_is_cut_THEN_it_goes_and_pasting_puts_it_back() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Say hello there")))
        val editor = editorShowing(state)
        runOnIdle { state.edit { it.setSelection(4, 10) } }

        editor.shortcut(Key.X)

        runOnIdle { assertEquals(listOf("Say there"), state.value.texts) }
        editor.shortcut(Key.V)
        waitUntil(timeoutMillis = 3_000) { state.value.texts == listOf("Say hello there") }
    }

    @Test
    fun GIVEN_a_caret_in_one_of_two_paragraphs_WHEN_everything_is_selected_THEN_both_are_selected() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "One"), paragraph(2, "Two")))
        val editor = editorShowing(state)

        editor.shortcut(Key.A)

        runOnIdle { assertEquals("One\nTwo", state.value.selectedText) }
    }

    private fun ComposeUiTest.editorShowing(state: SkrivaEditorState): SemanticsNodeInteraction {
        setContent {
            CompositionLocalProvider(LocalClipboard provides InMemoryClipboard()) {
                SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR))
            }
        }
        return onNodeWithTag(EDITOR).also { it.requestFocus() }
    }

    private fun SemanticsNodeInteraction.shortcut(key: Key) {
        performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(key) } }
    }
}
