package dev.skriva.editor

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class CheckboxStateTest {

    @Test
    fun GIVEN_a_task_WHEN_TalkBack_reads_its_checkbox_THEN_it_says_the_state_in_its_own_words() = runComposeUiTest {
        setContent { SkrivaEditor(state = SkrivaEditorState(valueOf(tasks(1, task(2, paragraph(3, "Buy milk"))), focus = 3)), colors = TestEditorColors) }

        onNode(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
    }
}
