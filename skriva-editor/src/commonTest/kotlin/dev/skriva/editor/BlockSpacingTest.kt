package dev.skriva.editor

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.skriva.core.Block
import dev.skriva.core.BlockId
import dev.skriva.core.Blockquote
import dev.skriva.core.Heading
import dev.skriva.core.InlineContent
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class BlockSpacingTest {

    @Test
    fun GIVEN_two_paragraphs_WHEN_shown_THEN_the_configured_block_spacing_separates_them() = runComposeUiTest {
        show(SkrivaSpacing(blocks = 20.dp), paragraph(1, "One"), paragraph(2, "Two"))

        assertGap(20.dp, above = "One", below = "Two")
    }

    @Test
    fun GIVEN_a_list_WHEN_shown_THEN_its_items_use_the_list_item_spacing() = runComposeUiTest {
        show(
            SkrivaSpacing(blocks = 20.dp, listItems = 6.dp),
            bullets(1, item(2, paragraph(3, "First")), item(4, paragraph(5, "Second"))),
        )

        assertGap(6.dp, above = "First", below = "Second")
    }

    @Test
    fun GIVEN_the_default_config_WHEN_paragraphs_are_shown_THEN_they_are_not_touching() = runComposeUiTest {
        show(SkrivaSpacing(), paragraph(1, "One"), paragraph(2, "Two"))

        assertGap(SkrivaSpacing().blocks, above = "One", below = "Two")
        assertEquals(true, SkrivaSpacing().blocks > 0.dp)
    }

    @Test
    fun GIVEN_spaced_paragraphs_WHEN_the_gap_below_one_is_tapped_THEN_the_caret_goes_into_that_paragraph() = runComposeUiTest {
        val state = show(SkrivaSpacing(blocks = 80.dp), paragraph(1, "One"), paragraph(2, "Two"), paragraph(3, "Three"))

        tapAt { one, editor -> DpOffset(one.left + 8.dp - editor.left, one.bottom + 30.dp - editor.top) }

        runOnIdle { assertEquals(BlockId(1), state.value.focus) }
    }

    @Test
    fun GIVEN_paragraphs_WHEN_the_space_below_the_last_one_is_tapped_THEN_the_caret_goes_to_the_end() = runComposeUiTest {
        val state = show(SkrivaSpacing(), paragraph(1, "One"), paragraph(2, "Two"))

        tapAt { one, editor -> DpOffset(one.left + 8.dp - editor.left, editor.bottom - editor.top - 8.dp) }

        runOnIdle {
            assertEquals(BlockId(2), state.value.focus)
            assertEquals(3, state.value.selection.start)
        }
    }

    @Test
    fun GIVEN_a_document_that_starts_with_a_heading_WHEN_shown_THEN_the_heading_starts_at_the_top_of_the_editor() = runComposeUiTest {
        show(SkrivaSpacing(), Heading(BlockId(1), level = 1, content = InlineContent("Title")), paragraph(2, "One"))

        assertEquals(onNodeWithTag(EDITOR).getBoundsInRoot().top.value, onNodeWithText("Title").getBoundsInRoot().top.value, 0.5f)
    }

    @Test
    fun GIVEN_a_heading_style_with_space_around_it_WHEN_the_heading_sits_between_paragraphs_THEN_that_space_adds_to_the_block_gaps() = runComposeUiTest {
        val typography = SkrivaTypography(headings = listOf(SkrivaHeadingStyle(TextStyle(fontSize = 24.sp, lineHeight = 32.sp), spaceAbove = 20.dp, spaceBelow = 10.dp)))
        val state = SkrivaEditorState(valueOf(paragraph(1, "One"), Heading(BlockId(2), level = 1, content = InlineContent("Title")), paragraph(3, "Two")))
        setContent {
            SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR).fillMaxSize(), config = SkrivaConfig(spacing = SkrivaSpacing(blocks = 8.dp)), typography = typography)
        }

        assertGap(28.dp, above = "One", below = "Title")
        assertGap(18.dp, above = "Title", below = "Two")
    }

    @Test
    fun GIVEN_a_quote_that_ends_with_a_heading_WHEN_shown_THEN_only_the_block_gap_follows_it() = runComposeUiTest {
        show(
            SkrivaSpacing(),
            Blockquote(BlockId(1), listOf(paragraph(2, "One"), Heading(BlockId(3), level = 2, content = InlineContent("Title")))),
            paragraph(4, "After"),
        )

        assertGap(SkrivaSpacing().blocks, above = "Title", below = "After")
    }

    private fun ComposeUiTest.show(spacing: SkrivaSpacing, vararg blocks: Block): SkrivaEditorState {
        val state = SkrivaEditorState(valueOf(*blocks))
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR).fillMaxSize(), config = SkrivaConfig(spacing = spacing)) }
        return state
    }

    private fun ComposeUiTest.tapAt(point: (first: DpRect, editor: DpRect) -> DpOffset) {
        val target = point(onNodeWithText("One").getBoundsInRoot(), onNodeWithTag(EDITOR).getBoundsInRoot())
        onNodeWithTag(EDITOR).performTouchInput { click(Offset(target.x.toPx(), target.y.toPx())) }
    }

    private fun ComposeUiTest.assertGap(expected: Dp, above: String, below: String) {
        val top = onNodeWithText(above).getBoundsInRoot()
        val bottom = onNodeWithText(below).getBoundsInRoot()
        assertEquals(expected.value, (bottom.top - top.bottom).value, 0.5f)
    }
}
