package dev.skriva.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.skriva.core.BlockId
import dev.skriva.core.Document
import dev.skriva.core.Heading
import dev.skriva.core.InlineContent
import dev.skriva.core.SkrivaInternalApi
import dev.skriva.core.TaskItem
import dev.skriva.core.TaskList
import dev.skriva.core.commitText
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class, SkrivaInternalApi::class)
class ChecklistAccessibilityTest {

    private val checkbox = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox)

    @Test
    fun GIVEN_a_task_WHEN_a_screen_reader_reads_its_checkbox_THEN_it_is_labelled_with_the_task_text() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(tasks(1, task(2, paragraph(3, "Buy milk"))), focus = 3))
        setContent { SkrivaEditor(state = state, colors = TestEditorColors) }

        onNode(checkbox).assertContentDescriptionEquals("Buy milk").assertIsOff()
    }

    @Test
    fun GIVEN_a_task_that_starts_with_an_empty_paragraph_before_a_heading_WHEN_a_screen_reader_reads_its_checkbox_THEN_it_is_labelled_with_the_heading() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(tasks(1, task(2, paragraph(3, ""), Heading(BlockId(4), 3, InlineContent("Buy milk")))), focus = 3))
        setContent { SkrivaEditor(state = state, colors = TestEditorColors) }

        onNode(checkbox).assertContentDescriptionEquals("Buy milk")
    }

    @Test
    fun GIVEN_a_task_with_only_a_nested_checklist_under_an_empty_paragraph_WHEN_a_screen_reader_reads_the_checkboxes_THEN_only_the_nested_one_takes_the_nested_text() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(tasks(1, task(2, paragraph(3, ""), tasks(4, task(5, paragraph(6, "Buy milk"))))), focus = 3))
        setContent { SkrivaEditor(state = state, colors = TestEditorColors) }

        onAllNodes(checkbox).assertCountEquals(2)
        onAllNodes(checkbox and hasContentDescription("Buy milk")).assertCountEquals(1)
    }

    @Test
    fun GIVEN_a_custom_checkbox_WHEN_a_screen_reader_reads_it_THEN_it_is_a_checkbox_labelled_with_the_task_text() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(tasks(1, TaskItem(id = BlockId(2), children = listOf(paragraph(3, "Buy milk")), checked = true)), focus = 3))
        setContent {
            SkrivaEditor(state = state, colors = TestEditorColors, checkbox = { checked, onCheckedChange ->
                BasicText(text = if (checked) "Done" else "Open", modifier = Modifier.clickable { onCheckedChange?.invoke(!checked) })
            })
        }

        onNode(checkbox).assertContentDescriptionEquals("Buy milk").assertIsOn()
    }

    @Test
    fun GIVEN_a_custom_checkbox_WHEN_a_screen_reader_activates_it_THEN_the_task_is_checked() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(tasks(1, task(2, paragraph(3, "Buy milk"))), focus = 3))
        setContent {
            SkrivaEditor(state = state, colors = TestEditorColors, checkbox = { checked, onCheckedChange ->
                BasicText(text = if (checked) "Done" else "Open", modifier = Modifier.clickable { onCheckedChange?.invoke(!checked) })
            })
        }

        onNode(checkbox).performSemanticsAction(SemanticsActions.OnClick)

        runOnIdle { assertTrue((state.value.document.blocks.single() as TaskList).children.single().checked) }
    }

    @Test
    fun GIVEN_the_task_text_changes_WHEN_a_screen_reader_reads_the_checkbox_THEN_it_reads_the_new_text() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(tasks(1, task(2, paragraph(3, "Buy milk"))), focus = 3))
        setContent { SkrivaEditor(state = state, colors = TestEditorColors) }

        runOnIdle { state.edit { it.commitText("Now ") } }

        onNode(checkbox).assertContentDescriptionEquals("Now Buy milk")
    }

    @Test
    fun GIVEN_a_ticked_task_in_the_viewer_WHEN_a_screen_reader_reads_its_checkbox_THEN_it_is_labelled_and_cannot_be_ticked() = runComposeUiTest {
        setContent {
            SkrivaBlocks(document = Document(listOf(tasks(1, TaskItem(id = BlockId(2), children = listOf(paragraph(3, "Buy milk")), checked = true)))), colors = TestEditorColors)
        }

        onNode(checkbox).assertContentDescriptionEquals("Buy milk").assertIsOn().assertHasNoClickAction()
    }
}
