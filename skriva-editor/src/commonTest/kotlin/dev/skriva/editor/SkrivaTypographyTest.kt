package dev.skriva.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.skriva.core.BlockId
import dev.skriva.core.Heading
import dev.skriva.core.InlineContent
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class SkrivaTypographyTest {

    private val bigHeadings = SkrivaTypography(headings = listOf(SkrivaHeadingStyle(TextStyle(fontSize = 40.sp))))
    private val serifBody = SkrivaTypography(body = TextStyle(fontSize = 17.sp, lineHeight = 24.sp, fontFamily = FontFamily.Serif))

    @Test
    fun GIVEN_a_custom_heading_size_WHEN_heading_1_is_resolved_THEN_it_takes_that_size_over_the_body() {
        val typography = SkrivaTypography(headings = listOf(SkrivaHeadingStyle(TextStyle(fontSize = 40.sp))))

        val heading = typography.heading(1)

        assertEquals(40.sp, heading.fontSize)
        assertEquals(typography.body.lineHeight, heading.lineHeight)
    }

    @Test
    fun GIVEN_two_heading_styles_WHEN_heading_5_is_resolved_THEN_the_last_style_is_used() {
        val typography = SkrivaTypography(headings = listOf(SkrivaHeadingStyle(TextStyle(fontSize = 30.sp)), SkrivaHeadingStyle(TextStyle(fontSize = 24.sp))))

        assertEquals(24.sp, typography.heading(5).fontSize)
    }

    @Test
    fun GIVEN_no_heading_styles_WHEN_a_heading_is_resolved_THEN_it_is_body_text() {
        val typography = SkrivaTypography(headings = emptyList())

        assertEquals(typography.body, typography.heading(2))
    }

    @Test
    fun GIVEN_a_typography_WHEN_the_editor_shows_a_heading_THEN_it_is_laid_out_at_its_size() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(Heading(BlockId(1), 1, InlineContent("Title"))))

        setContent { SkrivaEditor(state, TestEditorColors, typography = bigHeadings) }

        assertEquals(40.sp, onNodeWithText("Title").layout().layoutInput.style.fontSize)
    }

    @Test
    fun GIVEN_a_body_typeface_WHEN_the_editor_shows_a_paragraph_and_a_heading_THEN_both_use_it() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(Heading(BlockId(1), 1, InlineContent("Title")), paragraph(2, "Body")))

        setContent { SkrivaEditor(state, TestEditorColors, typography = serifBody) }

        assertEquals(FontFamily.Serif, onNodeWithText("Title").layout().layoutInput.style.fontFamily)
        assertEquals(FontFamily.Serif, onNodeWithText("Body").layout().layoutInput.style.fontFamily)
    }

    @Test
    fun GIVEN_a_bigger_heading_WHEN_the_text_style_menu_opens_THEN_heading_1_previews_at_that_size() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello")))
        setContent {
            Column {
                SkrivaToolbar(state, TestToolbarColors, config = TestConfig, typography = bigHeadings)
                SkrivaEditor(state, TestEditorColors, typography = bigHeadings)
            }
        }

        onNodeWithContentDescription("Text style").performClick()

        assertEquals(40.sp, onNodeWithText("Heading 1", useUnmergedTree = true).layout().layoutInput.style.fontSize)
    }

    @Test
    fun GIVEN_the_default_typography_WHEN_read_THEN_it_follows_the_material3_type_scale() {
        val typography = SkrivaTypography.Default

        assertEquals(listOf(16.sp, 24.sp, 0.5.sp), typography.body.scale())
        assertEquals(
            listOf(listOf(28.sp, 36.sp, 0.sp), listOf(24.sp, 32.sp, 0.sp), listOf(22.sp, 28.sp, 0.sp), listOf(16.sp, 24.sp, 0.2.sp)),
            (1..4).map { typography.heading(it).scale() },
        )
        assertEquals(listOf(FontWeight.Normal, FontWeight.Normal, FontWeight.Normal, FontWeight.Medium), (1..4).map { typography.heading(it).fontWeight })
        assertEquals(listOf(14.sp, 20.sp), typography.code.scale().take(2))
        assertEquals(listOf(14.sp, 20.sp, 0.1.sp), typography.toolbarLabel.scale())
        assertEquals(listOf(14.sp, 20.sp, 0.1.sp), typography.menuItem.scale())
        assertEquals(FontWeight.Medium, typography.menuItem.fontWeight)
    }

    @Test
    fun GIVEN_the_default_typography_WHEN_read_THEN_headings_have_space_above_and_below() {
        val headings = SkrivaTypography.Default.headings

        assertEquals(listOf(8.dp, 8.dp, 8.dp, 8.dp), headings.map { it.spaceAbove })
        assertEquals(listOf(8.dp, 8.dp, 8.dp, 8.dp), headings.map { it.spaceBelow })
    }

    private fun TextStyle.scale() = listOf(fontSize, lineHeight, letterSpacing)

    private fun SemanticsNodeInteraction.layout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        fetchSemanticsNode().config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        return results.single()
    }
}
