package dev.skriva.editor

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.skriva.core.BlockId
import dev.skriva.core.SkrivaInternalApi
import dev.skriva.core.TaskItem
import dev.skriva.editor.resources.Res
import dev.skriva.editor.resources.checked
import dev.skriva.editor.resources.not_checked
import kotlin.test.Test
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString

@OptIn(ExperimentalTestApi::class, SkrivaInternalApi::class)
class CheckboxStateTest {

    private val checkbox = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox)

    @Test
    fun GIVEN_an_unticked_task_WHEN_VoiceOver_reads_its_checkbox_THEN_it_says_not_checked() = runComposeUiTest {
        val notChecked = runBlocking { getString(Res.string.not_checked) }
        setContent { SkrivaEditor(state = SkrivaEditorState(valueOf(tasks(1, task(2, paragraph(3, "Buy milk"))), focus = 3)), colors = TestEditorColors) }

        onNode(checkbox).assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, notChecked))
    }

    @Test
    fun GIVEN_a_ticked_task_in_the_viewer_WHEN_VoiceOver_reads_its_checkbox_THEN_it_says_checked() = runComposeUiTest {
        val checked = runBlocking { getString(Res.string.checked) }
        setContent { SkrivaBlocks(document = valueOf(tasks(1, TaskItem(id = BlockId(2), children = listOf(paragraph(3, "Buy milk")), checked = true))).document, colors = TestEditorColors) }

        onNode(checkbox).assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, checked))
    }
}
