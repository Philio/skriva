package dev.skriva.editor

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.skriva.core.BlockId
import dev.skriva.core.CustomBlock
import dev.skriva.core.EditorValue
import dev.skriva.core.Paragraph
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@OptIn(ExperimentalTestApi::class)
class EndSlotTest {

    private val video = CustomBlock(BlockId(2), "video", emptyMap())
    private val endsInVideo = valueOf(paragraph(1, "Above"), video)

    @Test
    fun GIVEN_a_document_ending_in_a_custom_block_WHEN_the_space_below_it_is_tapped_THEN_the_caret_goes_to_a_new_line_after_it() = runComposeUiTest {
        val state = editorShowing(endsInVideo)

        tapBelowTheEnd()

        runOnIdle { assertCaretOnNewLineAfter(state, endsInVideo) }
    }

    @Test
    fun GIVEN_a_document_ending_in_a_divider_WHEN_the_space_below_it_is_tapped_THEN_the_caret_goes_to_a_new_line_after_it() = runComposeUiTest {
        val endsInDivider = valueOf(paragraph(1, "Above"), divider(2))
        val state = editorShowing(endsInDivider)

        tapBelowTheEnd()

        runOnIdle { assertCaretOnNewLineAfter(state, endsInDivider) }
    }

    @Test
    fun GIVEN_a_document_ending_in_a_paragraph_WHEN_the_space_below_it_is_tapped_THEN_the_caret_goes_to_its_end() = runComposeUiTest {
        val endsInParagraph = valueOf(video, paragraph(1, "Below"))
        val state = editorShowing(endsInParagraph)

        tapBelowTheEnd()

        runOnIdle {
            assertEquals(endsInParagraph.document, state.value.document)
            assertEquals(BlockId(1) to 5, state.value.focus to state.value.selection.end)
        }
    }

    @Test
    fun GIVEN_the_caret_is_on_the_new_line_WHEN_text_is_typed_THEN_it_becomes_a_paragraph_after_the_custom_block() = runComposeUiTest {
        val state = editorShowing(endsInVideo)
        tapBelowTheEnd()

        onNodeWithTag(EDITOR).performTextInput("Hi")

        runOnIdle {
            assertEquals(listOf("Above", "Hi"), state.value.texts)
            assertEquals(video, state.value.document.blocks[1])
        }
    }

    @Test
    fun GIVEN_text_was_typed_on_the_new_line_WHEN_it_is_undone_THEN_the_new_line_goes_too() = runComposeUiTest {
        val state = editorShowing(endsInVideo)
        tapBelowTheEnd()
        onNodeWithTag(EDITOR).performTextInput("Hi")
        runOnIdle { assertEquals(listOf("Above", "Hi"), state.value.texts) }

        runOnIdle { state.undo() }

        runOnIdle {
            assertEquals(endsInVideo.document, state.value.document)
            assertFalse(state.canUndo)
        }
    }

    @Test
    fun GIVEN_the_caret_is_on_the_new_line_WHEN_another_block_is_tapped_THEN_the_new_line_goes_away() = runComposeUiTest {
        val state = editorShowing(endsInVideo)
        tapBelowTheEnd()
        runOnIdle { assertCaretOnNewLineAfter(state, endsInVideo) }

        onNodeWithText("Above").performTouchInput { click(center) }

        runOnIdle {
            assertEquals(endsInVideo.document, state.value.document)
            assertFalse(state.canUndo)
        }
    }

    @Test
    fun GIVEN_the_caret_is_on_the_new_line_WHEN_reorder_mode_is_switched_on_THEN_the_new_line_goes_away() = runComposeUiTest {
        val state = editorShowing(endsInVideo)
        tapBelowTheEnd()
        runOnIdle { assertCaretOnNewLineAfter(state, endsInVideo) }

        runOnIdle { state.reorderMode = true }

        runOnIdle {
            assertEquals(endsInVideo.document, state.value.document)
            assertFalse(state.canUndo)
        }
    }

    private fun assertCaretOnNewLineAfter(state: SkrivaEditorState, original: EditorValue) {
        val blocks = state.value.document.blocks
        assertEquals(original.document.blocks, blocks.dropLast(1))
        val line = blocks.last() as Paragraph
        assertEquals("", line.content.text)
        assertEquals(line.id, state.value.focus)
    }

    private fun ComposeUiTest.tapBelowTheEnd() {
        onNodeWithTag(EDITOR).performTouchInput { click(Offset(centerX, bottom - 4f)) }
    }

    private fun ComposeUiTest.editorShowing(value: EditorValue): SkrivaEditorState {
        val state = SkrivaEditorState(value)
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.fillMaxSize().testTag(EDITOR)) }
        return state
    }
}
