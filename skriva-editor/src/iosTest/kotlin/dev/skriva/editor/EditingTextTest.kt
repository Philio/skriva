package dev.skriva.editor

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.skriva.core.BlockId
import dev.skriva.core.Document
import dev.skriva.core.Position
import dev.skriva.core.SkrivaInternalApi
import dev.skriva.core.focusAt
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class, SkrivaInternalApi::class)
class EditingTextTest {

    private val hasEditableText = SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText)

    private val isBeingEdited = hasEditableText and isFocused()

    @Test
    fun GIVEN_the_caret_in_the_second_paragraph_WHEN_the_editor_is_focused_THEN_that_paragraph_is_the_text_being_edited() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "One"), paragraph(2, "Two"), focus = 2))
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) }

        onNodeWithTag(EDITOR).requestFocus()

        onNode(isBeingEdited).assert(hasText("Two"))
    }

    @Test
    fun GIVEN_a_focused_editor_WHEN_the_caret_moves_to_another_paragraph_THEN_that_paragraph_becomes_the_text_being_edited() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "One"), paragraph(2, "Two"), focus = 2))
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) }
        onNodeWithTag(EDITOR).requestFocus()

        runOnIdle { state.edit { it.focusAt(BlockId(1), 0) } }

        onNode(isBeingEdited).assert(hasText("One"))
    }

    @Test
    fun GIVEN_a_selection_across_paragraphs_WHEN_the_editor_is_focused_THEN_only_the_paragraph_holding_its_moving_end_is_the_text_being_edited() = runComposeUiTest {
        val value = valueOf(paragraph(1, "One"), paragraph(2, "Two"), paragraph(3, "Three"), focus = 3, caret = 2)
        val state = SkrivaEditorState(value.copy(anchor = Position(BlockId(1), 1)))
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) }

        onNodeWithTag(EDITOR).requestFocus()

        onNode(isBeingEdited).assert(hasText("Three"))
    }

    @Test
    fun GIVEN_an_editor_without_focus_WHEN_shown_THEN_no_text_is_being_edited() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "One"), paragraph(2, "Two"), focus = 2))
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) }

        onAllNodes(hasEditableText).assertCountEquals(0)
    }

    @Test
    fun GIVEN_selectable_read_only_blocks_WHEN_focused_THEN_no_text_is_being_edited() = runComposeUiTest {
        setContent { SkrivaBlocks(document = Document(listOf(paragraph(1, "One"))), colors = TestEditorColors, modifier = Modifier.testTag(EDITOR), selectable = true) }

        onNodeWithTag(EDITOR).requestFocus()

        onAllNodes(hasEditableText).assertCountEquals(0)
    }
}
