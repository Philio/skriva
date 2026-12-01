package dev.skriva.editor

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.text.TextRange
import dev.skriva.core.BlockId
import dev.skriva.core.Position
import dev.skriva.core.selectRange
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
