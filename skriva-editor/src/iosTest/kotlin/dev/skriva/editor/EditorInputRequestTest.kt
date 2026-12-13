package dev.skriva.editor

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.text.TextRange
import dev.skriva.core.BlockId
import dev.skriva.core.Position
import dev.skriva.core.selectRange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

@OptIn(ExperimentalComposeUiApi::class)
class EditorInputRequestTest {

    @Test
    fun GIVEN_a_selection_dragged_up_across_paragraphs_WHEN_the_keyboard_reads_it_THEN_the_top_paragraphs_part_runs_forwards() {
        val state = SkrivaEditorState(valueOf(paragraph(1, "One"), paragraph(2, "Two")))
        state.edit { it.selectRange(anchor = Position(block = BlockId(2), offset = 2), head = Position(block = BlockId(1), offset = 1)) }

        val request = EditorInputRequest(state)

        assertEquals(TextRange(1, 3), request.value().selection)
        assertEquals(TextRange(1, 3), request.state.selection)
    }

    @Test
    fun GIVEN_the_menu_over_a_caret_WHEN_select_picks_the_word_through_the_input_THEN_the_menu_shows_for_the_word() {
        val state = SkrivaEditorState(valueOf(blocks = arrayOf(paragraph(1, "Hello world")), caret = 8))
        state.showMenu()

        EditorInputRequest(state).editText { setSelection(6, 11) }

        assertEquals(6, state.value.selection.min)
        assertEquals(11, state.value.selection.max)
        assertSame(state.value, state.menuFor)
    }

    @Test
    fun GIVEN_no_menu_WHEN_the_input_selects_a_word_THEN_no_menu_shows() {
        val state = SkrivaEditorState(valueOf(blocks = arrayOf(paragraph(1, "Hello world")), caret = 8))

        EditorInputRequest(state).editText { setSelection(6, 11) }

        assertNull(state.menuFor)
    }
}
