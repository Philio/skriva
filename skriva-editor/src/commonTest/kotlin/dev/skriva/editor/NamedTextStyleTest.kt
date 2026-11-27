package dev.skriva.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import dev.skriva.core.Block
import dev.skriva.core.BlockId
import dev.skriva.core.InlineContent
import dev.skriva.core.Paragraph
import dev.skriva.core.TextType
import dev.skriva.core.textType
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class NamedTextStyleTest {

    private val config = SkrivaConfig(
        textStyles = listOf(
            SkrivaTextStyle("caption", "Caption", TextStyle(fontSize = 13.sp)),
            SkrivaTextStyle("lead", "Lead", TextStyle(fontSize = 21.sp)),
        ),
    )

    @Test
    fun GIVEN_named_text_styles_WHEN_the_text_menu_opens_THEN_they_sit_among_the_headings_from_biggest_to_smallest() = runComposeUiTest {
        show(paragraph(1, "Hello"))

        onNodeWithContentDescription("Text style").performClick()

        val options = onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .fetchSemanticsNodes()
            .map { it.config[SemanticsProperties.Text].joinToString() }
        assertEquals(listOf("Heading 1", "Heading 2", "Lead", "Heading 3", "Text", "Caption"), options)
    }

    @Test
    fun GIVEN_a_paragraph_WHEN_a_named_style_is_picked_THEN_it_takes_the_style_and_the_button_reports_its_name() = runComposeUiTest {
        val state = show(paragraph(1, "Hello"))

        onNodeWithContentDescription("Text style").performClick()
        onNodeWithText("Caption").performClick()

        runOnIdle { assertEquals(TextType.Styled("caption"), state.value.textType) }
        onNodeWithContentDescription("Text style").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Caption"))
    }

    @Test
    fun GIVEN_a_styled_paragraph_WHEN_shown_THEN_it_uses_the_named_style() = runComposeUiTest {
        show(Paragraph(BlockId(1), InlineContent("Small print"), style = "caption"))

        assertEquals(13.sp, onNodeWithText("Small print").layout().layoutInput.style.fontSize)
    }

    @Test
    fun GIVEN_a_paragraph_with_a_style_the_app_does_not_know_WHEN_shown_THEN_it_looks_and_reads_like_text() = runComposeUiTest {
        show(Paragraph(BlockId(1), InlineContent("Mystery"), style = "missing"))

        assertEquals(SkrivaTypography().body.fontSize, onNodeWithText("Mystery").layout().layoutInput.style.fontSize)
        onNodeWithContentDescription("Text style").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Text"))
    }

    private fun ComposeUiTest.show(block: Block): SkrivaEditorState {
        val state = SkrivaEditorState(valueOf(block))
        setContent {
            Column {
                SkrivaToolbar(state, TestToolbarColors, config = config)
                SkrivaEditor(state, TestEditorColors, config = config)
            }
        }
        return state
    }

    private fun SemanticsNodeInteraction.layout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        fetchSemanticsNode().config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        return results.single()
    }
}
