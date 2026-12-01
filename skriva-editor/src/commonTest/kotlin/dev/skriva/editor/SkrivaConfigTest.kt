package dev.skriva.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.skriva.core.Heading
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class SkrivaConfigTest {

    @Test
    fun GIVEN_heading_levels_1_and_2_WHEN_the_text_style_menu_opens_THEN_it_offers_those_then_text() = runComposeUiTest {
        toolbarShowing(SkrivaConfig(headingLevels = listOf(1, 2), labels = TestLabels))

        onNodeWithContentDescription("Text style").performClick()

        val options = onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .fetchSemanticsNodes()
            .map { it.config[SemanticsProperties.Text].joinToString() }
        assertEquals(listOf("Heading 1", "Heading 2", "Text"), options)
    }

    private fun androidx.compose.ui.test.ComposeUiTest.toolbarShowing(config: SkrivaConfig) {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello")))
        setContent {
            Column {
                SkrivaToolbar(state, TestToolbarColors, config = config)
                SkrivaEditor(state, TestEditorColors, config = config)
            }
        }
    }
}
