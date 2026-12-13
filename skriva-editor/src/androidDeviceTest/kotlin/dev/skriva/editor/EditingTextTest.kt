package dev.skriva.editor

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class EditingTextTest {

    @Test
    fun GIVEN_the_caret_in_a_paragraph_WHEN_the_editor_is_focused_THEN_no_block_is_exposed_as_editable_text() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "One"), paragraph(2, "Two"), focus = 2))
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) }

        onNodeWithTag(EDITOR).requestFocus()

        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText)).assertCountEquals(0)
    }
}
