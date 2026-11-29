package dev.skriva.editor

import androidx.compose.runtime.MutableState
import dev.skriva.core.BlockId
import dev.skriva.core.commitText
import dev.skriva.core.Position
import dev.skriva.core.TextRegion
import kotlin.test.Test
import kotlin.test.assertEquals

class DrawnSelectionTest {

    private val paragraphs = valueOf(paragraph(1, "One"), paragraph(2, "Two"), paragraph(3, "Three"), paragraph(4, "Four"), paragraph(5, "Five"))

    @Test
    fun GIVEN_a_caret_in_a_paragraph_WHEN_each_paragraph_is_drawn_THEN_only_that_one_draws_the_caret() {
        val state = SkrivaEditorState(paragraphs.copy(focus = BlockId(3), selection = TextRegion.caret(2)))

        assertEquals(
            listOf(null, null, DrawnSelection(TextRegion.caret(2), caret = true), null, null),
            (1L..5L).map { state.selectionDrawnIn(BlockId(it)) },
        )
    }

    @Test
    fun GIVEN_words_selected_in_a_paragraph_WHEN_each_paragraph_is_drawn_THEN_only_that_one_draws_a_selection() {
        val state = SkrivaEditorState(paragraphs.copy(focus = BlockId(2), selection = TextRegion(0, 3)))

        assertEquals(
            listOf(null, DrawnSelection(TextRegion(0, 3), caret = false), null, null, null),
            (1L..5L).map { state.selectionDrawnIn(BlockId(it)) },
        )
    }

    @Test
    fun GIVEN_a_selection_from_the_second_paragraph_into_the_fourth_WHEN_each_paragraph_is_drawn_THEN_the_three_draw_their_parts() {
        val state = SkrivaEditorState(paragraphs.copy(focus = BlockId(4), selection = TextRegion.caret(2), anchor = Position(BlockId(2), 1)))

        assertEquals(
            listOf(
                null,
                DrawnSelection(TextRegion(1, 3), caret = false),
                DrawnSelection(TextRegion(0, 5), caret = false),
                DrawnSelection(TextRegion(0, 2), caret = false),
                null,
            ),
            (1L..5L).map { state.selectionDrawnIn(BlockId(it)) },
        )
    }

    @Test
    fun GIVEN_a_selection_dragged_back_from_the_fourth_paragraph_into_the_second_WHEN_each_paragraph_is_drawn_THEN_the_three_draw_their_parts() {
        val state = SkrivaEditorState(paragraphs.copy(focus = BlockId(2), selection = TextRegion.caret(1), anchor = Position(BlockId(4), 2)))

        assertEquals(
            listOf(
                null,
                DrawnSelection(TextRegion(1, 3), caret = false),
                DrawnSelection(TextRegion(0, 5), caret = false),
                DrawnSelection(TextRegion(0, 2), caret = false),
                null,
            ),
            (1L..5L).map { state.selectionDrawnIn(BlockId(it)) },
        )
    }

    @Test
    fun GIVEN_two_paragraphs_are_showing_WHEN_text_is_typed_in_one_THEN_the_other_is_not_touched() {
        val state = SkrivaEditorState(paragraphs.copy(focus = BlockId(1), selection = TextRegion.caret(3)))
        val typedIn = CountingMarks()
        val other = CountingMarks()
        state.watchMarks(BlockId(1), typedIn)
        state.watchMarks(BlockId(2), other)
        val untouched = other.writes

        state.edit { it.commitText("s") }

        assertEquals(untouched, other.writes)
        assertEquals(DrawnSelection(TextRegion.caret(4), caret = true), typedIn.value?.selection)
    }

    private class CountingMarks : MutableState<BlockMarks?> {
        var writes = 0

        override var value: BlockMarks? = null
            set(next) {
                writes++
                field = next
            }

        override fun component1(): BlockMarks? = value

        override fun component2(): (BlockMarks?) -> Unit = { value = it }
    }
}
