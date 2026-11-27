package dev.skriva.editor

import androidx.compose.ui.text.input.BackspaceCommand
import androidx.compose.ui.text.input.CommitTextCommand
import androidx.compose.ui.text.input.DeleteSurroundingTextInCodePointsCommand
import androidx.compose.ui.text.input.FinishComposingTextCommand
import androidx.compose.ui.text.input.MoveCursorCommand
import androidx.compose.ui.text.input.SetComposingTextCommand
import androidx.compose.ui.text.input.SetSelectionCommand
import dev.skriva.core.BlockId
import dev.skriva.core.TextRegion
import kotlin.test.Test
import kotlin.test.assertEquals

class EditCommandsTest {

    @Test
    fun GIVEN_a_caret_WHEN_composing_then_finishing_commands_arrive_THEN_the_composed_text_stays() {
        val value = valueOf(paragraph(1, "Hi "), caret = 3)

        val result = value.apply(listOf(SetComposingTextCommand("wor", 1), FinishComposingTextCommand()))

        assertEquals(listOf("Hi wor"), result.texts)
        assertEquals(null, result.composition)
    }

    @Test
    fun GIVEN_a_caret_WHEN_a_newline_is_committed_THEN_the_block_splits() {
        val value = valueOf(paragraph(1, "Hello"), caret = 5)

        val result = value.apply(listOf(CommitTextCommand("\n", 1)))

        assertEquals(listOf("Hello", ""), result.texts)
    }

    @Test
    fun GIVEN_a_caret_at_the_start_of_the_second_block_WHEN_backspace_arrives_THEN_the_blocks_join() {
        val value = valueOf(paragraph(1, "Hello"), paragraph(2, "world"), focus = 2)

        val result = value.apply(listOf(BackspaceCommand()))

        assertEquals(listOf("Helloworld"), result.texts)
    }

    @Test
    fun GIVEN_a_caret_at_the_start_of_the_second_block_WHEN_one_code_point_before_is_deleted_THEN_the_blocks_join() {
        val value = valueOf(paragraph(1, "Hello"), paragraph(2, "world"), focus = 2)

        val result = value.apply(listOf(DeleteSurroundingTextInCodePointsCommand(1, 0)))

        assertEquals(listOf("Helloworld"), result.texts)
    }

    @Test
    fun GIVEN_a_caret_at_the_end_of_a_block_WHEN_the_cursor_moves_one_right_THEN_it_enters_the_next_block() {
        val value = valueOf(paragraph(1, "ab"), paragraph(2, "cd"), caret = 2)

        val result = value.apply(listOf(MoveCursorCommand(1)))

        assertEquals(BlockId(2), result.focus)
        assertEquals(TextRegion.caret(0), result.selection)
    }

    @Test
    fun GIVEN_a_block_WHEN_a_selection_command_arrives_THEN_the_selection_is_set() {
        val value = valueOf(paragraph(1, "Hello"))

        val result = value.apply(listOf(SetSelectionCommand(1, 3)))

        assertEquals(TextRegion(1, 3), result.selection)
    }
}
